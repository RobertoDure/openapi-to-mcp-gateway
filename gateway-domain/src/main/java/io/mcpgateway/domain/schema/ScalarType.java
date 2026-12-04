package io.mcpgateway.domain.schema;

/** Primitive JSON types, plus ANY for an unconstrained schema. */
public enum ScalarType {
  STRING,
  INTEGER,
  NUMBER,
  BOOLEAN,
  NULL,
  ANY
}
