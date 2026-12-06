package io.mcpgateway.application.usecase;

import io.mcpgateway.application.exception.NotFound;
import io.mcpgateway.application.port.in.DeleteGateway;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.domain.gateway.GatewayId;

/** Deletes a gateway and every operation derived from it. */
public final class DeleteGatewayService implements DeleteGateway {

  private final GatewayRepository gateways;
  private final OperationRepository operations;

  public DeleteGatewayService(GatewayRepository gateways, OperationRepository operations) {
    this.gateways = gateways;
    this.operations = operations;
  }

  @Override
  public void handle(GatewayId input) {
    gateways.findById(input).orElseThrow(() -> new NotFound("gateway", input));
    operations.deleteByGateway(input);
    gateways.delete(input);
  }
}
