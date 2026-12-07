package io.mcpgateway.adapter.out.spec;

import io.mcpgateway.application.port.out.SpecFetcher;
import io.mcpgateway.domain.exception.UnsupportedSpecificationException;
import io.mcpgateway.domain.operation.SpecDocument;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.function.Function;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * Fetches a specification with SSRF controls: scheme allow-list, host allow-list,
 * resolve-then-validate, no automatic redirects, and per-hop revalidation.
 *
 * <p>Residual risk: the address is validated before the connection, not pinned into the connect
 * call. A hostile DNS server could rebind between the two. This is recorded in ADR-0007; pinning is
 * the follow-up.
 */
public final class SsrfGuardedSpecFetcher implements SpecFetcher {

  private static final String ACCEPTED =
      "application/json, application/yaml, text/yaml, text/plain, application/octet-stream";

  private final SpecFetchProperties properties;
  private final SsrfPolicy policy;
  private final Function<String, InetAddress[]> resolver;
  private final WebClient client;

  public SsrfGuardedSpecFetcher(SpecFetchProperties properties) {
    this(properties, SsrfGuardedSpecFetcher::resolve, null);
  }

  SsrfGuardedSpecFetcher(
      SpecFetchProperties properties, Function<String, InetAddress[]> resolver, WebClient client) {
    this.properties = properties;
    this.policy = new SsrfPolicy(properties.allowedHosts(), properties.allowPrivateAddresses());
    this.resolver = resolver;
    this.client =
        client == null
            ? WebClient.builder()
                .codecs(config -> config.defaultCodecs().maxInMemorySize(properties.maxBytes()))
                .build()
            : client;
  }

  @Override
  public SpecDocument fetch(String url) {
    URI uri = parse(url);
    int redirects = 0;
    while (true) {
      policy.validate(uri);
      resolveAndValidate(uri);
      Hop hop = request(uri);
      if (hop.redirect()) {
        if (redirects >= properties.maxRedirects()) {
          throw new UnsupportedSpecificationException(
              "Too many redirects fetching the specification");
        }
        redirects++;
        if (hop.location() == null || hop.location().isBlank()) {
          throw new UnsupportedSpecificationException("Redirect without a Location header");
        }
        uri = uri.resolve(hop.location());
        continue;
      }
      if (hop.status() < 200 || hop.status() >= 300) {
        throw new UnsupportedSpecificationException(
            "Specification fetch failed with status " + hop.status());
      }
      if (hop.body() == null || hop.body().length == 0) {
        throw new UnsupportedSpecificationException("Specification document is empty");
      }
      String contentType =
          hop.contentType() == null ? "application/octet-stream" : hop.contentType();
      if (!acceptable(contentType)) {
        throw new UnsupportedSpecificationException(
            "Unsupported specification content type: " + contentType);
      }
      return new SpecDocument(hop.body(), contentType, uri.toString());
    }
  }

  private Hop request(URI uri) {
    try {
      return client
          .get()
          .uri(uri)
          .accept(
              MediaType.APPLICATION_JSON,
              MediaType.TEXT_PLAIN,
              MediaType.APPLICATION_OCTET_STREAM,
              MediaType.valueOf("application/yaml"))
          .exchangeToMono(
              response -> {
                int status = response.statusCode().value();
                String location = response.headers().asHttpHeaders().getFirst("Location");
                String contentType =
                    response.headers().contentType().map(MediaType::toString).orElse(null);
                if (status >= 300 && status < 400) {
                  return Mono.just(new Hop(status, location, contentType, null));
                }
                return response
                    .bodyToMono(byte[].class)
                    .defaultIfEmpty(new byte[0])
                    .map(body -> new Hop(status, location, contentType, body));
              })
          .block(properties.timeout());
    } catch (DataBufferLimitException e) {
      throw new UnsupportedSpecificationException(
          "Specification exceeds the configured size limit");
    } catch (UnsupportedSpecificationException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new UnsupportedSpecificationException(
          "Could not fetch the specification: " + e.getMessage());
    }
  }

  private void resolveAndValidate(URI uri) {
    try {
      InetAddress[] addresses = resolver.apply(uri.getHost());
      if (addresses == null || addresses.length == 0) {
        throw new UnsupportedSpecificationException("Spec host did not resolve: " + uri.getHost());
      }
      for (InetAddress address : addresses) {
        policy.validateAddress(address, uri.getHost());
      }
    } catch (UnsupportedSpecificationException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new UnsupportedSpecificationException("Could not resolve spec host: " + uri.getHost());
    }
  }

  private static InetAddress[] resolve(String host) {
    try {
      return InetAddress.getAllByName(host);
    } catch (UnknownHostException e) {
      throw new UnsupportedSpecificationException("Could not resolve spec host: " + host);
    }
  }

  private static URI parse(String url) {
    try {
      return URI.create(url);
    } catch (RuntimeException e) {
      throw new UnsupportedSpecificationException("Malformed spec URL");
    }
  }

  private static boolean acceptable(String contentType) {
    String lower = contentType.toLowerCase(Locale.ROOT);
    return lower.startsWith("application/json")
        || lower.startsWith("application/yaml")
        || lower.startsWith("application/x-yaml")
        || lower.startsWith("text/yaml")
        || lower.startsWith("text/plain")
        || lower.startsWith("application/octet-stream");
  }

  private record Hop(int status, String location, String contentType, byte[] body) {

    boolean redirect() {
      return status >= 300 && status < 400;
    }
  }
}
