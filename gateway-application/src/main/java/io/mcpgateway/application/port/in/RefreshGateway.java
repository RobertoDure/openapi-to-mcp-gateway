package io.mcpgateway.application.port.in;

import io.mcpgateway.application.command.RefreshGatewayCommand;
import io.mcpgateway.application.result.RefreshReport;

/** Re-import the specification behind a gateway. */
public interface RefreshGateway {

  RefreshReport handle(RefreshGatewayCommand input);
}
