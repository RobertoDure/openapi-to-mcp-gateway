package io.mcpgateway.domain.operation;

import io.mcpgateway.domain.exception.DomainValidationException;
import io.mcpgateway.domain.schema.SchemaNode;
import java.util.List;
import java.util.Map;

/** A specification translated into the neutral model, ready for naming and normalisation. */
public record ParsedApi(
    String title,
    String version,
    String baseUrl,
    List<Operation> operations,
    Map<String, SchemaNode> components) {

  public ParsedApi {
    if (baseUrl == null || baseUrl.isBlank()) {
      throw new DomainValidationException("Parsed API requires a base URL");
    }
    operations = operations == null ? List.of() : List.copyOf(operations);
    components = components == null ? Map.of() : Map.copyOf(components);
    if (operations.isEmpty()) {
      throw new DomainValidationException("Specification contains no operations");
    }
  }
}
