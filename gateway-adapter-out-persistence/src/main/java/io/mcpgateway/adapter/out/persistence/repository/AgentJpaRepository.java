package io.mcpgateway.adapter.out.persistence.repository;

import io.mcpgateway.adapter.out.persistence.entity.AgentEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data interface for agent clients. */
public interface AgentJpaRepository extends JpaRepository<AgentEntity, UUID> {

  Optional<AgentEntity> findByApiKeyHash(String apiKeyHash);

  List<AgentEntity> findByTenantId(UUID tenantId);
}
