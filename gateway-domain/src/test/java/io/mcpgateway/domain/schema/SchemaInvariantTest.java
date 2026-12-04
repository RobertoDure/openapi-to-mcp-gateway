package io.mcpgateway.domain.schema;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SchemaInvariantTest {

  @Test
  void refsMustBeLocalPointers() {
    assertThatThrownBy(() -> new SchemaRef("https://example.com/schema"))
        .isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> new SchemaRef(null)).isInstanceOf(DomainValidationException.class);
  }

  @Test
  void arraysRequireItems() {
    assertThatThrownBy(() -> new ArraySchema(null, SchemaMeta.empty()))
        .isInstanceOf(DomainValidationException.class);
  }

  @Test
  void unionsRequireVariants() {
    assertThatThrownBy(() -> new UnionSchema(List.of(), null, SchemaMeta.empty()))
        .isInstanceOf(DomainValidationException.class);
  }

  @Test
  void objectSchemasCopyTheirProperties() {
    ObjectSchema schema =
        new ObjectSchema(
            Map.of("a", SchemaNode.scalar(ScalarType.STRING, SchemaMeta.empty())),
            java.util.Set.of("a"),
            true,
            SchemaMeta.empty());
    assertThatThrownBy(() -> schema.properties().put("b", null))
        .isInstanceOf(UnsupportedOperationException.class);
  }
}
