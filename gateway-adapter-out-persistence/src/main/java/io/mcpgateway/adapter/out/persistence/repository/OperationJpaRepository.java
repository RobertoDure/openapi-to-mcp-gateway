package io.mcpgateway.adapter.out.persistence.repository;

import io.mcpgateway.adapter.out.persistence.entity.OperationEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data interface for derived operations. */
public interface OperationJpaRepository extends JpaRepository<OperationEntity, Long> {

  List<OperationEntity> findByGatewayIdOrderByIdAsc(UUID gatewayId);

  void deleteByGatewayId(UUID gatewayId);
}
