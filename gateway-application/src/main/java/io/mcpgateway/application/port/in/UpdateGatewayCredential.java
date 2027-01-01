package io.mcpgateway.application.port.in;

import io.mcpgateway.application.command.UpdateGatewayCredentialCommand;
import io.mcpgateway.application.result.GatewayCredentialView;

/** Set or replace the gateway-owned upstream credential. */
public interface UpdateGatewayCredential {

  GatewayCredentialView handle(UpdateGatewayCredentialCommand command);
}
