package io.mcpgateway.adapter.in.mcp;

import io.mcpgateway.application.exception.NotFound;
import io.mcpgateway.domain.exception.DomainValidationException;
import io.mcpgateway.domain.gateway.GatewayId;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerResponse;

/** Spring MVC entry point. Dispatch only: every protocol decision belongs to the SDK. */
public final class McpEndpoint {

  private final GatewayServerRegistry registry;

  public McpEndpoint(GatewayServerRegistry registry) {
    this.registry = registry;
  }

  public RouterFunction<ServerResponse> routerFunction() {
    return RouterFunctions.route()
        .POST(
            GatewayServerRegistry.MCP_ENDPOINT,
            request -> {
              GatewayId gatewayId;
              try {
                gatewayId = GatewayId.of(request.pathVariable("gatewayId"));
              } catch (DomainValidationException e) {
                return ServerResponse.badRequest().body("Invalid gateway id");
              }
              GatewayMcpServer server;
              try {
                server = registry.acquire(gatewayId);
              } catch (NotFound e) {
                return ServerResponse.notFound().build();
              }
              return server
                  .transport()
                  .getRouterFunction()
                  .route(request)
                  .orElseThrow()
                  .handle(request);
            })
        .build();
  }
}
