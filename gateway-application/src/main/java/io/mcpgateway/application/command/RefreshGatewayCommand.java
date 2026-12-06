package io.mcpgateway.application.command;

import io.mcpgateway.domain.gateway.GatewayId;

/** Re-import the specification behind a gateway. */
public record RefreshGatewayCommand(GatewayId gatewayId) {

  public RefreshGatewayCommand {
    if (gatewayId == null) {
      throw new IllegalArgumentException("gatewayId is required");
    }
  }
}
