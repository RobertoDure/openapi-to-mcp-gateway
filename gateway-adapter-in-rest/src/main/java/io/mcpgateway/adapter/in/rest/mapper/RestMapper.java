package io.mcpgateway.adapter.in.rest.mapper;

import io.mcpgateway.adapter.in.rest.dto.AgentResponse;
import io.mcpgateway.adapter.in.rest.dto.AuditEntryResponse;
import io.mcpgateway.adapter.in.rest.dto.GatewayCredentialResponse;
import io.mcpgateway.adapter.in.rest.dto.GatewayResponse;
import io.mcpgateway.adapter.in.rest.dto.PageResponse;
import io.mcpgateway.adapter.in.rest.dto.RefreshResponse;
import io.mcpgateway.adapter.in.rest.dto.ToolGroupResponse;
import io.mcpgateway.adapter.in.rest.dto.ToolListResponse;
import io.mcpgateway.adapter.in.rest.dto.ToolResponse;
import io.mcpgateway.application.result.AgentCredentials;
import io.mcpgateway.application.result.AuditEntryView;
import io.mcpgateway.application.result.AuditPage;
import io.mcpgateway.application.result.GatewayCredentialView;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.application.result.PageResult;
import io.mcpgateway.application.result.RefreshReport;
import io.mcpgateway.application.result.ToolListView;
import io.mcpgateway.application.result.ToolView;

/** DTO mapping only. Controllers map, call, map, and contain no business logic. */
public final class RestMapper {

  private RestMapper() {}

  public static GatewayResponse toDto(GatewayView view) {
    return new GatewayResponse(
        view.gatewayId(),
        view.tenantId(),
        view.name(),
        view.specUrl(),
        view.baseUrl(),
        view.status(),
        view.specHash(),
        view.toolCount(),
        view.createdAt(),
        view.updatedAt());
  }

  public static PageResponse<GatewayResponse> toDto(PageResult<GatewayView> page) {
    return new PageResponse<>(
        page.items().stream().map(RestMapper::toDto).toList(),
        page.page(),
        page.size(),
        page.total());
  }

  public static GatewayCredentialResponse toDto(GatewayCredentialView view) {
    return new GatewayCredentialResponse(
        view.configured(), view.kind(), view.parameterName(), view.source(), view.storedAt());
  }

  public static RefreshResponse toDto(RefreshReport report) {
    return new RefreshResponse(
        report.gatewayId(),
        report.specHash(),
        report.added(),
        report.removed(),
        report.unchanged());
  }

  public static ToolListResponse toDto(ToolListView view) {
    return new ToolListResponse(
        view.mode(),
        view.tools().stream().map(RestMapper::toDto).toList(),
        view.groups().stream()
            .map(group -> new ToolGroupResponse(group.name(), group.description(), group.tools()))
            .toList(),
        view.searchEnabled(),
        view.estimatedTokens());
  }

  public static ToolResponse toDto(ToolView view) {
    return new ToolResponse(
        view.name(),
        view.description(),
        view.inputSchema(),
        view.mutating(),
        view.tags(),
        view.group(),
        view.requiredScopes());
  }

  public static AgentResponse toDto(AgentCredentials credentials) {
    return new AgentResponse(
        credentials.agentId(), credentials.name(), credentials.apiKey(), credentials.scopes());
  }

  public static PageResponse<AuditEntryResponse> toDto(AuditPage page) {
    return new PageResponse<>(
        page.entries().stream().map(RestMapper::toDto).toList(),
        page.page(),
        page.size(),
        page.total());
  }

  public static AuditEntryResponse toDto(AuditEntryView view) {
    return new AuditEntryResponse(
        view.id(),
        view.tenantId(),
        view.agentId(),
        view.gatewayId(),
        view.toolName(),
        view.occurredAt(),
        view.latencyMillis(),
        view.outcome(),
        view.requestFingerprint());
  }
}
