package io.mcpgateway.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Persistence record for a gateway. No domain logic. */
@Entity
@Table(name = "gateway")
public class GatewayEntity {

  @Id private UUID id;

  @Column(name = "tenant_id", nullable = false)
  private UUID tenantId;

  @Column(nullable = false)
  private String name;

  @Column(name = "spec_url")
  private String specUrl;

  @Column(name = "spec_document", nullable = false, columnDefinition = "text")
  private String specDocument;

  @Column(name = "spec_hash", nullable = false)
  private String specHash;

  @Column(name = "base_url", nullable = false)
  private String baseUrl;

  @Column(nullable = false)
  private String status;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected GatewayEntity() {}

  public GatewayEntity(
      UUID id,
      UUID tenantId,
      String name,
      String specUrl,
      String specDocument,
      String specHash,
      String baseUrl,
      String status,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.tenantId = tenantId;
    this.name = name;
    this.specUrl = specUrl;
    this.specDocument = specDocument;
    this.specHash = specHash;
    this.baseUrl = baseUrl;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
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

  public String getSpecUrl() {
    return specUrl;
  }

  public String getSpecDocument() {
    return specDocument;
  }

  public String getSpecHash() {
    return specHash;
  }

  public String getBaseUrl() {
    return baseUrl;
  }

  public String getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void update(
      String name,
      String specUrl,
      String specDocument,
      String specHash,
      String baseUrl,
      String status,
      Instant updatedAt) {
    this.name = name;
    this.specUrl = specUrl;
    this.specDocument = specDocument;
    this.specHash = specHash;
    this.baseUrl = baseUrl;
    this.status = status;
    this.updatedAt = updatedAt;
  }
}
