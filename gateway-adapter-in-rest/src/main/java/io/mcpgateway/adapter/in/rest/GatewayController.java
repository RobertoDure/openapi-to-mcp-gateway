package io.mcpgateway.adapter.in.rest;

import io.mcpgateway.adapter.in.rest.dto.CreateGatewayRequest;
import io.mcpgateway.adapter.in.rest.dto.GatewayCredentialResponse;
import io.mcpgateway.adapter.in.rest.dto.GatewayResponse;
import io.mcpgateway.adapter.in.rest.dto.PageResponse;
import io.mcpgateway.adapter.in.rest.dto.RefreshResponse;
import io.mcpgateway.adapter.in.rest.dto.ToolListResponse;
import io.mcpgateway.adapter.in.rest.dto.UpdateGatewayCredentialRequest;
import io.mcpgateway.adapter.in.rest.dto.UpdateGatewayRequest;
import io.mcpgateway.adapter.in.rest.mapper.RestMapper;
import io.mcpgateway.application.command.CreateGatewayCommand;
import io.mcpgateway.application.command.ListGatewaysQuery;
import io.mcpgateway.application.command.RefreshGatewayCommand;
import io.mcpgateway.application.command.UpdateGatewayCommand;
import io.mcpgateway.application.command.UpdateGatewayCredentialCommand;
import io.mcpgateway.application.exception.NotFound;
import io.mcpgateway.application.port.in.CreateGateway;
import io.mcpgateway.application.port.in.DeleteGateway;
import io.mcpgateway.application.port.in.DeleteGatewayCredential;
import io.mcpgateway.application.port.in.GetGateway;
import io.mcpgateway.application.port.in.GetGatewayCredential;
import io.mcpgateway.application.port.in.ListGateways;
import io.mcpgateway.application.port.in.ListTools;
import io.mcpgateway.application.port.in.RefreshGateway;
import io.mcpgateway.application.port.in.UpdateGateway;
import io.mcpgateway.application.port.in.UpdateGatewayCredential;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.TenantId;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Admin surface for gateways. Mapping only; the use cases own the behaviour. */
@RestController
@RequestMapping("/api/v1/gateways")
public class GatewayController {

  private final CreateGateway createGateway;
  private final RefreshGateway refreshGateway;
  private final GetGateway getGateway;
  private final ListGateways listGateways;
  private final DeleteGateway deleteGateway;
  private final ListTools listTools;
  private final UpdateGateway updateGateway;
  private final GetGatewayCredential getGatewayCredential;
  private final UpdateGatewayCredential updateGatewayCredential;
  private final DeleteGatewayCredential deleteGatewayCredential;

  public GatewayController(
      CreateGateway createGateway,
      RefreshGateway refreshGateway,
      GetGateway getGateway,
      ListGateways listGateways,
      DeleteGateway deleteGateway,
      ListTools listTools,
      UpdateGateway updateGateway,
      GetGatewayCredential getGatewayCredential,
      UpdateGatewayCredential updateGatewayCredential,
      DeleteGatewayCredential deleteGatewayCredential) {
    this.createGateway = createGateway;
    this.refreshGateway = refreshGateway;
    this.getGateway = getGateway;
    this.listGateways = listGateways;
    this.deleteGateway = deleteGateway;
    this.listTools = listTools;
    this.updateGateway = updateGateway;
    this.getGatewayCredential = getGatewayCredential;
    this.updateGatewayCredential = updateGatewayCredential;
    this.deleteGatewayCredential = deleteGatewayCredential;
  }

  @PostMapping
  ResponseEntity<GatewayResponse> create(
      @RequestHeader("X-Tenant-Id") String tenantHeader,
      @RequestBody CreateGatewayRequest request) {
    TenantId tenant = Tenants.resolve(tenantHeader);
    GatewayView view =
        createGateway.handle(
            new CreateGatewayCommand(
                request.name(), request.specUrl(), request.specDocument(), tenant));
    return ResponseEntity.created(URI.create("/api/v1/gateways/" + view.gatewayId()))
        .body(RestMapper.toDto(view));
  }

  @GetMapping
  PageResponse<GatewayResponse> list(
      @RequestHeader("X-Tenant-Id") String tenantHeader,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return RestMapper.toDto(
        listGateways.handle(new ListGatewaysQuery(Tenants.resolve(tenantHeader), page, size)));
  }

