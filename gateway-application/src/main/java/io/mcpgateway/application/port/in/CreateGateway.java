package io.mcpgateway.application.port.in;

import io.mcpgateway.application.command.CreateGatewayCommand;
import io.mcpgateway.application.result.GatewayView;

/** Register a gateway from an OpenAPI document. */
public interface CreateGateway {

  GatewayView handle(CreateGatewayCommand input);
}
