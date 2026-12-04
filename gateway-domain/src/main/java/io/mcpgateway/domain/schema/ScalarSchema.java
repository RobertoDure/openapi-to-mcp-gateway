package io.mcpgateway.domain.schema;

import io.mcpgateway.domain.exception.DomainValidationException;

/** A primitive value. */
public record ScalarSchema(ScalarType type, SchemaMeta meta) implements SchemaNode {

  public ScalarSchema {
    if (type == null) {
      throw new DomainValidationException("ScalarSchema type is required");
    }
    if (meta == null) {
      throw new DomainValidationException("ScalarSchema meta is required");
    }
  }
}
