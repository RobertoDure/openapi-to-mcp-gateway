package io.mcpgateway.domain.policy;

import io.mcpgateway.domain.operation.HttpMethod;

/** Write methods require an explicit confirmation policy at deployment time. */
public final class MutatingMethodPolicy {

  public boolean isMutating(HttpMethod method) {
    return method == HttpMethod.POST
        || method == HttpMethod.PUT
        || method == HttpMethod.PATCH
        || method == HttpMethod.DELETE;
  }
}
