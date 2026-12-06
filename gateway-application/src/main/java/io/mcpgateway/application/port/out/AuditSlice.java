package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.audit.AuditEntry;
import java.util.List;

/** One page of audit entries and the total matching the filter. */
public record AuditSlice(List<AuditEntry> entries, long total) {

  public AuditSlice {
    entries = entries == null ? List.of() : List.copyOf(entries);
  }
}
