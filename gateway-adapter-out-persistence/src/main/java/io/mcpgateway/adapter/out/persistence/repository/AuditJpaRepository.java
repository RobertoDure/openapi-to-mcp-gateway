package io.mcpgateway.adapter.out.persistence.repository;

import io.mcpgateway.adapter.out.persistence.entity.AuditEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Append-only audit store with a filtered page query. */
public interface AuditJpaRepository extends JpaRepository<AuditEntity, UUID> {

  @Query(
      """
      select a from AuditEntity a
      where (:gatewayId is null or a.gatewayId = :gatewayId)
        and (:agentId is null or a.agentId = :agentId)
        and (:from is null or a.occurredAt >= :from)
        and (:to is null or a.occurredAt <= :to)
      order by a.occurredAt desc
      """)
  Page<AuditEntity> search(
      @Param("gatewayId") UUID gatewayId,
      @Param("agentId") UUID agentId,
      @Param("from") Instant from,
      @Param("to") Instant to,
      Pageable pageable);
}
