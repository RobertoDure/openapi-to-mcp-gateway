package io.mcpgateway.domain.schema;

import io.mcpgateway.domain.exception.DomainValidationException;

/** A homogeneous array. */
public record ArraySchema(SchemaNode items, SchemaMeta meta) implements SchemaNode {

  public ArraySchema {
    if (meta == null) {
      throw new DomainValidationException("ArraySchema meta is required");
    }
    if (items == null) {
      throw new DomainValidationException("ArraySchema items are required");
    }
  }
}
