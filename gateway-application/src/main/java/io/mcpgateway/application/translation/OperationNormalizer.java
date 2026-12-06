package io.mcpgateway.application.translation;

import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.Parameter;
import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.schema.SchemaNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Normalises an entire parsed API: every parameter, body, and response schema loses its references
 * before it is stored or exposed.
 */
public final class OperationNormalizer {

  private final SchemaNormalizer normalizer;

  public OperationNormalizer(SchemaNormalizer normalizer) {
    this.normalizer = normalizer;
  }

  public NormalizedOperations normalize(ParsedApi api) {
    List<String> warnings = new ArrayList<>();
    List<Operation> operations = new ArrayList<>();
    for (Operation operation : api.operations()) {
      List<Parameter> parameters = new ArrayList<>();
      for (Parameter parameter : operation.parameters()) {
        NormalizedSchema normalized = normalizer.normalize(parameter.schema(), api.components());
        warnings.addAll(normalized.warnings());
        parameters.add(
            new Parameter(
                parameter.name(), parameter.location(), parameter.required(), normalized.schema()));
      }
      SchemaNode body = null;
      if (operation.requestBody() != null) {
        NormalizedSchema normalized =
            normalizer.normalize(operation.requestBody(), api.components());
        warnings.addAll(normalized.warnings());
        body = normalized.schema();
      }
      Map<String, SchemaNode> responses = new LinkedHashMap<>();
      operation
          .responses()
          .forEach(
              (status, schema) -> {
                if (schema == null) {
                  return;
                }
                NormalizedSchema normalized = normalizer.normalize(schema, api.components());
                warnings.addAll(normalized.warnings());
                responses.put(status, normalized.schema());
              });
      operations.add(
          new Operation(
              operation.operationId(),
              operation.method(),
              operation.path(),
              operation.summary(),
              operation.description(),
              operation.tags(),
              parameters,
              body,
              responses,
              operation.requiredScopes(),
              operation.deprecated()));
    }
    return new NormalizedOperations(operations, warnings);
  }

  /** Normalised operations plus non-fatal import warnings. */
  public record NormalizedOperations(List<Operation> operations, List<String> warnings) {

    public NormalizedOperations {
      operations = operations == null ? List.of() : List.copyOf(operations);
      warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
  }
}
