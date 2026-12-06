package io.mcpgateway.application.command;

import io.mcpgateway.domain.gateway.GatewayId;
import java.util.Map;

/** Call one tool on one gateway as an authenticated caller. */
public record InvokeToolCommand(
    GatewayId gatewayId, String toolName, Map<String, Object> arguments, CallerIdentity caller) {

  public InvokeToolCommand {
    if (gatewayId == null || toolName == null || toolName.isBlank() || caller == null) {
      throw new IllegalArgumentException("gatewayId, toolName, and caller are required");
    }
    arguments = arguments == null ? Map.of() : Map.copyOf(arguments);
  }
}
