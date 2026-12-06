package io.mcpgateway.application.result;

import java.util.Set;
import java.util.UUID;

/** Returned exactly once at provisioning time; the key is not recoverable afterwards. */
public record AgentCredentials(UUID agentId, String name, String apiKey, Set<String> scopes) {

  public AgentCredentials {
    scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
  }
}
