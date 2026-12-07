package io.mcpgateway.adapter.out.spec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import io.mcpgateway.domain.exception.UnsupportedSpecificationException;
import io.mcpgateway.domain.operation.SpecDocument;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SsrfGuardedSpecFetcherTest {

  private HttpServer server;
  private int port;

  @BeforeEach
  void startServer() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/openapi.json",
        exchange -> {
          byte[] body = "{\"openapi\":\"3.0.1\"}".getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().add("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, body.length);
          exchange.getResponseBody().write(body);
          exchange.close();
        });
    server.createContext(
        "/redirect",
        exchange -> {
          exchange.getResponseHeaders().add("Location", "http://169.254.169.254/latest/meta-data");
          exchange.sendResponseHeaders(302, -1);
          exchange.close();
        });
    server.start();
    port = server.getAddress().getPort();
  }

  @AfterEach
  void stopServer() {
    server.stop(0);
  }

  @Test
  void fetchesAValidDocumentWhenPrivateAddressesAreAllowed() {
    SsrfGuardedSpecFetcher fetcher = fetcher(true);
    SpecDocument document = fetcher.fetch("http://127.0.0.1:" + port + "/openapi.json");
    assertThat(document.text()).contains("openapi");
    assertThat(document.contentType()).startsWith("application/json");
  }

  @Test
  void rejectsTheMetadataServiceBeforeConnecting() {
    SsrfGuardedSpecFetcher fetcher = fetcher(false);
    assertThatThrownBy(() -> fetcher.fetch("http://169.254.169.254/latest/meta-data"))
        .isInstanceOf(UnsupportedSpecificationException.class);
  }

  @Test
  void rejectsARedirectToTheMetadataService() {
    SsrfGuardedSpecFetcher fetcher = fetcher(true);
    assertThatThrownBy(() -> fetcher.fetch("http://127.0.0.1:" + port + "/redirect"))
        .isInstanceOf(UnsupportedSpecificationException.class)
        .hasMessageContaining("forbidden");
  }

  @Test
  void rejectsFileSchemesWithoutTouchingTheDisk() {
    SsrfGuardedSpecFetcher fetcher = fetcher(true);
    assertThatThrownBy(() -> fetcher.fetch("file:///etc/passwd"))
        .isInstanceOf(UnsupportedSpecificationException.class)
        .hasMessageContaining("scheme");
  }

  private SsrfGuardedSpecFetcher fetcher(boolean allowPrivate) {
    return new SsrfGuardedSpecFetcher(
        new SpecFetchProperties(List.of(), 3, Duration.ofSeconds(5), 1024 * 1024, allowPrivate),
        host -> {
          try {
            return InetAddress.getAllByName(host);
          } catch (Exception e) {
            throw new IllegalStateException(e);
          }
        },
        null);
  }
}
