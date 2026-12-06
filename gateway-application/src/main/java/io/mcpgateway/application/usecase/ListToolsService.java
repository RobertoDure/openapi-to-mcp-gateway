package io.mcpgateway.application.usecase;

import io.mcpgateway.application.exception.NotFound;
import io.mcpgateway.application.port.in.ListTools;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.application.result.ToolListView;
import io.mcpgateway.application.translation.SurfacePlan;
import io.mcpgateway.application.translation.ToolSurfaceBuilder;
import io.mcpgateway.domain.gateway.GatewayId;

/** Builds the exposed tool surface (flat, or grouped under budget). */
public final class ListToolsService implements ListTools {

  private final GatewayRepository gateways;
  private final OperationRepository operations;
  private final ToolSurfaceBuilder surfaceBuilder;
  private final int tokenThreshold;

  public ListToolsService(
      GatewayRepository gateways,
      OperationRepository operations,
      ToolSurfaceBuilder surfaceBuilder,
      int tokenThreshold) {
    this.gateways = gateways;
    this.operations = operations;
    this.surfaceBuilder = surfaceBuilder;
    this.tokenThreshold = tokenThreshold;
  }

  @Override
  public ToolListView handle(GatewayId input) {
    gateways.findById(input).orElseThrow(() -> new NotFound("gateway", input));
    SurfacePlan plan = surfaceBuilder.build(operations.findByGateway(input), tokenThreshold);
    return plan.view();
  }
}
