package io.mcpgateway.application.port.in;

import io.mcpgateway.domain.gateway.GatewayId;

/** Remove a stored gateway-owned upstream credential. */
public interface DeleteGatewayCredential {

  void handle(GatewayId gatewayId);
}
