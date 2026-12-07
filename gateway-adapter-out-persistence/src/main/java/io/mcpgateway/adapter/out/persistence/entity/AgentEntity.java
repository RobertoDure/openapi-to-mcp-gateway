package io.mcpgateway.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Persistence record for an agent client. */
@Entity
@Table(name = "agent_client")
public class AgentEntity {

  @Id private UUID id;

  @Column(name = "tenant_id", nullable = false)
  private UUID tenantId;

  @Column(nullable = false)
  private String name;

  @Column(name = "scopes_json", columnDefinition = "jsonb", nullable = false)
  private String scopesJson;

  @Column(name = "api_key_hash", nullable = false, unique = true)
  private String apiKeyHash;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected AgentEntity() {}

  public AgentEntity(
      UUID id,
      UUID tenantId,
      String name,
      String scopesJson,
      String apiKeyHash,
      Instant createdAt) {
    this.id = id;
    this.tenantId = tenantId;
    this.name = name;
    this.scopesJson = scopesJson;
    this.apiKeyHash = apiKeyHash;
    this.createdAt = createdAt;
  }

  public UUID getId() {
    return id;
  }

  public UUID getTenantId() {
    return tenantId;
  }

  public String getName() {
    return name;
  }

  public String getScopesJson() {
    return scopesJson;
  }

  public String getApiKeyHash() {
    return apiKeyHash;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
