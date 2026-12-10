package io.mcpgateway.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.application.command.CreateGatewayCommand;
import io.mcpgateway.application.fakes.TestFixtures;
import io.mcpgateway.application.port.in.CreateGateway;
import io.mcpgateway.application.result.GatewayView;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

/**
 * Boots the real composition root with H2 and security off, then drives the REST admin API and the
 * MCP client against it. This catches wiring the slice tests cannot.
 */
@SpringBootTest(
    classes = GatewayApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "spring.datasource.url=jdbc:h2:mem:app;MODE=PostgreSQL;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS VARCHAR;DB_CLOSE_DELAY=-1",
      "spring.datasource.driver-class-name=org.h2.Driver",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "spring.flyway.enabled=false",
      "gateway.security.enabled=false",
      "gateway.dev.tenant-id=00000000-0000-0000-0000-000000000001",
      "gateway.dev.agent-id=00000000-0000-0000-0000-000000000002",
      "gateway.dev.scopes=pets:read,pets:write,read:pets,write:pets",
      "gateway.rate-limit.fail-open=true",
      "spring.data.redis.port=1",
      "management.health.redis.enabled=false"
    })
@ActiveProfiles("smoke")
class ApplicationSmokeTest {

  @LocalServerPort int port;
  @Autowired CreateGateway createGateway;

  @Test
  void realContextServesRestAndModernMcp() throws Exception {
    String spec;
    try (InputStream in = getClass().getResourceAsStream("/petstore.json")) {
      spec = new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
    GatewayView gateway =
        createGateway.handle(new CreateGatewayCommand("petstore", null, spec, TestFixtures.TENANT));
    assertThat(gateway.toolCount()).isEqualTo(19);

    HttpClient http = HttpClient.newHttpClient();
    HttpResponse<String> list =
        http.send(
            HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/gateways"))
                .header("X-Tenant-Id", TestFixtures.TENANT.value().toString())
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString());
    assertThat(list.statusCode()).isEqualTo(200);
    assertThat(list.body()).contains("petstore");

    HttpClientMcpTransport transport =
        HttpClientMcpTransport.builder("http://localhost:" + port + "/mcp/" + gateway.gatewayId())
            .build();
    McpSyncClient client = McpClient.sync(transport).build();
    assertThat(client.discover().supportedVersions()).contains("2026-07-28");
    assertThat(client.listTools().list().tools()).extracting(McpSchema.Tool::name).hasSize(19);
  }
}
