package io.mcpgateway.adapter.out.persistence.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.mcpgateway.application.translation.JsonSchemaWriter;
import io.mcpgateway.domain.schema.ArraySchema;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.schema.SchemaRef;
import io.mcpgateway.domain.schema.UnionSchema;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Round-trips the neutral schema model through JSON for the jsonb columns. */
public final class SchemaJsonCodec {

  private final ObjectMapper mapper;
  private final JsonSchemaWriter writer = new JsonSchemaWriter();

  public SchemaJsonCodec(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  public JsonNode toJson(SchemaNode schema) {
    return mapper.valueToTree(writer.toMap(schema));
  }

  public String encode(SchemaNode schema) {
    try {
      return mapper.writeValueAsString(toJson(schema));
    } catch (Exception e) {
      throw new IllegalStateException("Cannot encode schema", e);
    }
  }

  public SchemaNode decode(String json) {
    if (json == null || json.isBlank()) {
      return new ScalarSchema(ScalarType.ANY, SchemaMeta.empty());
    }
    try {
      return fromJson(mapper.readTree(json));
    } catch (Exception e) {
      throw new IllegalStateException("Cannot decode schema", e);
    }
  }

  public SchemaNode fromJson(JsonNode node) {
    if (node == null || node.isNull() || !node.isObject()) {
      return new ScalarSchema(ScalarType.ANY, SchemaMeta.empty());
    }
    if (node.hasNonNull("$ref")) {
      return new SchemaRef(node.get("$ref").asText());
    }
    SchemaMeta meta = meta(node);
    if (node.has("oneOf")) {
      List<SchemaNode> variants = new ArrayList<>();
      node.get("oneOf").forEach(variant -> variants.add(fromJson(variant)));
      if (variants.isEmpty()) {
        variants.add(new ScalarSchema(ScalarType.ANY, SchemaMeta.empty()));
      }
      String discriminator =
          node.hasNonNull("x-discriminator") ? node.get("x-discriminator").asText() : null;
      return new UnionSchema(variants, discriminator, meta);
    }
    if (node.has("properties") || "object".equals(typeName(node))) {
      Map<String, SchemaNode> properties = new LinkedHashMap<>();
      JsonNode propertiesNode = node.get("properties");
      if (propertiesNode != null && propertiesNode.isObject()) {
        Iterator<Map.Entry<String, JsonNode>> fields = propertiesNode.fields();
        while (fields.hasNext()) {
          Map.Entry<String, JsonNode> entry = fields.next();
          properties.put(entry.getKey(), fromJson(entry.getValue()));
        }
      }
      Set<String> required = new LinkedHashSet<>();
      JsonNode requiredNode = node.get("required");
      if (requiredNode != null && requiredNode.isArray()) {
        requiredNode.forEach(value -> required.add(value.asText()));
      }
      boolean additional =
          !(node.has("additionalProperties") && !node.get("additionalProperties").asBoolean(true));
      return new ObjectSchema(properties, required, additional, meta);
    }
    if ("array".equals(typeName(node))) {
      SchemaNode items =
          node.has("items")
              ? fromJson(node.get("items"))
              : new ScalarSchema(ScalarType.ANY, SchemaMeta.empty());
      return new ArraySchema(items, meta);
    }
    JsonNode type = node.get("type");
    if (type != null && type.isArray()) {
      List<SchemaNode> variants = new ArrayList<>();
      List<String> nonNull = new ArrayList<>();
      boolean nullable = false;
      for (JsonNode item : type) {
        if ("null".equals(item.asText())) {
          nullable = true;
        } else {
          nonNull.add(item.asText());
        }
      }
      for (String name : nonNull) {
        variants.add(new ScalarSchema(scalarType(name), meta));
      }
      if (variants.isEmpty()) {
        variants.add(new ScalarSchema(ScalarType.ANY, meta));
      }
      SchemaNode base =
          variants.size() == 1 ? variants.get(0) : new UnionSchema(variants, null, meta);
      if (nullable) {
        List<SchemaNode> withNull = new ArrayList<>(variants);
        withNull.add(new ScalarSchema(ScalarType.NULL, SchemaMeta.empty()));
        base = new UnionSchema(withNull, null, meta);
      }
      return base;
    }
    return new ScalarSchema(scalarType(typeName(node)), meta);
  }

  private SchemaMeta meta(JsonNode node) {
    return new SchemaMeta(
        text(node, "title"),
        text(node, "description"),
        text(node, "format"),
        value(node.get("default")),
        value(node.get("example")),
        enumValues(node.get("enum")),
        false,
        node.has("deprecated") && node.get("deprecated").asBoolean());
  }

  private List<String> enumValues(JsonNode node) {
    if (node == null || !node.isArray()) {
      return List.of();
    }
    List<String> values = new ArrayList<>();
    node.forEach(value -> values.add(value.asText()));
    return values;
  }

  private Object value(JsonNode node) {
    return node == null || node.isNull() ? null : mapper.convertValue(node, Object.class);
  }

  private static String text(JsonNode node, String field) {
    return node.hasNonNull(field) ? node.get(field).asText() : null;
  }

  private static String typeName(JsonNode node) {
    JsonNode type = node.get("type");
    if (type == null || type.isNull()) {
      return null;
    }
    if (type.isArray()) {
      for (JsonNode item : type) {
        if (!"null".equals(item.asText())) {
          return item.asText();
        }
      }
      return "null";
    }
    return type.asText();
  }

  private static ScalarType scalarType(String name) {
    if (name == null) {
      return ScalarType.ANY;
    }
    return switch (name) {
      case "string" -> ScalarType.STRING;
      case "integer" -> ScalarType.INTEGER;
      case "number" -> ScalarType.NUMBER;
      case "boolean" -> ScalarType.BOOLEAN;
      case "null" -> ScalarType.NULL;
      default -> ScalarType.ANY;
    };
  }
}
