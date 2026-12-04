package io.mcpgateway.domain.schema;

import io.mcpgateway.domain.exception.DomainValidationException;

/**
 * A local JSON pointer. It is legal only in a freshly parsed document; normalisation resolves every
 * reference before a schema reaches a tool surface.
 */
public record SchemaRef(String pointer) implements SchemaNode {

  public SchemaRef {
    if (pointer == null || !pointer.startsWith("#/")) {
      throw new DomainValidationException("SchemaRef must be a local JSON pointer: " + pointer);
    }
  }

  @Override
  public SchemaMeta meta() {
    return SchemaMeta.empty();
  }
}
