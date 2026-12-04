package io.mcpgateway.domain.audit;

import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.exception.DomainValidationException;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.TenantId;
import io.mcpgateway.domain.invocation.InvocationOutcome;
import java.time.Instant;

/** One append-only audit record. Arguments appear only as a fingerprint. */
public record AuditEntry(
    java.util.UUID id,
    TenantId tenantId,
    AgentId agentId,
    GatewayId gatewayId,
    String toolName,
    Instant occurredAt,
    long latencyMillis,
    InvocationOutcome outcome,
    String requestFingerprint) {

  public AuditEntry {
    if (id == null
        || tenantId == null
        || gatewayId == null
        || occurredAt == null
        || outcome == null) {
      throw new DomainValidationException("AuditEntry is missing required fields");
    }
    if (toolName == null || toolName.isBlank()) {
      throw new DomainValidationException("AuditEntry requires a tool name");
    }
    if (latencyMillis < 0) {
      throw new DomainValidationException("AuditEntry latency must not be negative");
    }
    if (requestFingerprint == null || !requestFingerprint.matches("[0-9a-f]{64}")) {
      throw new DomainValidationException("AuditEntry requires a SHA-256 fingerprint");
    }
  }
}
