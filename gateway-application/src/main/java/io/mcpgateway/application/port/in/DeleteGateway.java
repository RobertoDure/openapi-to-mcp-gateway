package io.mcpgateway.application.port.in;

import io.mcpgateway.domain.gateway.GatewayId;

/** Delete a gateway and its derived operations. */
public interface DeleteGateway {

  void handle(GatewayId input);
}
