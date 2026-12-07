package io.mcpgateway.adapter.out.persistence.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.mcpgateway.adapter.out.persistence.entity.AgentEntity;
import io.mcpgateway.domain.agent.Agent;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.agent.Scopes;
import io.mcpgateway.domain.gateway.TenantId;
import java.util.ArrayList;
import java.util.List;

/** Agent entity mapping; scopes are a small JSON array. */
public final class AgentEntityMapper {

  private final ObjectMapper mapper;

  public AgentEntityMapper(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  public Agent toDomain(AgentEntity entity) {
    List<String> scopes = new ArrayList<>();
    try {
      var node = mapper.readTree(entity.getScopesJson());
      if (node != null && node.isArray()) {
        node.forEach(value -> scopes.add(value.asText()));
      }
    } catch (Exception e) {
      throw new IllegalStateException("Cannot decode scopes", e);
    }
    return new Agent(
        new AgentId(entity.getId()),
        new TenantId(entity.getTenantId()),
        entity.getName(),
        Scopes.of(scopes),
        entity.getApiKeyHash(),
        entity.getCreatedAt());
  }

  public AgentEntity toEntity(Agent agent) {
    try {
      return new AgentEntity(
          agent.id().value(),
          agent.tenantId().value(),
          agent.name(),
          mapper.writeValueAsString(agent.scopes().asSet()),
          agent.apiKeyHash(),
          agent.createdAt());
    } catch (Exception e) {
      throw new IllegalStateException("Cannot encode scopes", e);
    }
  }
}
