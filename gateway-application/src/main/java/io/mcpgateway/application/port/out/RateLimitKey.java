package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.gateway.GatewayId;

/** Quotas are per gateway per caller. */
public record RateLimitKey(GatewayId gatewayId, AgentId agentId) {

  public RateLimitKey {
    if (gatewayId == null || agentId == null) {
      throw new IllegalArgumentException("RateLimitKey requires gateway and agent");
    }
  }
}
