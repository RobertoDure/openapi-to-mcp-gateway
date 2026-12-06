package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.operation.Operation;
import java.util.List;

/** Replace and query the operations derived from a gateway's specification. */
public interface OperationRepository {

  void replace(GatewayId gatewayId, List<Operation> operations);

  List<Operation> findByGateway(GatewayId gatewayId);

  void deleteByGateway(GatewayId gatewayId);
}
