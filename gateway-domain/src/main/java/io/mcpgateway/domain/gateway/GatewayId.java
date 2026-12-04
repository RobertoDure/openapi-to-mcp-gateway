package io.mcpgateway.domain.gateway;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.UUID;

/** Identity of a registered gateway. */
public record GatewayId(UUID value) {

  public GatewayId {
    if (value == null) {
      throw new DomainValidationException("GatewayId must not be null");
    }
  }

  public static GatewayId of(UUID value) {
    return new GatewayId(value);
  }

  public static GatewayId of(String value) {
    try {
      return new GatewayId(UUID.fromString(value));
    } catch (IllegalArgumentException e) {
      throw new DomainValidationException("GatewayId is not a UUID: " + value);
    }
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
