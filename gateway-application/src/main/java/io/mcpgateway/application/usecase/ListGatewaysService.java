package io.mcpgateway.application.usecase;

import io.mcpgateway.application.command.ListGatewaysQuery;
import io.mcpgateway.application.port.in.ListGateways;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.application.result.PageResult;
import io.mcpgateway.application.translation.ViewMapper;
import io.mcpgateway.domain.gateway.Gateway;
import java.util.List;

/** Pages through a tenant's gateways. */
public final class ListGatewaysService implements ListGateways {

  private final GatewayRepository gateways;
  private final OperationRepository operations;

  public ListGatewaysService(GatewayRepository gateways, OperationRepository operations) {
    this.gateways = gateways;
    this.operations = operations;
  }

  @Override
  public PageResult<GatewayView> handle(ListGatewaysQuery query) {
    List<Gateway> all = gateways.findByTenant(query.tenantId());
    int from = Math.min(query.page() * query.size(), all.size());
    int to = Math.min(from + query.size(), all.size());
    List<GatewayView> page =
        all.subList(from, to).stream()
            .map(gateway -> ViewMapper.toView(gateway, operations.findByGateway(gateway.id())))
            .toList();
    return new PageResult<>(page, query.page(), query.size(), all.size());
  }
}
