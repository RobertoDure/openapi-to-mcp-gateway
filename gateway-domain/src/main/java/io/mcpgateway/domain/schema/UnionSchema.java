package io.mcpgateway.domain.schema;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.List;

/** oneOf / anyOf / nullable, flattened. */
public record UnionSchema(List<SchemaNode> variants, String discriminator, SchemaMeta meta)
    implements SchemaNode {

  public UnionSchema {
    if (meta == null) {
      throw new DomainValidationException("UnionSchema meta is required");
    }
    if (variants == null || variants.isEmpty()) {
      throw new DomainValidationException("UnionSchema requires at least one variant");
    }
    variants = List.copyOf(variants);
  }
}
