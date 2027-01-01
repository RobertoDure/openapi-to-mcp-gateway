package io.mcpgateway.application.command;

import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.TenantId;

/** Edit the operator-facing details of an existing gateway. */
public record UpdateGatewayCommand(
    GatewayId gatewayId, TenantId tenantId, String name, String baseUrl, String specUrl) {

  public UpdateGatewayCommand {
    if (gatewayId == null || tenantId == null) {
      throw new IllegalArgumentException("gatewayId and tenantId are required");
    }
  }
}
