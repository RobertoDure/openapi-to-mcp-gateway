package io.mcpgateway.domain.agent;

import io.mcpgateway.domain.exception.DomainValidationException;
import io.mcpgateway.domain.gateway.TenantId;
import java.time.Instant;

/** A provisioned agent client. Only the hash of its API key is stored. */
public record Agent(
    AgentId id,
    TenantId tenantId,
    String name,
    Scopes scopes,
    String apiKeyHash,
    Instant createdAt) {

  public Agent {
    if (id == null || tenantId == null || scopes == null) {
      throw new DomainValidationException("Agent requires id, tenant, and scopes");
    }
    if (name == null || name.isBlank()) {
      throw new DomainValidationException("Agent name must not be blank");
    }
    if (apiKeyHash == null || apiKeyHash.isBlank() || createdAt == null) {
      throw new DomainValidationException("Agent requires an API key hash and timestamp");
    }
  }
}
