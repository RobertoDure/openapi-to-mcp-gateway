package io.mcpgateway.domain.schema;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** An object with named properties. */
public record ObjectSchema(
    Map<String, SchemaNode> properties,
    Set<String> required,
    boolean additionalProperties,
    SchemaMeta meta)
    implements SchemaNode {

  public ObjectSchema {
    if (meta == null) {
      throw new DomainValidationException("ObjectSchema meta is required");
    }
    properties = properties == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(properties));
    required = required == null ? Set.of() : Set.copyOf(required);
  }
}
