package io.mcpgateway.adapter.out.persistence;

import io.mcpgateway.adapter.out.persistence.entity.OperationEntity;
import io.mcpgateway.adapter.out.persistence.mapper.OperationEntityMapper;
import io.mcpgateway.adapter.out.persistence.repository.OperationJpaRepository;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.operation.Operation;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

/** Replaces the derived surface atomically. */
public class OperationRepositoryAdapter implements OperationRepository {

  private final OperationJpaRepository repository;
  private final OperationEntityMapper mapper;

  public OperationRepositoryAdapter(
      OperationJpaRepository repository, OperationEntityMapper mapper) {
    this.repository = repository;
    this.mapper = mapper;
  }

  @Override
  @Transactional
  public void replace(GatewayId gatewayId, List<Operation> operations) {
    repository.deleteByGatewayId(gatewayId.value());
    repository.flush();
    List<OperationEntity> entities =
        operations.stream().map(operation -> mapper.toEntity(gatewayId, operation)).toList();
    repository.saveAll(entities);
  }

  @Override
  public List<Operation> findByGateway(GatewayId gatewayId) {
    return repository.findByGatewayIdOrderByIdAsc(gatewayId.value()).stream()
        .map(mapper::toDomain)
        .toList();
  }

  @Override
  @Transactional
  public void deleteByGateway(GatewayId gatewayId) {
    repository.deleteByGatewayId(gatewayId.value());
  }
}
