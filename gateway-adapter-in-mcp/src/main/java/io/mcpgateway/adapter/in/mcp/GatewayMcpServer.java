package io.mcpgateway.adapter.in.mcp;

import io.mcpgateway.domain.gateway.GatewayId;
import io.modelcontextprotocol.modern.server.McpServer;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcModernServerTransport;

/** One gateway's SDK server and its transport. */
public record GatewayMcpServer(
    GatewayId gatewayId,
    String fingerprint,
    int toolCount,
    McpServer server,
    WebMvcModernServerTransport transport) {

  public void close() {
    try {
      transport.closeGracefully().block(java.time.Duration.ofSeconds(5));
    } catch (RuntimeException ignored) {
      // Shutdown must not fail because one transport did not stop cleanly.
    }
  }
}
