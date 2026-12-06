package io.mcpgateway.application.port.out;

/** Validate a serialised JSON Schema against the 2020-12 meta-schema. */
public interface SchemaValidator {

  void validate(String jsonSchema);
}
