package io.mcpgateway.application.port.in;

import io.mcpgateway.application.command.UpdateGatewayCommand;
import io.mcpgateway.application.result.GatewayView;

/** Edit an existing gateway's name, base URL, or specification source. */
public interface UpdateGateway {

  GatewayView handle(UpdateGatewayCommand command);
}
