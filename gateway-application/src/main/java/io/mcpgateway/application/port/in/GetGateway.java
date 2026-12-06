package io.mcpgateway.application.port.in;

import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.domain.gateway.GatewayId;

/** Read one gateway. */
public interface GetGateway {

  GatewayView handle(GatewayId input);
}
