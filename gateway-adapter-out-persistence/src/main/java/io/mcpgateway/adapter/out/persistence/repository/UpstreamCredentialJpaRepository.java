package io.mcpgateway.adapter.out.persistence.repository;

import io.mcpgateway.adapter.out.persistence.entity.UpstreamCredentialEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for downstream credentials. */
public interface UpstreamCredentialJpaRepository
    extends JpaRepository<UpstreamCredentialEntity, UUID> {

  Optional<UpstreamCredentialEntity> findByGatewayId(UUID gatewayId);
}
