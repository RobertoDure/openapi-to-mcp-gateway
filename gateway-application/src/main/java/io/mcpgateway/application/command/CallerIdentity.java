package io.mcpgateway.application.command;

import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.agent.Scopes;
import io.mcpgateway.domain.exception.DomainValidationException;
import io.mcpgateway.domain.gateway.TenantId;

/** The authenticated caller, resolved at the edge from a bearer credential. */
public record CallerIdentity(AgentId agentId, TenantId tenantId, Scopes scopes) {

  public CallerIdentity {
    if (agentId == null || tenantId == null || scopes == null) {
      throw new DomainValidationException("CallerIdentity requires agent, tenant, and scopes");
    }
  }
}
