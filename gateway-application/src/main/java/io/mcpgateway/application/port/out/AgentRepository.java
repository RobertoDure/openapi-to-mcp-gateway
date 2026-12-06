package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.agent.Agent;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.gateway.TenantId;
import java.util.List;
import java.util.Optional;

/** Agent clients and their scopes. Only API-key hashes are stored. */
public interface AgentRepository {

  Agent save(Agent agent);

  Optional<Agent> findById(AgentId id);

  Optional<Agent> findByApiKeyHash(String apiKeyHash);

  List<Agent> findByTenant(TenantId tenantId);
}
