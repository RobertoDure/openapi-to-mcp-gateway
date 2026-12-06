package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.audit.AuditEntry;

/** Append audit entries. The store is append-only by contract. */
public interface AuditWriter {

  void append(AuditEntry entry);
}
