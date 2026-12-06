package io.mcpgateway.application.command;

import io.mcpgateway.domain.gateway.TenantId;
import java.util.Set;

/** Create an agent client with a set of scopes. */
public record ProvisionAgentCommand(TenantId tenantId, String name, Set<String> scopes) {

  public ProvisionAgentCommand {
    if (tenantId == null || name == null || name.isBlank()) {
      throw new IllegalArgumentException("tenantId and name are required");
    }
    scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
  }
}
