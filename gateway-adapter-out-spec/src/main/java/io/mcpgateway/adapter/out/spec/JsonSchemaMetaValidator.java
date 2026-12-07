package io.mcpgateway.adapter.out.spec;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.mcpgateway.application.port.out.SchemaValidator;
import io.mcpgateway.domain.exception.DomainException;

/**
 * Validates the structural invariants the gateway relies on: a JSON object with a type, or a
 * composition of them. A full JSON Schema 2020-12 meta-schema validator is a follow-up; see
 * ADR-0006.
 */
public final class JsonSchemaMetaValidator implements SchemaValidator {

  private final ObjectMapper mapper;

  public JsonSchemaMetaValidator() {
    this(new ObjectMapper());
  }

  public JsonSchemaMetaValidator(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  @Override
  public void validate(String jsonSchema) {
    JsonNode node;
    try {
      node = mapper.readTree(jsonSchema);
    } catch (Exception e) {
      throw new InvalidSchema("Schema is not valid JSON");
    }
    if (node == null || !node.isObject()) {
      throw new InvalidSchema("Schema must be a JSON object");
    }
    boolean typed = node.has("type") || node.has("properties") || node.has("oneOf");
    if (!typed) {
      throw new InvalidSchema("Schema must declare a type, properties, or oneOf");
    }
  }

  /** A schema the model could not use even if the JSON parsed. */
  public static final class InvalidSchema extends DomainException {

    public InvalidSchema(String message) {
      super("invalid_schema", message);
    }
  }
}
