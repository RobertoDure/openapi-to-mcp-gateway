package io.mcpgateway.adapter.out.spec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.domain.exception.UnsupportedSpecificationException;
import io.mcpgateway.domain.operation.HttpMethod;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.operation.SpecDocument;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.UnionSchema;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class SwaggerSpecParserTest {

  private final SwaggerSpecParser parser = new SwaggerSpecParser();

  @Test
  void mapsOperationsParametersAndBodies() {
    ParsedApi api = parser.parse(document(SpecFixture.petstore()));

    assertThat(api.title()).isEqualTo("Petstore");
    assertThat(api.baseUrl()).isEqualTo("https://api.example.test/v1");
    assertThat(api.operations()).hasSize(3);

    Operation get =
        api.operations().stream()
            .filter(o -> o.key().equals("GET /pets/{petId}"))
            .findFirst()
            .orElseThrow();
    assertThat(get.operationId()).isEqualTo("getPet");
    assertThat(get.tags()).containsExactly("pets");
    assertThat(get.parameters()).extracting(p -> p.name()).containsExactly("petId");
    // The credential-bearing header is not part of the tool surface.
    assertThat(get.parameters())
        .extracting(p -> p.name().toLowerCase())
        .doesNotContain("authorization");

    Operation delete =
        api.operations().stream()
            .filter(o -> o.method() == HttpMethod.DELETE)
            .findFirst()
            .orElseThrow();
    assertThat(delete.deprecated()).isTrue();

    Operation create =
        api.operations().stream()
            .filter(o -> o.operationId().equals("createPet"))
            .findFirst()
            .orElseThrow();
    assertThat(create.requiredScopes()).containsExactly("pets:write");
    assertThat(create.requestBody()).isInstanceOf(ObjectSchema.class);
    ObjectSchema body = (ObjectSchema) create.requestBody();
    assertThat(body.properties()).containsKeys("id", "name", "age");
    assertThat(body.required()).contains("id");
  }

  @Test
  void keepsComponentsForTheNormaliser() {
    ParsedApi api = parser.parse(document(SpecFixture.petstore()));
    assertThat(api.components()).containsKeys("Pet", "NewPet", "Choice");
    assertThat(api.components().get("Choice")).isInstanceOf(UnionSchema.class);
  }

  @Test
  void rejectsNonSpecifications() {
    assertThatThrownBy(() -> parser.parse(document("{\"hello\":\"world\"}")))
        .isInstanceOf(UnsupportedSpecificationException.class);
  }

  @Test
  void rejectsAnEmptyPathSet() {
    assertThatThrownBy(
            () ->
                parser.parse(
                    document(
                        "{\"openapi\":\"3.0.1\",\"info\":{\"title\":\"x\",\"version\":\"1\"},\"servers\":[{\"url\":\"https://x.test\"}],\"paths\":{}}")))
        .isInstanceOf(UnsupportedSpecificationException.class);
  }

  private static SpecDocument document(String json) {
    return new SpecDocument(
        json.getBytes(StandardCharsets.UTF_8),
        "application/json",
        "https://spec.test/openapi.json");
  }
}
