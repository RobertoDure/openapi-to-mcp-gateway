package io.mcpgateway.adapter.out.persistence;

import io.mcpgateway.adapter.out.persistence.mapper.AgentEntityMapper;
import io.mcpgateway.adapter.out.persistence.repository.AgentJpaRepository;
import io.mcpgateway.application.port.out.AgentRepository;
import io.mcpgateway.domain.agent.Agent;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.gateway.TenantId;
import java.util.List;
import java.util.Optional;

/** Persistence adapter for agent clients. */
public class AgentRepositoryAdapter implements AgentRepository {

  private final AgentJpaRepository repository;
  private final AgentEntityMapper mapper;

  public AgentRepositoryAdapter(AgentJpaRepository repository, AgentEntityMapper mapper) {
    this.repository = repository;
    this.mapper = mapper;
  }

  @Override
  public Agent save(Agent agent) {
    return mapper.toDomain(repository.save(mapper.toEntity(agent)));
  }

  @Override
  public Optional<Agent> findById(AgentId id) {
    return repository.findById(id.value()).map(mapper::toDomain);
  }

  @Override
  public Optional<Agent> findByApiKeyHash(String apiKeyHash) {
    return repository.findByApiKeyHash(apiKeyHash).map(mapper::toDomain);
  }

  @Override
  public List<Agent> findByTenant(TenantId tenantId) {
    return repository.findByTenantId(tenantId.value()).stream().map(mapper::toDomain).toList();
  }
}
