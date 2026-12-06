package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.operation.Operation;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Hand-written fake for the operation store. */
public final class InMemoryOperationRepository implements OperationRepository {

  private final Map<GatewayId, List<Operation>> stored = new LinkedHashMap<>();

  @Override
  public void replace(GatewayId gatewayId, List<Operation> operations) {
    stored.put(gatewayId, List.copyOf(operations));
  }

  @Override
  public List<Operation> findByGateway(GatewayId gatewayId) {
    return stored.getOrDefault(gatewayId, List.of());
  }

  @Override
  public void deleteByGateway(GatewayId gatewayId) {
    stored.remove(gatewayId);
  }
}
