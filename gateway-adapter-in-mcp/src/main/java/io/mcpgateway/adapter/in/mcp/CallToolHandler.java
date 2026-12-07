package io.mcpgateway.adapter.in.mcp;

import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.command.InvokeToolCommand;
import io.mcpgateway.application.exception.ApplicationException;
import io.mcpgateway.application.port.in.InvokeTool;
import io.mcpgateway.application.result.ToolResult;
import io.mcpgateway.domain.exception.DomainException;
import io.mcpgateway.domain.gateway.GatewayId;
import io.modelcontextprotocol.modern.McpSchema;
import java.util.List;
import java.util.Map;

/** SDK request to command to result. Tool failures are results, not protocol errors. */
public final class CallToolHandler {

  private final InvokeTool invokeTool;

  public CallToolHandler(InvokeTool invokeTool) {
    this.invokeTool = invokeTool;
  }

  public McpSchema.CallToolResult handle(
      CallerIdentity caller, GatewayId gatewayId, McpSchema.CallToolRequest request) {
    if (caller == null) {
      return error("Caller is not authenticated");
    }
    Map<String, Object> arguments = request.arguments() == null ? Map.of() : request.arguments();
    try {
      ToolResult result =
          invokeTool.handle(new InvokeToolCommand(gatewayId, request.name(), arguments, caller));
      return McpSchema.CallToolResult.builder()
          .content(List.of(McpSchema.TextContent.builder(result.text()).build()))
          .isError(result.error())
          .build();
    } catch (DomainException | ApplicationException e) {
      return error(e.getMessage());
    }
  }

  private static McpSchema.CallToolResult error(String message) {
    return McpSchema.CallToolResult.builder()
        .content(List.of(McpSchema.TextContent.builder(message).build()))
        .isError(true)
        .build();
  }
}
