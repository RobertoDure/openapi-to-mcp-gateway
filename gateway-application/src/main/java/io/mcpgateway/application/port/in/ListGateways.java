package io.mcpgateway.application.port.in;

import io.mcpgateway.application.command.ListGatewaysQuery;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.application.result.PageResult;

/** Page over a tenant's gateways. */
public interface ListGateways {

  PageResult<GatewayView> handle(ListGatewaysQuery input);
}
