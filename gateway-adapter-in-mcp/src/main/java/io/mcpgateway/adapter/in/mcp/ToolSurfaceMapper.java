package io.mcpgateway.adapter.in.mcp;

import io.mcpgateway.application.result.ToolView;
import io.mcpgateway.domain.agent.Scopes;
import io.mcpgateway.domain.policy.ScopePolicy;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import io.modelcontextprotocol.modern.server.feature.McpSyncToolRepository;
import io.modelcontextprotocol.modern.server.feature.ToolsPage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Maps application tool views to SDK tool definitions and back. */
public final class ToolSurfaceMapper {

  private final ScopePolicy scopePolicy;
  private final CallToolHandler callToolHandler;
  private final io.mcpgateway.domain.gateway.GatewayId gatewayId;

  public ToolSurfaceMapper(
      ScopePolicy scopePolicy,
      CallToolHandler callToolHandler,
      io.mcpgateway.domain.gateway.GatewayId gatewayId) {
    this.scopePolicy = scopePolicy;
    this.callToolHandler = callToolHandler;
    this.gatewayId = gatewayId;
  }

  public McpSchema.Tool toTool(ToolView view) {
    return McpSchema.Tool.builder(view.name(), view.inputSchema())
        .description(view.description())
        .build();
  }

  /** A tool repository that shows only the tools the caller's scopes permit. */
  public McpSyncToolRepository repository(List<ToolView> tools) {
    Map<String, ToolView> byName = new LinkedHashMap<>();
    for (ToolView tool : tools) {
      byName.put(tool.name(), tool);
    }
    return new ScopedRepository(byName);
  }

  private final class ScopedRepository implements McpSyncToolRepository {

    private final Map<String, ToolView> byName;

    private ScopedRepository(Map<String, ToolView> byName) {
      this.byName = byName;
    }

    @Override
    public ToolsPage list(McpRequestContext context, String cursor) {
      Scopes scopes = callerScopes(context);
      List<McpSchema.Tool> visible = new ArrayList<>();
      for (ToolView tool : byName.values()) {
        if (scopePolicy.permits(scopes, tool.requiredScopes())) {
          visible.add(toTool(tool));
        }
      }
      return ToolsPage.of(visible);
    }

    @Override
    public McpSyncTool find(McpRequestContext context, String name) {
      ToolView view = byName.get(name);
      Scopes scopes = callerScopes(context);
      if (view == null || !scopePolicy.permits(scopes, view.requiredScopes())) {
        return null;
      }
      return McpSyncTool.of(
          toTool(view),
          (ctx, request) ->
              McpSyncResponse.result(
                  callToolHandler.handle(
                      CallerContext.caller(ctx.transportContext()).orElse(null),
                      gatewayId,
                      request)));
    }

    private Scopes callerScopes(McpRequestContext context) {
      return CallerContext.caller(context.transportContext())
          .map(io.mcpgateway.application.command.CallerIdentity::scopes)
          .orElse(Scopes.empty());
    }
  }
}
