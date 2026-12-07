package io.mcpgateway.adapter.out.persistence.repository;

import io.mcpgateway.adapter.out.persistence.entity.GatewayEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data interface; no business logic. */
public interface GatewayJpaRepository extends JpaRepository<GatewayEntity, UUID> {

  List<GatewayEntity> findByTenantIdOrderByCreatedAtAsc(UUID tenantId);
}
