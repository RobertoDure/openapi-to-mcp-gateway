package io.mcpgateway.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.adapter.in.mcp.GatewayServerRegistry;
import io.mcpgateway.application.command.CreateGatewayCommand;
import io.mcpgateway.application.fakes.TestFixtures;
import io.mcpgateway.application.port.in.CreateGateway;
import io.mcpgateway.application.port.in.DeleteGateway;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.domain.gateway.GatewayId;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** A real MCP client round trip against two gateways, through the real Spring MVC stack. */
@SpringBootTest(
    classes = TestMcpApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class McpRoundTripTest {

  @LocalServerPort int port;

  @Autowired CreateGateway createGateway;
  @Autowired DeleteGateway deleteGateway;
  @Autowired GatewayServerRegistry registry;

  @Test
  void twoGatewaysExposeOnlyTheirOwnTools() {
    GatewayView pets = create("pets", "https://spec.test/pets");
    GatewayView weather = create("weather", "https://spec.test/weather");

    McpSyncClient petsClient = client(pets);
    assertThat(petsClient.discover().supportedVersions()).contains("2026-07-28");
    assertThat(petsClient.listTools().list().tools())
        .extracting(McpSchema.Tool::name)
        .containsExactlyInAnyOrder("getPet", "listPets", "createPet");

    McpSchema.CallToolResult result =
        petsClient.tool("getPet").arguments(Map.of("petId", "7")).call();
    assertThat(result.isError()).isFalse();
    assertThat(result.content()).isNotEmpty();

    McpSyncClient weatherClient = client(weather);
    assertThat(weatherClient.listTools().list().tools())
        .extracting(McpSchema.Tool::name)
        .containsExactly("getWeather");

    // The client refuses to call a tool the server did not list: isolation is enforced
    // before a request is even sent.
    assertThatThrownBy(() -> weatherClient.tool("getPet").arguments(Map.of("petId", "7")).call())
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("isn't listed");

    assertThat(registry.size()).isEqualTo(2);
  }

  @Test
  void createDeleteLoopDoesNotGrowTheServerCache() {
    for (int i = 0; i < 50; i++) {
      GatewayView view = create("loop-" + i, "https://spec.test/pets?i=" + i);
      registry.acquire(GatewayId.of(view.gatewayId()));
      assertThat(registry.size()).isLessThanOrEqualTo(8);
    }
    assertThat(registry.size()).isEqualTo(8);

    for (int i = 0; i < 50; i++) {
      GatewayView view = create("delete-" + i, "https://spec.test/pets?d=" + i);
      GatewayId id = GatewayId.of(view.gatewayId());
      registry.acquire(id);
      deleteGateway.handle(id);
      assertThatThrownBy(() -> registry.acquire(id)).isInstanceOf(RuntimeException.class);
      assertThat(registry.size()).isLessThanOrEqualTo(8);
    }
    assertThat(registry.size()).isLessThanOrEqualTo(8);
  }

  private GatewayView create(String name, String url) {
    return createGateway.handle(new CreateGatewayCommand(name, url, null, TestFixtures.TENANT));
  }

  private McpSyncClient client(GatewayView view) {
    HttpClientMcpTransport transport =
        HttpClientMcpTransport.builder("http://localhost:" + port + "/mcp/" + view.gatewayId())
            .build();
    return McpClient.sync(transport).build();
  }
}
