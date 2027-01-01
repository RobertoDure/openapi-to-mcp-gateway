package io.mcpgateway.domain.gateway;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.time.Instant;

/**
 * A registered API surface. The specification is kept so an inline import can be refreshed without
 * retaining the original URL.
 */
public record Gateway(
    GatewayId id,
    TenantId tenantId,
    String name,
    String specUrl,
    String specDocument,
    SpecHash specHash,
    String baseUrl,
    GatewayStatus status,
    Instant createdAt,
    Instant updatedAt) {

  public Gateway {
    if (id == null || tenantId == null) {
      throw new DomainValidationException("Gateway id and tenant are required");
    }
    if (name == null || name.isBlank()) {
      throw new DomainValidationException("Gateway name must not be blank");
    }
    if (specDocument == null || specDocument.isBlank()) {
      throw new DomainValidationException("Gateway must retain its specification");
    }
    if (specHash == null || baseUrl == null || baseUrl.isBlank()) {
      throw new DomainValidationException("Gateway requires a spec hash and base URL");
    }
    if (status == null || createdAt == null || updatedAt == null) {
      throw new DomainValidationException("Gateway requires status and timestamps");
    }
  }

  public Gateway withStatus(GatewayStatus newStatus, Instant at) {
    return new Gateway(
        id, tenantId, name, specUrl, specDocument, specHash, baseUrl, newStatus, createdAt, at);
  }

  /** Updates the operator-editable gateway details without changing its imported tools. */
  public Gateway withDetails(String newName, String newSpecUrl, String newBaseUrl, Instant at) {
    return new Gateway(
        id,
        tenantId,
        newName,
        newSpecUrl,
        specDocument,
        specHash,
        newBaseUrl,
        status,
        createdAt,
        at);
  }
}
