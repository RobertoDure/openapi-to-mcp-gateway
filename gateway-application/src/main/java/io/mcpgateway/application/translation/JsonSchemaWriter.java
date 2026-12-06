package io.mcpgateway.application.translation;

import io.mcpgateway.domain.schema.ArraySchema;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.schema.SchemaRef;
import io.mcpgateway.domain.schema.UnionSchema;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Serialises the neutral schema model to JSON Schema 2020-12, without a JSON library. */
public final class JsonSchemaWriter {

  public String write(SchemaNode node) {
    return JsonWriter.write(toMap(node));
  }

  public Map<String, Object> toMap(SchemaNode node) {
    Map<String, Object> map = new LinkedHashMap<>();
    if (node instanceof ObjectSchema object) {
      writeObject(object, map);
    } else if (node instanceof ArraySchema array) {
      map.put("type", "array");
      map.put("items", toMap(array.items()));
    } else if (node instanceof ScalarSchema scalar) {
      writeScalar(scalar, map);
    } else if (node instanceof SchemaRef ref) {
      map.put("$ref", ref.pointer());
    } else if (node instanceof UnionSchema union) {
      writeUnion(union, map);
    } else {
      throw new IllegalStateException("Unknown schema node " + node.getClass());
    }
    return map;
  }

  private void writeObject(ObjectSchema object, Map<String, Object> map) {
    map.put("type", "object");
    Map<String, Object> properties = new LinkedHashMap<>();
    object.properties().forEach((name, schema) -> properties.put(name, toMap(schema)));
    map.put("properties", properties);
    if (!object.required().isEmpty()) {
      map.put("required", new ArrayList<>(object.required()));
    }
    if (!object.additionalProperties()) {
      map.put("additionalProperties", false);
    }
    applyMeta(object.meta(), map);
  }

  private void writeScalar(ScalarSchema scalar, Map<String, Object> map) {
    if (scalar.type() != ScalarType.ANY) {
      map.put("type", typeName(scalar.type()));
    }
    applyMeta(scalar.meta(), map);
  }

  private void writeUnion(UnionSchema union, Map<String, Object> map) {
    List<SchemaNode> variants = union.variants();
    if (variants.size() == 2) {
      SchemaNode first = variants.get(0);
      SchemaNode second = variants.get(1);
      if (isNull(first)) {
        writeNullable(second, map, union.meta());
        return;
      }
      if (isNull(second)) {
        writeNullable(first, map, union.meta());
        return;
      }
    }
    List<Map<String, Object>> options = new ArrayList<>();
    for (SchemaNode variant : variants) {
      options.add(toMap(variant));
    }
    map.put("oneOf", options);
    if (union.discriminator() != null && !union.discriminator().isBlank()) {
      map.put("x-discriminator", union.discriminator());
    }
    applyMeta(union.meta(), map);
  }

  private void writeNullable(SchemaNode variant, Map<String, Object> map, SchemaMeta meta) {
    map.putAll(toMap(variant));
    Object type = map.get("type");
    List<String> types = new ArrayList<>();
    if (type instanceof String text) {
      types.add(text);
    } else if (type instanceof List<?> existing) {
      existing.forEach(item -> types.add(String.valueOf(item)));
    }
    if (!types.contains("null")) {
      types.add("null");
    }
    map.put("type", types);
    applyMeta(meta, map);
  }

  private void applyMeta(SchemaMeta meta, Map<String, Object> map) {
    if (meta == null) {
      return;
    }
    putIfPresent(map, "title", meta.title());
    putIfPresent(map, "description", meta.description());
    putIfPresent(map, "format", meta.format());
    putIfPresent(map, "default", meta.defaultValue());
    putIfPresent(map, "example", meta.example());
    if (!meta.enumValues().isEmpty()) {
      map.put("enum", new ArrayList<>(meta.enumValues()));
    }
    if (meta.deprecated()) {
      map.put("deprecated", true);
    }
  }

  private static void putIfPresent(Map<String, Object> map, String key, Object value) {
    if (value != null) {
      map.put(key, value);
    }
  }

  private static boolean isNull(SchemaNode node) {
    return node instanceof ScalarSchema scalar && scalar.type() == ScalarType.NULL;
  }

  private static String typeName(ScalarType type) {
    return switch (type) {
      case STRING -> "string";
      case INTEGER -> "integer";
      case NUMBER -> "number";
      case BOOLEAN -> "boolean";
      case NULL -> "null";
      case ANY -> throw new IllegalStateException("ANY has no JSON type");
    };
  }
}
