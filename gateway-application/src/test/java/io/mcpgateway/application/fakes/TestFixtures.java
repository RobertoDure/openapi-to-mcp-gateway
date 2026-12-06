package io.mcpgateway.application.fakes;

import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.agent.Scopes;
import io.mcpgateway.domain.gateway.TenantId;
import io.mcpgateway.domain.operation.HttpMethod;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.Parameter;
import io.mcpgateway.domain.operation.ParameterLocation;
import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.operation.PathTemplate;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.schema.SchemaRef;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Shared neutral-model fixtures for use-case tests. */
public final class TestFixtures {

  public static final TenantId TENANT =
      TenantId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  public static final AgentId AGENT =
      AgentId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));

  private TestFixtures() {}

  public static Scopes scopes(String... values) {
    return Scopes.of(values);
  }

  public static Operation getPet() {
    SchemaNode idSchema = new ScalarSchema(ScalarType.STRING, SchemaMeta.description("Pet id"));
    SchemaNode response =
        new ObjectSchema(
            Map.of("id", new ScalarSchema(ScalarType.STRING, SchemaMeta.empty())),
            Set.of("id"),
            true,
            SchemaMeta.empty());
    return new Operation(
        "getPet",
        HttpMethod.GET,
        new PathTemplate("/pets/{petId}"),
        "Get a pet",
        "Returns one pet",
        List.of("pets"),
        List.of(new Parameter("petId", ParameterLocation.PATH, true, idSchema)),
        null,
        Map.of("200", response),
        Set.of("pets:read"),
        false);
  }

  public static Operation listPets() {
    SchemaNode limit = new ScalarSchema(ScalarType.INTEGER, SchemaMeta.description("Page size"));
    return new Operation(
        "listPets",
        HttpMethod.GET,
        new PathTemplate("/pets"),
        "List pets",
        "Lists every pet",
        List.of("pets"),
        List.of(new Parameter("limit", ParameterLocation.QUERY, false, limit)),
        null,
        Map.of(
            "200",
            SchemaNode.array(
                SchemaNode.scalar(ScalarType.STRING, SchemaMeta.empty()), SchemaMeta.empty())),
        Set.of("pets:read"),
        false);
  }

  public static Operation createPet() {
    SchemaNode body =
        new ObjectSchema(
            Map.of("name", new ScalarSchema(ScalarType.STRING, SchemaMeta.empty())),
            Set.of("name"),
            true,
            SchemaMeta.empty());
    return new Operation(
        "createPet",
        HttpMethod.POST,
        new PathTemplate("/pets"),
        "Create a pet",
        "Adds a pet",
        List.of("pets"),
        List.of(),
        body,
        Map.of("201", body),
        Set.of("pets:write"),
        false);
  }

  public static ParsedApi petApi() {
    Map<String, SchemaNode> components = new LinkedHashMap<>();
    components.put(
        "Pet",
        new ObjectSchema(
            Map.of(
                "id",
                new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()),
                "name",
                new ScalarSchema(ScalarType.STRING, SchemaMeta.empty())),
            Set.of("id"),
            true,
            SchemaMeta.empty()));
    components.put("PetRef", new SchemaRef("#/components/schemas/Pet"));
    return new ParsedApi(
        "Petstore",
        "1.0.0",
        "https://api.example.test/v1",
        List.of(getPet(), listPets(), createPet()),
        components);
  }

  public static ParsedApi syntheticApi(int operationCount) {
    List<Operation> operations = new java.util.ArrayList<>();
    String[] tags = {"pets", "store", "users", "orders"};
    for (int i = 0; i < operationCount; i++) {
      operations.add(
          new Operation(
              "op" + i,
              HttpMethod.GET,
              new PathTemplate("/r" + i + "/{id}"),
              "Operation " + i,
              "Description for operation " + i,
              List.of(tags[i % tags.length]),
              List.of(
                  new Parameter(
                      "id",
                      ParameterLocation.PATH,
                      true,
                      new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()))),
              null,
              Map.of(),
              Set.of(),
              false));
    }
    return new ParsedApi(
        "Synthetic", "1.0.0", "https://synthetic.example.test", operations, Map.of());
  }
}
