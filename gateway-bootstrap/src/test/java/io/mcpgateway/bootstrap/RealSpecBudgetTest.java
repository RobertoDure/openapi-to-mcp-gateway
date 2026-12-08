package io.mcpgateway.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.adapter.out.spec.SwaggerSpecParser;
import io.mcpgateway.application.fakes.TestFixtures;
import io.mcpgateway.application.translation.BudgetPlanner;
import io.mcpgateway.application.translation.JsonSchemaWriter;
import io.mcpgateway.application.translation.OperationNormalizer;
import io.mcpgateway.application.translation.SchemaNormalizer;
import io.mcpgateway.application.translation.SurfacePlan;
import io.mcpgateway.application.translation.ToolSurfaceBuilder;
import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.operation.SpecDocument;
import io.mcpgateway.domain.policy.MutatingMethodPolicy;
import io.mcpgateway.domain.policy.ToolNamePolicy;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** The budget claim, measured on the real Petstore document and a synthetic 400-op spec. */
class RealSpecBudgetTest {

  @Test
  void petstoreStaysFlatAndTheSyntheticSpecIsGrouped() throws Exception {
    String petstore;
    try (InputStream in = getClass().getResourceAsStream("/petstore.json")) {
      assertThat(in).isNotNull();
      petstore = new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
    ParsedApi api =
        new SwaggerSpecParser()
            .parse(
                new SpecDocument(
                    petstore.getBytes(StandardCharsets.UTF_8),
                    "application/json",
                    "https://petstore3.swagger.io/api/v3/openapi.json"));
    var normalized = new OperationNormalizer(new SchemaNormalizer()).normalize(api);

    JsonSchemaWriter writer = new JsonSchemaWriter();
    ToolSurfaceBuilder builder =
        new ToolSurfaceBuilder(
            new ToolNamePolicy(), new MutatingMethodPolicy(), writer, new BudgetPlanner(writer));

    SurfacePlan real = builder.build(normalized.operations(), 6000);
    System.out.println(
        "PETSTORE ops="
            + normalized.operations().size()
            + " mode="
            + real.mode()
            + " tools="
            + real.exposedTools().size()
            + " tokens="
            + real.estimatedTokens());
    assertThat(real.mode().name()).isEqualTo("FLAT");
    assertThat(real.estimatedTokens()).isLessThanOrEqualTo(6000);

    var synthetic =
        new OperationNormalizer(new SchemaNormalizer()).normalize(TestFixtures.syntheticApi(400));
    SurfacePlan grouped = builder.build(synthetic.operations(), 6000);
    System.out.println(
        "SYNTHETIC_400 ops="
            + synthetic.operations().size()
            + " mode="
            + grouped.mode()
            + " tools="
            + grouped.exposedTools().size()
            + " tokens="
            + grouped.estimatedTokens());
    assertThat(grouped.mode().name()).isEqualTo("GROUPED");
    assertThat(grouped.estimatedTokens()).isLessThanOrEqualTo(6000);
  }
}
