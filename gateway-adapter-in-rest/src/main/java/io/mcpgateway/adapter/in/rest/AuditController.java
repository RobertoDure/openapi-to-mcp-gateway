package io.mcpgateway.adapter.in.rest;

import io.mcpgateway.adapter.in.rest.dto.AuditEntryResponse;
import io.mcpgateway.adapter.in.rest.dto.PageResponse;
import io.mcpgateway.adapter.in.rest.mapper.RestMapper;
import io.mcpgateway.application.command.QueryAuditQuery;
import io.mcpgateway.application.port.in.QueryAudit;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.gateway.GatewayId;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only audit surface. Arguments are represented by a fingerprint. */
@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {

  private final QueryAudit queryAudit;

  public AuditController(QueryAudit queryAudit) {
    this.queryAudit = queryAudit;
  }

  @GetMapping
  PageResponse<AuditEntryResponse> list(
      @RequestHeader("X-Tenant-Id") String tenantHeader,
      @RequestParam(required = false) String gatewayId,
      @RequestParam(required = false) String agentId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant to,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    QueryAuditQuery query =
        new QueryAuditQuery(
            Tenants.resolve(tenantHeader),
            gatewayId == null ? null : GatewayId.of(gatewayId),
            agentId == null ? null : AgentId.of(agentId),
            from,
            to,
            page,
            size);
    return RestMapper.toDto(queryAudit.handle(query));
  }
}
