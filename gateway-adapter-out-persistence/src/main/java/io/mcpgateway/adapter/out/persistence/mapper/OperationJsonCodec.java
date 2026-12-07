package io.mcpgateway.adapter.out.persistence.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.mcpgateway.domain.operation.HttpMethod;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.Parameter;
import io.mcpgateway.domain.operation.ParameterLocation;
import io.mcpgateway.domain.operation.PathTemplate;
import io.mcpgateway.domain.schema.SchemaNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Encodes and decodes every part of an operation that is not a plain column. */
public final class OperationJsonCodec {

  private final ObjectMapper mapper;
  private final SchemaJsonCodec schemas;

  public OperationJsonCodec(ObjectMapper mapper, SchemaJsonCodec schemas) {
    this.mapper = mapper;
    this.schemas = schemas;
  }

  public String tags(List<String> tags) {
    return write(mapper.valueToTree(tags == null ? List.of() : tags));
  }

  public String scopes(Set<String> scopes) {
    return write(mapper.valueToTree(scopes == null ? Set.of() : scopes));
  }

  public String parameters(List<Parameter> parameters) {
    ArrayNode array = mapper.createArrayNode();
    for (Parameter parameter : parameters) {
      ObjectNode item = array.addObject();
      item.put("name", parameter.name());
      item.put("location", parameter.location().name());
      item.put("required", parameter.required());
      item.set("schema", schemas.toJson(parameter.schema()));
    }
    return write(array);
  }

  public String responses(Map<String, SchemaNode> responses) {
    ObjectNode object = mapper.createObjectNode();
    responses.forEach((status, schema) -> object.set(status, schemas.toJson(schema)));
    return write(object);
  }

  public String requestBody(SchemaNode body) {
    return body == null ? null : schemas.encode(body);
  }

  public List<String> tags(String json) {
    if (json == null || json.isBlank()) {
      return List.of();
    }
    List<String> values = new ArrayList<>();
    readArray(json).forEach(value -> values.add(value.asText()));
    return values;
  }

  public Set<String> scopes(String json) {
    return new LinkedHashSet<>(tags(json));
  }

  public List<Parameter> parameters(String json) {
    if (json == null || json.isBlank()) {
      return List.of();
    }
    List<Parameter> parameters = new ArrayList<>();
    readArray(json)
        .forEach(
            node ->
                parameters.add(
                    new Parameter(
                        node.get("name").asText(),
                        ParameterLocation.valueOf(node.get("location").asText()),
                        node.get("required").asBoolean(),
                        schemas.fromJson(node.get("schema")))));
    return parameters;
  }

  public Map<String, SchemaNode> responses(String json) {
    if (json == null || json.isBlank()) {
      return Map.of();
    }
    Map<String, SchemaNode> responses = new LinkedHashMap<>();
    try {
      JsonNode node = mapper.readTree(json);
      node.fields()
          .forEachRemaining(
              entry -> responses.put(entry.getKey(), schemas.fromJson(entry.getValue())));
    } catch (Exception e) {
      throw new IllegalStateException("Cannot decode responses", e);
    }
    return responses;
  }

  public SchemaNode requestBody(String json) {
    return json == null || json.isBlank() ? null : schemas.decode(json);
  }

  public Operation toDomain(
      String operationId,
      HttpMethod method,
      String path,
      String summary,
      String description,
      String tagsJson,
      String parametersJson,
      String requestBodyJson,
      String responsesJson,
      String scopesJson,
      boolean deprecated) {
    return new Operation(
        operationId,
        method,
        new PathTemplate(path),
        summary,
        description,
        tags(tagsJson),
        parameters(parametersJson),
        requestBody(requestBodyJson),
        responses(responsesJson),
        scopes(scopesJson),
        deprecated);
  }

  private ArrayNode readArray(String json) {
    try {
      JsonNode node = mapper.readTree(json);
      if (node instanceof ArrayNode array) {
        return array;
      }
      throw new IllegalStateException("Expected a JSON array");
    } catch (Exception e) {
      throw new IllegalStateException("Cannot decode JSON array", e);
    }
  }

  private String write(JsonNode node) {
    try {
      return mapper.writeValueAsString(node);
    } catch (Exception e) {
      throw new IllegalStateException("Cannot encode JSON", e);
    }
  }
}
