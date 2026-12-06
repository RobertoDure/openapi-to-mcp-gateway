package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.gateway.GatewayId;
import java.time.Instant;

/** Filters for an audit page. */
public record AuditQuery(
    GatewayId gatewayId, AgentId agentId, Instant from, Instant to, int offset, int limit) {}
