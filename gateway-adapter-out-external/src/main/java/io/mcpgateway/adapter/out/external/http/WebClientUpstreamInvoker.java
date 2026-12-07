package io.mcpgateway.adapter.out.external.http;

import io.mcpgateway.application.port.out.UpstreamInvoker;
import io.mcpgateway.domain.exception.UpstreamUnavailableException;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import io.mcpgateway.domain.invocation.UpstreamResponse;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/** Performs the upstream call. Library types stop here. */
public final class WebClientUpstreamInvoker implements UpstreamInvoker {

  private final WebClient client;

  public WebClientUpstreamInvoker(WebClient client) {
    this.client = client;
  }

  public static WebClient defaultClient(int maxBytes) {
    return WebClient.builder()
        .codecs(config -> config.defaultCodecs().maxInMemorySize(maxBytes))
        .build();
  }

  @Override
  public UpstreamResponse invoke(UpstreamRequest request) {
    long start = System.nanoTime();
    try {
      WebClient.RequestBodySpec spec =
          client
              .method(org.springframework.http.HttpMethod.valueOf(request.method()))
              .uri(URI.create(request.url()))
              .headers(headers -> request.headers().forEach(headers::set));

      Mono<UpstreamResponse> exchange =
          (request.body().length == 0
              ? spec.exchangeToMono(
                  response ->
                      response
                          .bodyToMono(byte[].class)
                          .defaultIfEmpty(new byte[0])
                          .map(body -> response(response, body, start)))
              : spec.body(BodyInserters.fromValue(request.body()))
                  .exchangeToMono(
                      response ->
                          response
                              .bodyToMono(byte[].class)
                              .defaultIfEmpty(new byte[0])
                              .map(body -> response(response, body, start))));

      UpstreamResponse response = exchange.block(request.timeout());
      if (response == null) {
        throw new UpstreamUnavailableException("Upstream returned no response");
      }
      return response;
    } catch (UpstreamUnavailableException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new UpstreamUnavailableException("Upstream request failed: " + e.getMessage(), e);
    }
  }

  private static UpstreamResponse response(
      org.springframework.web.reactive.function.client.ClientResponse response,
      byte[] body,
      long start) {
    Map<String, String> headers = new LinkedHashMap<>();
    response
        .headers()
        .asHttpHeaders()
        .forEach((name, values) -> headers.put(name, String.join(",", values)));
    String contentType =
        response
            .headers()
            .contentType()
            .map(Object::toString)
            .orElse(headers.getOrDefault(HttpHeaders.CONTENT_TYPE, "application/octet-stream"));
    long duration = (System.nanoTime() - start) / 1_000_000;
    return new UpstreamResponse(
        response.statusCode().value(), headers, body, contentType, duration);
  }
}
