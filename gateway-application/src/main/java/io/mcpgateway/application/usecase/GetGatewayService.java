package io.mcpgateway.application.usecase;

import io.mcpgateway.application.exception.NotFound;
import io.mcpgateway.application.port.in.GetGateway;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.application.translation.ViewMapper;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.gateway.GatewayId;

/** Reads one gateway. */
public final class GetGatewayService implements GetGateway {

  private final GatewayRepository gateways;
  private final OperationRepository operations;

  public GetGatewayService(GatewayRepository gateways, OperationRepository operations) {
    this.gateways = gateways;
    this.operations = operations;
  }

  @Override
  public GatewayView handle(GatewayId input) {
    Gateway gateway = gateways.findById(input).orElseThrow(() -> new NotFound("gateway", input));
    return ViewMapper.toView(gateway, operations.findByGateway(input));
  }
}
