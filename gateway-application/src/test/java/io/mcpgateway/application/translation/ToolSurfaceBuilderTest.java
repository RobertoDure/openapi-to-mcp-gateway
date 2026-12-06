package io.mcpgateway.application.translation;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.application.fakes.TestFixtures;
import io.mcpgateway.application.result.ToolListView;
import io.mcpgateway.application.result.ToolView;
import io.mcpgateway.domain.policy.MutatingMethodPolicy;
import io.mcpgateway.domain.policy.ToolNamePolicy;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ToolSurfaceBuilderTest {

  private final JsonSchemaWriter writer = new JsonSchemaWriter();
  private final ToolSurfaceBuilder builder =
      new ToolSurfaceBuilder(
          new ToolNamePolicy(), new MutatingMethodPolicy(), writer, new BudgetPlanner(writer));

  @Test
  void petstoreStaysFlat() {
    ToolListView view = builder.build(TestFixtures.petApi().operations(), 6000).view();

    assertThat(view.mode()).isEqualTo("FLAT");
    assertThat(view.tools()).hasSize(3);
    ToolView getPet =
        view.tools().stream()
            .filter(tool -> tool.name().equals("getPet"))
            .findFirst()
            .orElseThrow();
    assertThat(getPet.inputSchema()).containsEntry("type", "object");
    assertThat(getPet.inputSchema().toString()).contains("petId");
    assertThat(getPet.description()).contains("Get a pet");
    assertThat(view.estimatedTokens()).isPositive();
  }

  @Test
  void largeSurfaceIsGroupedAndSearchable() {
    SurfacePlan plan = builder.build(TestFixtures.syntheticApi(400).operations(), 6000);
    ToolListView view = plan.view();

    assertThat(view.mode()).isEqualTo("GROUPED");
    assertThat(view.searchEnabled()).isTrue();
    assertThat(view.groups()).hasSize(4);
    assertThat(view.tools())
        .extracting(ToolView::name)
        .contains("search_operations", "group_pets", "group_store", "group_users", "group_orders");
    assertThat(view.estimatedTokens()).isLessThanOrEqualTo(6000);
  }

  @Test
  void searchReturnsRelevantOperations() {
    SurfacePlan plan = builder.build(TestFixtures.syntheticApi(400).operations(), 6000);

    assertThat(plan.search("op7")).isNotEmpty();
    assertThat(plan.search("op7"))
        .allSatisfy(result -> assertThat(String.valueOf(result.get("name"))).contains("op7"));
    assertThat(plan.search("nothing-matches-this")).isEmpty();
  }

  @Test
  void resolvesFlatAndGroupedCalls() {
    SurfacePlan flat = builder.build(TestFixtures.petApi().operations(), 6000);
    assertThat(flat.resolve("getPet", Map.of("petId", "1"))).isPresent();
    assertThat(flat.resolve("getPet", Map.of("petId", "1")).orElseThrow().operation().key())
        .isEqualTo("GET /pets/{petId}");
    assertThat(flat.resolve("nope", Map.of())).isEmpty();

    SurfacePlan grouped = builder.build(TestFixtures.syntheticApi(400).operations(), 6000);
    assertThat(
            grouped.resolve(
                "group_pets", Map.of("operation", "op0", "arguments", Map.of("id", "5"))))
        .isPresent();
    assertThat(
            grouped
                .resolve("group_pets", Map.of("operation", "op0", "arguments", Map.of("id", "5")))
                .orElseThrow()
                .arguments())
        .containsEntry("id", "5");
    assertThat(grouped.resolve("search_operations", Map.of("query", "op0")).orElseThrow().search())
        .isTrue();
  }
}
