package io.mcpgateway.domain.agent;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.UUID;

/** Identity of an agent client. */
public record AgentId(UUID value) {

  public AgentId {
    if (value == null) {
      throw new DomainValidationException("AgentId must not be null");
    }
  }

  public static AgentId of(UUID value) {
    return new AgentId(value);
  }

  public static AgentId of(String value) {
    try {
      return new AgentId(UUID.fromString(value));
    } catch (IllegalArgumentException e) {
      throw new DomainValidationException("AgentId is not a UUID: " + value);
    }
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
