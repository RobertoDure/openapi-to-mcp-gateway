package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.TenantId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Hand-written fake: records what it stores and returns it deterministically. */
public final class InMemoryGatewayRepository implements GatewayRepository {

  private final Map<GatewayId, Gateway> stored = new LinkedHashMap<>();

  @Override
  public Gateway save(Gateway gateway) {
    stored.put(gateway.id(), gateway);
    return gateway;
  }

  @Override
  public Optional<Gateway> findById(GatewayId id) {
    return Optional.ofNullable(stored.get(id));
  }

  @Override
  public List<Gateway> findByTenant(TenantId tenantId) {
    return stored.values().stream().filter(gateway -> gateway.tenantId().equals(tenantId)).toList();
  }

  @Override
  public void delete(GatewayId id) {
    stored.remove(id);
  }

  public int size() {
    return stored.size();
  }
}
