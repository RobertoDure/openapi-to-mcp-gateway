package io.mcpgateway.domain.gateway;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.UUID;

/** Identity of a tenant. Tenants own gateways and agents. */
public record TenantId(UUID value) {

  public TenantId {
    if (value == null) {
      throw new DomainValidationException("TenantId must not be null");
    }
  }

  public static TenantId of(UUID value) {
    return new TenantId(value);
  }

  public static TenantId of(String value) {
    try {
      return new TenantId(UUID.fromString(value));
    } catch (IllegalArgumentException e) {
      throw new DomainValidationException("TenantId is not a UUID: " + value);
    }
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
