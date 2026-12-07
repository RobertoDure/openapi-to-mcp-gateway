package io.mcpgateway.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Append-only audit record. */
@Entity
@Table(name = "audit_event")
public class AuditEntity {

  @Id private UUID id;

  @Column(name = "tenant_id", nullable = false)
  private UUID tenantId;

  @Column(name = "agent_id")
  private UUID agentId;

  @Column(name = "gateway_id", nullable = false)
  private UUID gatewayId;

  @Column(name = "tool_name", nullable = false)
  private String toolName;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Column(name = "latency_millis", nullable = false)
  private long latencyMillis;

  @Column(nullable = false)
  private String outcome;

  @Column(name = "request_fingerprint", nullable = false)
  private String requestFingerprint;

  protected AuditEntity() {}

  public AuditEntity(
      UUID id,
      UUID tenantId,
      UUID agentId,
      UUID gatewayId,
      String toolName,
      Instant occurredAt,
      long latencyMillis,
      String outcome,
      String requestFingerprint) {
    this.id = id;
    this.tenantId = tenantId;
    this.agentId = agentId;
    this.gatewayId = gatewayId;
    this.toolName = toolName;
    this.occurredAt = occurredAt;
    this.latencyMillis = latencyMillis;
    this.outcome = outcome;
    this.requestFingerprint = requestFingerprint;
  }

  public UUID getId() {
    return id;
  }

  public UUID getTenantId() {
    return tenantId;
  }

  public UUID getAgentId() {
    return agentId;
  }

  public UUID getGatewayId() {
    return gatewayId;
  }

  public String getToolName() {
    return toolName;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }

  public long getLatencyMillis() {
    return latencyMillis;
  }

  public String getOutcome() {
    return outcome;
  }

  public String getRequestFingerprint() {
    return requestFingerprint;
  }
}
