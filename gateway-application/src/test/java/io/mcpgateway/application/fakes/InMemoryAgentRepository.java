package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.AgentRepository;
import io.mcpgateway.domain.agent.Agent;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.gateway.TenantId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Hand-written fake for agent clients. */
public final class InMemoryAgentRepository implements AgentRepository {

  private final Map<AgentId, Agent> stored = new LinkedHashMap<>();

  @Override
  public Agent save(Agent agent) {
    stored.put(agent.id(), agent);
    return agent;
  }

  @Override
  public Optional<Agent> findById(AgentId id) {
    return Optional.ofNullable(stored.get(id));
  }

  @Override
  public Optional<Agent> findByApiKeyHash(String apiKeyHash) {
    return stored.values().stream()
        .filter(agent -> agent.apiKeyHash().equals(apiKeyHash))
        .findFirst();
  }

  @Override
  public List<Agent> findByTenant(TenantId tenantId) {
    return stored.values().stream().filter(agent -> agent.tenantId().equals(tenantId)).toList();
  }
}
