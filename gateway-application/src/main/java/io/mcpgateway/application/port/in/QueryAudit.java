package io.mcpgateway.application.port.in;

import io.mcpgateway.application.command.QueryAuditQuery;
import io.mcpgateway.application.result.AuditPage;

/** Page over audit events. */
public interface QueryAudit {

  AuditPage handle(QueryAuditQuery input);
}
