package io.mcpgateway.application.port.in;

import io.mcpgateway.application.result.ToolListView;
import io.mcpgateway.domain.gateway.GatewayId;

/** Read the tool surface the gateway exposes. */
public interface ListTools {

  ToolListView handle(GatewayId input);
}
