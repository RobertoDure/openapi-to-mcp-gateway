package io.mcpgateway.adapter.out.spec.mapper;

import io.mcpgateway.domain.exception.UnsupportedSpecificationException;
import io.mcpgateway.domain.schema.ArraySchema;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.schema.SchemaRef;
import io.mcpgateway.domain.schema.UnionSchema;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Schema;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Maps swagger-parser's OpenAPI objects onto the neutral schema model. */
public final class SchemaNodeMapper {

  public SchemaNode map(Schema<?> schema) {
    if (schema == null) {
      return new ScalarSchema(ScalarType.ANY, SchemaMeta.empty());
    }
    if (schema.get$ref() != null && !schema.get$ref().isBlank()) {
      String pointer = schema.get$ref();
      if (!pointer.startsWith("#/")) {
        throw new UnsupportedSpecificationException(
            "External references are not supported: " + pointer);
      }
      return new SchemaRef(pointer);
    }
    SchemaMeta meta = meta(schema);
    if (schema instanceof ComposedSchema composed) {
      if (composed.getAllOf() != null && !composed.getAllOf().isEmpty()) {
        return mergeAllOf(composed, meta);
      }
      List<SchemaNode> alternatives = new ArrayList<>();
      if (composed.getOneOf() != null) {
        composed.getOneOf().forEach(alternative -> alternatives.add(map(alternative)));
      }
      if (composed.getAnyOf() != null) {
        composed.getAnyOf().forEach(alternative -> alternatives.add(map(alternative)));
      }
      if (!alternatives.isEmpty()) {
        String discriminator =
            composed.getDiscriminator() == null
                ? null
                : composed.getDiscriminator().getPropertyName();
        return new UnionSchema(alternatives, discriminator, meta);
      }
    }
    if (schema instanceof io.swagger.v3.oas.models.media.ArraySchema array) {
      return new ArraySchema(map(array.getItems()), meta);
    }
    if (schema instanceof io.swagger.v3.oas.models.media.ObjectSchema
        || (schema.getProperties() != null && !schema.getProperties().isEmpty())
        || "object".equals(schema.getType())) {
      Map<String, SchemaNode> properties = new LinkedHashMap<>();
      if (schema.getProperties() != null) {
        schema.getProperties().forEach((name, child) -> properties.put(name, map((Schema) child)));
      }
      Set<String> required =
          schema.getRequired() == null ? Set.of() : new LinkedHashSet<>(schema.getRequired());
      boolean additional = !Boolean.FALSE.equals(schema.getAdditionalProperties());
      return new ObjectSchema(properties, required, additional, meta);
    }
    return new ScalarSchema(type(schema), meta);
  }

  private SchemaNode mergeAllOf(ComposedSchema composed, SchemaMeta meta) {
    Map<String, SchemaNode> properties = new LinkedHashMap<>();
    Set<String> required = new LinkedHashSet<>();
    boolean additional = true;
    for (Schema<?> member : composed.getAllOf()) {
      SchemaNode mapped = map(member);
      if (mapped instanceof ObjectSchema object) {
        object.properties().forEach(properties::putIfAbsent);
        required.addAll(object.required());
        additional &= object.additionalProperties();
      } else {
        throw new UnsupportedSpecificationException(
            "allOf member is not an object; cannot merge deterministically");
      }
    }
    return new ObjectSchema(properties, required, additional, meta);
  }

  private SchemaMeta meta(Schema<?> schema) {
    List<String> enumValues = new ArrayList<>();
    if (schema.getEnum() != null) {
      schema.getEnum().forEach(value -> enumValues.add(String.valueOf(value)));
    }
    return new SchemaMeta(
        schema.getTitle(),
        schema.getDescription(),
        schema.getFormat(),
        schema.getDefault(),
        schema.getExample(),
        enumValues,
        Boolean.TRUE.equals(schema.getNullable()),
        Boolean.TRUE.equals(schema.getDeprecated()));
  }

  private ScalarType type(Schema<?> schema) {
    String type = schema.getType();
    if (type == null) {
      return ScalarType.ANY;
    }
    return switch (type) {
      case "string" -> ScalarType.STRING;
      case "integer" -> ScalarType.INTEGER;
      case "number" -> ScalarType.NUMBER;
      case "boolean" -> ScalarType.BOOLEAN;
      case "null" -> ScalarType.NULL;
      default -> ScalarType.ANY;
    };
  }
}
