package io.mcpgateway.adapter.out.persistence.mapper;

import io.mcpgateway.adapter.out.persistence.entity.GatewayEntity;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.GatewayStatus;
import io.mcpgateway.domain.gateway.SpecHash;
import io.mcpgateway.domain.gateway.TenantId;

/** Entity to domain and back. JPA annotations never reach the domain. */
public final class GatewayEntityMapper {

  private GatewayEntityMapper() {}

  public static Gateway toDomain(GatewayEntity entity) {
    return new Gateway(
        new GatewayId(entity.getId()),
        new TenantId(entity.getTenantId()),
        entity.getName(),
        entity.getSpecUrl(),
        entity.getSpecDocument(),
        SpecHash.of(entity.getSpecHash()),
        entity.getBaseUrl(),
        GatewayStatus.valueOf(entity.getStatus()),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  public static GatewayEntity toEntity(Gateway gateway) {
    return new GatewayEntity(
        gateway.id().value(),
        gateway.tenantId().value(),
        gateway.name(),
        gateway.specUrl(),
        gateway.specDocument(),
        gateway.specHash().value(),
        gateway.baseUrl(),
        gateway.status().name(),
        gateway.createdAt(),
        gateway.updatedAt());
  }

  public static void update(GatewayEntity entity, Gateway gateway) {
    entity.update(
        gateway.name(),
        gateway.specUrl(),
        gateway.specDocument(),
        gateway.specHash().value(),
        gateway.baseUrl(),
        gateway.status().name(),
        gateway.updatedAt());
  }
}
