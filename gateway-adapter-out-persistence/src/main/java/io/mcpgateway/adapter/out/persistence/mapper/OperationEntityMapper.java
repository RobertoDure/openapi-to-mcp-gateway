package io.mcpgateway.adapter.out.persistence.mapper;

import io.mcpgateway.adapter.out.persistence.entity.OperationEntity;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.operation.HttpMethod;
import io.mcpgateway.domain.operation.Operation;

/** Operation entity mapping. */
public final class OperationEntityMapper {

  private final OperationJsonCodec codec;

  public OperationEntityMapper(OperationJsonCodec codec) {
    this.codec = codec;
  }

  public OperationEntity toEntity(GatewayId gatewayId, Operation operation) {
    return new OperationEntity(
        gatewayId.value(),
        operation.key(),
        operation.operationId(),
        operation.method().name(),
        operation.path().value(),
        operation.summary(),
        operation.description(),
        codec.tags(operation.tags()),
        codec.parameters(operation.parameters()),
        codec.requestBody(operation.requestBody()),
        codec.responses(operation.responses()),
        codec.scopes(operation.requiredScopes()),
        operation.deprecated());
  }

  public Operation toDomain(OperationEntity entity) {
    return codec.toDomain(
        entity.getOperationId(),
        HttpMethod.valueOf(entity.getMethod()),
        entity.getPath(),
        entity.getSummary(),
        entity.getDescription(),
        entity.getTagsJson(),
        entity.getParametersJson(),
        entity.getRequestBodyJson(),
        entity.getResponsesJson(),
        entity.getScopesJson(),
        entity.isDeprecated());
  }
}
