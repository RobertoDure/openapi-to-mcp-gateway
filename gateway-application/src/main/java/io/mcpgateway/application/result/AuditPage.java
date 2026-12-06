package io.mcpgateway.application.result;

import java.util.List;

/** A page of audit entries. */
public record AuditPage(List<AuditEntryView> entries, int page, int size, long total) {

  public AuditPage {
    entries = entries == null ? List.of() : List.copyOf(entries);
  }
}
