package io.mcpgateway.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Persistence record for a gateway-owned downstream credential. */
@Entity
@Table(name = "upstream_credential")
public class UpstreamCredentialEntity {

  @Id private UUID id;

  @Column(name = "gateway_id", nullable = false, unique = true)
  private UUID gatewayId;

  @Column(nullable = false)
  private String kind;

  @Column(name = "parameter_name", nullable = false)
  private String parameterName;

  @Column(nullable = false, columnDefinition = "bytea")
  private byte[] ciphertext;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected UpstreamCredentialEntity() {}

  public UpstreamCredentialEntity(
      UUID id,
      UUID gatewayId,
      String kind,
      String parameterName,
      byte[] ciphertext,
      Instant createdAt) {
    this.id = id;
    this.gatewayId = gatewayId;
    this.kind = kind;
    this.parameterName = parameterName;
    this.ciphertext = ciphertext;
    this.createdAt = createdAt;
  }

  public UUID getId() {
    return id;
  }

  public UUID getGatewayId() {
    return gatewayId;
  }

  public String getKind() {
    return kind;
  }

  public String getParameterName() {
    return parameterName;
  }

  public byte[] getCiphertext() {
    return ciphertext;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void update(String kind, String parameterName, byte[] ciphertext, Instant at) {
    this.kind = kind;
    this.parameterName = parameterName;
    this.ciphertext = ciphertext;
    this.createdAt = at;
  }
}
