package io.mcpgateway.adapter.out.external.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import io.mcpgateway.domain.exception.UpstreamUnavailableException;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import io.mcpgateway.domain.invocation.UpstreamResponse;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WebClientUpstreamInvokerTest {

  private HttpServer server;
  private int port;

  @BeforeEach
  void start() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/echo",
        exchange -> {
          String method = exchange.getRequestMethod();
          String auth = exchange.getRequestHeaders().getFirst("Authorization");
          byte[] body = exchange.getRequestBody().readAllBytes();
          String response =
              method
                  + ":"
                  + (auth == null ? "-" : auth)
                  + ":"
                  + new String(body, StandardCharsets.UTF_8);
          exchange.getResponseHeaders().add("Content-Type", "application/json");
          exchange.sendResponseHeaders(201, response.getBytes(StandardCharsets.UTF_8).length);
          exchange.getResponseBody().write(response.getBytes(StandardCharsets.UTF_8));
          exchange.close();
        });
    server.start();
    port = server.getAddress().getPort();
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  @Test
  void sendsMethodHeadersBodyAndReturnsPlainTypes() {
    WebClientUpstreamInvoker invoker =
        new WebClientUpstreamInvoker(WebClientUpstreamInvoker.defaultClient(1024 * 1024));
    UpstreamRequest request =
        new UpstreamRequest(
            "POST",
            "http://127.0.0.1:" + port + "/echo",
            Map.of("Authorization", "Bearer gateway-token"),
            "{\"a\":1}".getBytes(StandardCharsets.UTF_8),
            Duration.ofSeconds(5));

    UpstreamResponse response = invoker.invoke(request);

    assertThat(response.status()).isEqualTo(201);
    assertThat(response.contentType()).startsWith("application/json");
    assertThat(new String(response.body(), StandardCharsets.UTF_8))
        .isEqualTo("POST:Bearer gateway-token:{\"a\":1}");
    assertThat(response.durationMillis()).isGreaterThanOrEqualTo(0);
  }

  @Test
  void mapsConnectionFailuresToADomainException() {
    WebClientUpstreamInvoker invoker =
        new WebClientUpstreamInvoker(WebClientUpstreamInvoker.defaultClient(1024));
    UpstreamRequest request =
        new UpstreamRequest(
            "GET", "http://127.0.0.1:1/nothing", Map.of(), new byte[0], Duration.ofMillis(500));
    assertThatThrownBy(() -> invoker.invoke(request))
        .isInstanceOf(UpstreamUnavailableException.class);
  }
}
