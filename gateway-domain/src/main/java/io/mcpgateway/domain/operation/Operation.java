package io.mcpgateway.domain.operation;

import io.mcpgateway.domain.exception.DomainValidationException;
import io.mcpgateway.domain.schema.SchemaNode;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One callable OpenAPI operation, in the neutral model. The {@link #key()} is stable across imports
 * and is what refresh diffs compare.
 */
public record Operation(
    String operationId,
    HttpMethod method,
    PathTemplate path,
    String summary,
    String description,
    List<String> tags,
    List<Parameter> parameters,
    SchemaNode requestBody,
    Map<String, SchemaNode> responses,
    Set<String> requiredScopes,
    boolean deprecated) {

  public Operation {
    if (method == null || path == null) {
      throw new DomainValidationException("Operation requires a method and path");
    }
    tags = tags == null ? List.of() : List.copyOf(tags);
    parameters = parameters == null ? List.of() : List.copyOf(parameters);
    responses = responses == null ? Map.of() : Map.copyOf(responses);
    requiredScopes = requiredScopes == null ? Set.of() : Set.copyOf(requiredScopes);
  }

  /** Stable identity of the operation within a specification. */
  public String key() {
    return method.name() + " " + path.value();
  }

  public List<Parameter> parametersIn(ParameterLocation location) {
    return parameters.stream().filter(p -> p.location() == location).toList();
  }
}
