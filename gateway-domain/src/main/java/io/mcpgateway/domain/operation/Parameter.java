package io.mcpgateway.domain.operation;

import io.mcpgateway.domain.exception.DomainValidationException;
import io.mcpgateway.domain.schema.SchemaNode;
import java.util.Objects;

/** One OpenAPI parameter. */
public record Parameter(
    String name, ParameterLocation location, boolean required, SchemaNode schema) {

  public Parameter {
    if (name == null || name.isBlank()) {
      throw new DomainValidationException("Parameter name must not be blank");
    }
    if (location == null || schema == null) {
      throw new DomainValidationException("Parameter requires a location and schema");
    }
  }

  public boolean isPath() {
    return location == ParameterLocation.PATH;
  }

  public boolean isHeader() {
    return location == ParameterLocation.HEADER;
  }

  public boolean isQuery() {
    return location == ParameterLocation.QUERY;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof Parameter parameter)) {
      return false;
    }
    return required == parameter.required
        && Objects.equals(name, parameter.name)
        && location == parameter.location
        && Objects.equals(schema, parameter.schema);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, location, required, schema);
  }
}
