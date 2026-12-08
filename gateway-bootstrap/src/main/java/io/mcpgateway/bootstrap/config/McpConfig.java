package io.mcpgateway.bootstrap.config;

import io.mcpgateway.adapter.in.mcp.CallerContext;
import io.mcpgateway.adapter.in.mcp.GatewayServerRegistry;
import io.mcpgateway.adapter.in.mcp.McpEndpoint;
import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.port.in.GetGateway;
import io.mcpgateway.application.port.in.InvokeTool;
import io.mcpgateway.application.port.in.ListTools;
import io.mcpgateway.domain.policy.ScopePolicy;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

/** Wires the per-gateway MCP servers. */
@Configuration
public class McpConfig {

  @Bean
  GatewayServerRegistry gatewayServerRegistry(
      ListTools listTools,
      GetGateway getGateway,
      InvokeTool invokeTool,
      ScopePolicy scopePolicy,
      GatewayProperties properties) {
    String secret = properties.getMcp().getRequestStateSecret();
    return new GatewayServerRegistry(
        listTools,
        getGateway,
        invokeTool,
        scopePolicy,
        properties.getMcp().getMaxServers(),
        request -> {
          Object attribute = request.attribute(CallerContext.REQUEST_ATTRIBUTE).orElse(null);
          return attribute instanceof CallerIdentity caller ? caller : null;
        },
        secret == null || secret.isBlank() ? null : secret.getBytes(StandardCharsets.UTF_8));
  }

  @Bean
  McpEndpoint mcpEndpoint(GatewayServerRegistry registry) {
    return new McpEndpoint(registry);
  }

  @Bean
  RouterFunction<ServerResponse> mcpRouterFunction(McpEndpoint endpoint) {
    return endpoint.routerFunction();
  }
}
