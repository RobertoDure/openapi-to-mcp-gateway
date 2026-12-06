package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.AuditQuery;
import io.mcpgateway.application.port.out.AuditReader;
import io.mcpgateway.application.port.out.AuditSlice;
import io.mcpgateway.application.port.out.AuditWriter;
import io.mcpgateway.domain.audit.AuditEntry;
import java.util.ArrayList;
import java.util.List;

/** Hand-written fake that both appends and pages audit entries. */
public final class InMemoryAuditRepository implements AuditWriter, AuditReader {

  private final List<AuditEntry> entries = new ArrayList<>();

  @Override
  public void append(AuditEntry entry) {
    entries.add(entry);
  }

  @Override
  public AuditSlice query(AuditQuery query) {
    List<AuditEntry> filtered =
        entries.stream()
            .filter(
                entry -> query.gatewayId() == null || entry.gatewayId().equals(query.gatewayId()))
            .filter(entry -> query.agentId() == null || entry.agentId().equals(query.agentId()))
            .filter(entry -> query.from() == null || !entry.occurredAt().isBefore(query.from()))
            .filter(entry -> query.to() == null || !entry.occurredAt().isAfter(query.to()))
            .toList();
    int from = Math.min(query.offset(), filtered.size());
    int to = Math.min(from + query.limit(), filtered.size());
    return new AuditSlice(filtered.subList(from, to), filtered.size());
  }

  public List<AuditEntry> entries() {
    return List.copyOf(entries);
  }
}
