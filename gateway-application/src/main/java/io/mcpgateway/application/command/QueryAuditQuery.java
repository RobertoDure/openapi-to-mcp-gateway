package io.mcpgateway.application.command;

import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.TenantId;
import java.time.Instant;

/** Filter and page audit events. */
public record QueryAuditQuery(
    TenantId tenantId,
    GatewayId gatewayId,
    AgentId agentId,
    Instant from,
    Instant to,
    int page,
    int size) {

  public QueryAuditQuery {
    if (tenantId == null) {
      throw new IllegalArgumentException("tenantId is required");
    }
    if (page < 0 || size < 1 || size > 200) {
      throw new IllegalArgumentException("Invalid pagination");
    }
  }
}
