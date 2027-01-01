package io.mcpgateway.application.command;

import io.mcpgateway.domain.gateway.GatewayId;

/** Replace or preserve the gateway-owned upstream credential. */
public record UpdateGatewayCredentialCommand(
    GatewayId gatewayId, String kind, String parameterName, String secret) {

  public UpdateGatewayCredentialCommand {
    if (gatewayId == null) {
      throw new IllegalArgumentException("gatewayId is required");
    }
  }
}
