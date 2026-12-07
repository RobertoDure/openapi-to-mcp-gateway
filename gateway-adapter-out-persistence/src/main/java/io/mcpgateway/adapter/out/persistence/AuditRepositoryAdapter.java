package io.mcpgateway.adapter.out.persistence;

import io.mcpgateway.adapter.out.persistence.entity.AuditEntity;
import io.mcpgateway.adapter.out.persistence.repository.AuditJpaRepository;
import io.mcpgateway.application.port.out.AuditQuery;
import io.mcpgateway.application.port.out.AuditReader;
import io.mcpgateway.application.port.out.AuditSlice;
import io.mcpgateway.application.port.out.AuditWriter;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.audit.AuditEntry;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.TenantId;
import io.mcpgateway.domain.invocation.InvocationOutcome;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

/** Append-only audit adapter; also answers pages. */
public class AuditRepositoryAdapter implements AuditWriter, AuditReader {

  private final AuditJpaRepository repository;

  public AuditRepositoryAdapter(AuditJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  public void append(AuditEntry entry) {
    repository.save(
        new AuditEntity(
            entry.id(),
            entry.tenantId().value(),
            entry.agentId() == null ? null : entry.agentId().value(),
            entry.gatewayId().value(),
            entry.toolName(),
            entry.occurredAt(),
            entry.latencyMillis(),
            entry.outcome().name(),
            entry.requestFingerprint()));
  }

  @Override
  public AuditSlice query(AuditQuery query) {
    Page<AuditEntity> page =
        repository.search(
            query.gatewayId() == null ? null : query.gatewayId().value(),
            query.agentId() == null ? null : query.agentId().value(),
            query.from(),
            query.to(),
            PageRequest.of(query.offset() / query.limit(), query.limit()));
    return new AuditSlice(
        page.getContent().stream().map(AuditRepositoryAdapter::toDomain).toList(),
        page.getTotalElements());
  }

  private static AuditEntry toDomain(AuditEntity entity) {
    return new AuditEntry(
        entity.getId(),
        new TenantId(entity.getTenantId()),
        entity.getAgentId() == null ? null : new AgentId(entity.getAgentId()),
        new GatewayId(entity.getGatewayId()),
        entity.getToolName(),
        entity.getOccurredAt(),
        entity.getLatencyMillis(),
        InvocationOutcome.valueOf(entity.getOutcome()),
        entity.getRequestFingerprint());
  }
}
