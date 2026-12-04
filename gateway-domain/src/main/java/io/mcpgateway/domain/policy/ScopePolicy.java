package io.mcpgateway.domain.policy;

import io.mcpgateway.domain.agent.Scopes;
import java.util.Set;

/** Scope checks are all-of and case-sensitive; an unauthorized tool is absent, not 403. */
public final class ScopePolicy {

  public boolean permits(Scopes caller, Set<String> required) {
    if (required == null || required.isEmpty()) {
      return true;
    }
    if (caller == null) {
      return false;
    }
    return caller.containsAll(required);
  }
}
