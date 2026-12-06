package io.mcpgateway.application.translation;

import io.mcpgateway.application.result.AuditEntryView;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.domain.audit.AuditEntry;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.operation.Operation;
import java.util.List;

/** Maps domain state to the plain result types the adapters consume. */
public final class ViewMapper {

  private ViewMapper() {}

  public static GatewayView toView(Gateway gateway, List<Operation> operations) {
    return new GatewayView(
        gateway.id().value(),
        gateway.tenantId().value(),
        gateway.name(),
        gateway.specUrl(),
        gateway.baseUrl(),
        gateway.status().name(),
        gateway.specHash().value(),
        operations == null ? 0 : operations.size(),
        gateway.createdAt(),
        gateway.updatedAt());
  }

  public static AuditEntryView toView(AuditEntry entry) {
    return new AuditEntryView(
        entry.id(),
        entry.tenantId().value(),
        entry.agentId() == null ? null : entry.agentId().value(),
        entry.gatewayId().value(),
        entry.toolName(),
        entry.occurredAt(),
        entry.latencyMillis(),
        entry.outcome().name(),
        entry.requestFingerprint());
  }
}
