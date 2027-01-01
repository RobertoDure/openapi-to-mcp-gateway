package io.mcpgateway.application.port.in;

import io.mcpgateway.application.result.GatewayCredentialView;
import io.mcpgateway.domain.gateway.GatewayId;

/** Read redacted upstream authentication metadata for one gateway. */
public interface GetGatewayCredential {

  GatewayCredentialView handle(GatewayId gatewayId);
}
