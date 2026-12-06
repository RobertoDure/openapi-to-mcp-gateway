package io.mcpgateway.application.port.out;

/** Query audit entries. Separate from {@link AuditWriter}: readers never append. */
public interface AuditReader {

  AuditSlice query(AuditQuery query);
}
