package io.mcpgateway.application.usecase;

import io.mcpgateway.application.command.QueryAuditQuery;
import io.mcpgateway.application.port.in.QueryAudit;
import io.mcpgateway.application.port.out.AuditQuery;
import io.mcpgateway.application.port.out.AuditReader;
import io.mcpgateway.application.port.out.AuditSlice;
import io.mcpgateway.application.result.AuditPage;
import io.mcpgateway.application.translation.ViewMapper;

/** Pages through audit events for a tenant. */
public final class QueryAuditService implements QueryAudit {

  private final AuditReader audit;

  public QueryAuditService(AuditReader audit) {
    this.audit = audit;
  }

  @Override
  public AuditPage handle(QueryAuditQuery query) {
    AuditSlice slice =
        audit.query(
            new AuditQuery(
                query.gatewayId(),
                query.agentId(),
                query.from(),
                query.to(),
                query.page() * query.size(),
                query.size()));
    return new AuditPage(
        slice.entries().stream().map(ViewMapper::toView).toList(),
        query.page(),
        query.size(),
        slice.total());
  }
}
