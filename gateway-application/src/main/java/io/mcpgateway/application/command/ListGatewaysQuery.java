package io.mcpgateway.application.command;

import io.mcpgateway.domain.gateway.TenantId;

/** Page over the gateways of a tenant. */
public record ListGatewaysQuery(TenantId tenantId, int page, int size) {

  public ListGatewaysQuery {
    if (tenantId == null) {
      throw new IllegalArgumentException("tenantId is required");
    }
    if (page < 0 || size < 1 || size > 200) {
      throw new IllegalArgumentException("Invalid pagination");
    }
  }
}
