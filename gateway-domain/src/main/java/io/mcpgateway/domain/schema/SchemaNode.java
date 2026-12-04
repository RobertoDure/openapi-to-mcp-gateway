package io.mcpgateway.domain.schema;

/**
 * The neutral schema model. It exists so the domain can reason about input schemas without Jackson
 * or swagger-parser: parsing happens in the spec adapter, serialising in the application.
 */
public sealed interface SchemaNode
    permits ObjectSchema, ArraySchema, ScalarSchema, SchemaRef, UnionSchema {

  SchemaMeta meta();

  static SchemaNode object(
      java.util.Map<String, SchemaNode> properties,
      java.util.Set<String> required,
      SchemaMeta meta) {
    return new ObjectSchema(properties, required, true, meta);
  }

  static SchemaNode array(SchemaNode items, SchemaMeta meta) {
    return new ArraySchema(items, meta);
  }

  static SchemaNode scalar(ScalarType type, SchemaMeta meta) {
    return new ScalarSchema(type, meta);
  }

  static SchemaNode ref(String pointer) {
    return new SchemaRef(pointer);
  }

  static SchemaNode union(
      java.util.List<SchemaNode> variants, String discriminator, SchemaMeta meta) {
    return new UnionSchema(variants, discriminator, meta);
  }
}