  @GetMapping("/{gatewayId}")
  GatewayResponse get(
      @RequestHeader("X-Tenant-Id") String tenantHeader, @PathVariable String gatewayId) {
    TenantId tenant = Tenants.resolve(tenantHeader);
    GatewayView view = getGateway.handle(GatewayId.of(gatewayId));
    requireTenant(view, tenant);
    return RestMapper.toDto(view);
  }

  @PutMapping("/{gatewayId}")
  GatewayResponse update(
      @RequestHeader("X-Tenant-Id") String tenantHeader,
      @PathVariable String gatewayId,
      @RequestBody UpdateGatewayRequest request) {
    TenantId tenant = Tenants.resolve(tenantHeader);
    GatewayView view =
        updateGateway.handle(
            new UpdateGatewayCommand(
                GatewayId.of(gatewayId),
                tenant,
                request.name(),
                request.baseUrl(),
                request.specUrl()));
    return RestMapper.toDto(view);
  }

  @GetMapping("/{gatewayId}/credential")
  GatewayCredentialResponse credential(
      @RequestHeader("X-Tenant-Id") String tenantHeader, @PathVariable String gatewayId) {
    TenantId tenant = Tenants.resolve(tenantHeader);
    requireTenant(getGateway.handle(GatewayId.of(gatewayId)), tenant);
    return RestMapper.toDto(getGatewayCredential.handle(GatewayId.of(gatewayId)));
  }

  @PutMapping("/{gatewayId}/credential")
  GatewayCredentialResponse updateCredential(
      @RequestHeader("X-Tenant-Id") String tenantHeader,
      @PathVariable String gatewayId,
      @RequestBody UpdateGatewayCredentialRequest request) {
    TenantId tenant = Tenants.resolve(tenantHeader);
    requireTenant(getGateway.handle(GatewayId.of(gatewayId)), tenant);
    return RestMapper.toDto(
        updateGatewayCredential.handle(
            new UpdateGatewayCredentialCommand(
                GatewayId.of(gatewayId),
                request.kind(),
                request.parameterName(),
                request.secret())));
  }

  @DeleteMapping("/{gatewayId}/credential")
  ResponseEntity<Void> deleteCredential(
      @RequestHeader("X-Tenant-Id") String tenantHeader, @PathVariable String gatewayId) {
    TenantId tenant = Tenants.resolve(tenantHeader);
    requireTenant(getGateway.handle(GatewayId.of(gatewayId)), tenant);
    deleteGatewayCredential.handle(GatewayId.of(gatewayId));
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{gatewayId}/refresh")
  RefreshResponse refresh(
      @RequestHeader("X-Tenant-Id") String tenantHeader, @PathVariable String gatewayId) {
    TenantId tenant = Tenants.resolve(tenantHeader);
    GatewayView view = getGateway.handle(GatewayId.of(gatewayId));
    requireTenant(view, tenant);
    return RestMapper.toDto(
        refreshGateway.handle(new RefreshGatewayCommand(GatewayId.of(gatewayId))));
  }

  @GetMapping("/{gatewayId}/tools")
  ToolListResponse tools(
      @RequestHeader("X-Tenant-Id") String tenantHeader, @PathVariable String gatewayId) {
    TenantId tenant = Tenants.resolve(tenantHeader);
    GatewayView view = getGateway.handle(GatewayId.of(gatewayId));
    requireTenant(view, tenant);
    return RestMapper.toDto(listTools.handle(GatewayId.of(gatewayId)));
  }

  @DeleteMapping("/{gatewayId}")
  ResponseEntity<Void> delete(
      @RequestHeader("X-Tenant-Id") String tenantHeader, @PathVariable String gatewayId) {
    TenantId tenant = Tenants.resolve(tenantHeader);
    GatewayView view = getGateway.handle(GatewayId.of(gatewayId));
    requireTenant(view, tenant);
    deleteGateway.handle(GatewayId.of(gatewayId));
    return ResponseEntity.noContent().build();
  }

  private static void requireTenant(GatewayView view, TenantId tenant) {
    if (!view.tenantId().equals(tenant.value())) {
      throw new NotFound("gateway", view.gatewayId());
    }
  }
}
