package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.TenantId;
import java.util.List;
import java.util.Optional;

/** Persist and load gateways. */
public interface GatewayRepository {

  Gateway save(Gateway gateway);

  Optional<Gateway> findById(GatewayId id);

  List<Gateway> findByTenant(TenantId tenantId);

  void delete(GatewayId id);
}
