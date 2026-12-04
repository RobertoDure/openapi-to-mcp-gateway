package io.mcpgateway.domain.tool;

import io.mcpgateway.domain.exception.DomainValidationException;
import io.mcpgateway.domain.schema.SchemaNode;
import java.util.List;
import java.util.Set;

/** Everything the MCP surface and the executor need to know about one exposed tool. */
public record ToolDescriptor(
    ToolName name,
    String operationKey,
    String description,
    SchemaNode inputSchema,
    SchemaNode outputSchema,
    List<String> tags,
    boolean mutating,
    Set<String> requiredScopes,
    String group) {

  public ToolDescriptor {
    if (name == null || operationKey == null || operationKey.isBlank()) {
      throw new DomainValidationException("ToolDescriptor requires a name and operation key");
    }
    if (inputSchema == null) {
      throw new DomainValidationException("ToolDescriptor requires an input schema");
    }
    tags = tags == null ? List.of() : List.copyOf(tags);
    requiredScopes = requiredScopes == null ? Set.of() : Set.copyOf(requiredScopes);
  }
}
