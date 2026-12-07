package io.mcpgateway.adapter.out.persistence;

import io.mcpgateway.adapter.out.persistence.entity.GatewayEntity;
import io.mcpgateway.adapter.out.persistence.mapper.GatewayEntityMapper;
import io.mcpgateway.adapter.out.persistence.repository.GatewayJpaRepository;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.TenantId;
import java.util.List;
import java.util.Optional;

/** Persistence adapter for gateways. */
public class GatewayRepositoryAdapter implements GatewayRepository {

  private final GatewayJpaRepository repository;

  public GatewayRepositoryAdapter(GatewayJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  public Gateway save(Gateway gateway) {
    Optional<GatewayEntity> existing = repository.findById(gateway.id().value());
    GatewayEntity entity;
    if (existing.isPresent()) {
      entity = existing.get();
      GatewayEntityMapper.update(entity, gateway);
    } else {
      entity = GatewayEntityMapper.toEntity(gateway);
    }
    return GatewayEntityMapper.toDomain(repository.save(entity));
  }

  @Override
  public Optional<Gateway> findById(GatewayId id) {
    return repository.findById(id.value()).map(GatewayEntityMapper::toDomain);
  }

  @Override
  public List<Gateway> findByTenant(TenantId tenantId) {
    return repository.findByTenantIdOrderByCreatedAtAsc(tenantId.value()).stream()
        .map(GatewayEntityMapper::toDomain)
        .toList();
  }

  @Override
  public void delete(GatewayId id) {
    repository.deleteById(id.value());
  }
}
