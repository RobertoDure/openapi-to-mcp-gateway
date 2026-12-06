package io.mcpgateway.application.translation;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.schema.SchemaRef;
import io.mcpgateway.domain.schema.UnionSchema;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.junit.jupiter.api.Test;

class SchemaNormalizerTest {

  private final SchemaNormalizer normalizer = new SchemaNormalizer();

  @Test
  void resolvesLocalReferencesAndNestedReferences() {
    Map<String, SchemaNode> components = new LinkedHashMap<>();
    components.put(
        "Pet",
        new ObjectSchema(
            Map.of("owner", new SchemaRef("#/components/schemas/Owner")),
            Set.of("owner"),
            true,
            SchemaMeta.empty()));
    components.put(
        "Owner", new ScalarSchema(ScalarType.STRING, SchemaMeta.description("Owner name")));

    NormalizedSchema normalized =
        normalizer.normalize(new SchemaRef("#/components/schemas/Pet"), components);

    assertThat(normalized.warnings()).isEmpty();
    ObjectSchema pet = (ObjectSchema) normalized.schema();
    assertThat(pet.properties().get("owner")).isInstanceOf(ScalarSchema.class);
    assertThat(containsReference(pet)).isFalse();
  }

  @Test
  void detectsCyclesAndEmitsAPlaceholderWarning() {
    Map<String, SchemaNode> components =
        Map.of(
            "A",
                new ObjectSchema(
                    Map.of("b", new SchemaRef("#/components/schemas/B")),
                    Set.of(),
                    true,
                    SchemaMeta.empty()),
            "B", new SchemaRef("#/components/schemas/A"));

    NormalizedSchema normalized =
        normalizer.normalize(new SchemaRef("#/components/schemas/A"), components);

    assertThat(normalized.warnings()).anyMatch(warning -> warning.contains("cycle"));
    assertThat(containsReference(normalized.schema())).isFalse();
  }

  @Test
  void capsReferenceDepth() {
    Map<String, SchemaNode> chain = new LinkedHashMap<>();
    for (int i = 0; i < 20; i++) {
      chain.put("S" + i, new SchemaRef("#/components/schemas/S" + (i + 1)));
    }
    chain.put("S20", new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()));

    NormalizedSchema normalized =
        normalizer.normalize(new SchemaRef("#/components/schemas/S0"), chain);

    assertThat(normalized.warnings()).anyMatch(warning -> warning.contains("depth cap"));
    assertThat(containsReference(normalized.schema())).isFalse();
  }

  @Test
  void nullableBecomesATypeUnionWithNull() {
    SchemaNode scalar = new ScalarSchema(ScalarType.STRING, SchemaMeta.empty().asNullable());
    SchemaNode normalized = normalizer.normalize(scalar, Map.of()).schema();

    assertThat(normalized).isInstanceOf(UnionSchema.class);
    UnionSchema union = (UnionSchema) normalized;
    assertThat(union.variants()).hasSize(2);
    assertThat(union.variants().get(1))
        .isInstanceOfSatisfying(
            ScalarSchema.class, schema -> assertThat(schema.type()).isEqualTo(ScalarType.NULL));
  }

  @Test
  void flattensNestedUnions() {
    SchemaNode union =
        new UnionSchema(
            List.of(
                new UnionSchema(
                    List.of(
                        new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()),
                        new ScalarSchema(ScalarType.INTEGER, SchemaMeta.empty())),
                    null,
                    SchemaMeta.empty()),
                new ScalarSchema(ScalarType.BOOLEAN, SchemaMeta.empty())),
            null,
            SchemaMeta.empty());

    UnionSchema normalized = (UnionSchema) normalizer.normalize(union, Map.of()).schema();
    assertThat(normalized.variants()).hasSize(3);
  }

  @Test
  void missingReferencesBecomeWarningsNotReferences() {
    NormalizedSchema normalized =
        normalizer.normalize(new SchemaRef("#/components/schemas/Missing"), Map.of());
    assertThat(normalized.warnings()).anyMatch(warning -> warning.contains("Unresolved"));
    assertThat(containsReference(normalized.schema())).isFalse();
  }

  @Property(tries = 100)
  void noReferenceSurvivesWhateverTheShape(@ForAll("schemas") SchemaNode schema) {
    Map<String, SchemaNode> components = new LinkedHashMap<>();
    components.put(
        "A",
        new ObjectSchema(
            Map.of("next", new SchemaRef("#/components/schemas/B")),
            Set.of(),
            true,
            SchemaMeta.empty()));
    components.put("B", new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()));

    SchemaNode normalized = normalizer.normalize(schema, components).schema();
    assertThat(containsReference(normalized)).isFalse();
  }

  @Provide
  Arbitrary<SchemaNode> schemas() {
    return Arbitraries.recursive(
        () ->
            Arbitraries.oneOf(
                Arbitraries.just(new ScalarSchema(ScalarType.STRING, SchemaMeta.empty())),
                Arbitraries.just((SchemaNode) new SchemaRef("#/components/schemas/A"))),
        nested ->
            Arbitraries.oneOf(
                nested.map(items -> (SchemaNode) SchemaNode.array(items, SchemaMeta.empty())),
                nested.map(
                    items ->
                        (SchemaNode)
                            new ObjectSchema(
                                Map.of("value", items), Set.of("value"), true, SchemaMeta.empty())),
                nested.map(
                    items ->
                        (SchemaNode)
                            new UnionSchema(
                                List.of(
                                    items, new ScalarSchema(ScalarType.NULL, SchemaMeta.empty())),
                                null,
                                SchemaMeta.empty()))),
        4);
  }

  private static boolean containsReference(SchemaNode node) {
    if (node instanceof SchemaRef) {
      return true;
    }
    if (node instanceof ObjectSchema object) {
      return object.properties().values().stream()
          .anyMatch(SchemaNormalizerTest::containsReference);
    }
    if (node instanceof io.mcpgateway.domain.schema.ArraySchema array) {
      return containsReference(array.items());
    }
    if (node instanceof UnionSchema union) {
      return union.variants().stream().anyMatch(SchemaNormalizerTest::containsReference);
    }
    return false;
  }
}
