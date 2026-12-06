package io.mcpgateway.application.translation;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.application.exception.InvalidArguments;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.schema.UnionSchema;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArgumentValidatorTest {

  private final ArgumentValidator validator = new ArgumentValidator();

  private final SchemaNode schema =
      new ObjectSchema(
          Map.of(
              "name",
              new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()),
              "age",
              new ScalarSchema(ScalarType.INTEGER, SchemaMeta.empty()),
              "color",
              new ScalarSchema(
                  ScalarType.STRING,
                  new SchemaMeta(
                      null, null, null, null, null, List.of("red", "blue"), false, false)),
              "tags",
              SchemaNode.array(
                  new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()), SchemaMeta.empty())),
          Set.of("name"),
          false,
          SchemaMeta.empty());

  @Test
  void acceptsValidArguments() {
    assertThatCode(
            () ->
                validator.validate(
                    schema,
                    Map.of("name", "Rex", "age", 3, "color", "red", "tags", List.of("a", "b"))))
        .doesNotThrowAnyException();
  }

  @Test
  void requiresMandatoryProperties() {
    assertThatThrownBy(() -> validator.validate(schema, Map.of()))
        .isInstanceOf(InvalidArguments.class)
        .hasMessageContaining("name");
  }

  @Test
  void checksTypesAndEnums() {
    assertThatThrownBy(() -> validator.validate(schema, Map.of("name", "Rex", "age", "old")))
        .isInstanceOf(InvalidArguments.class)
        .hasMessageContaining("age");
    assertThatThrownBy(() -> validator.validate(schema, Map.of("name", "Rex", "color", "green")))
        .isInstanceOf(InvalidArguments.class)
        .hasMessageContaining("must be one of");
    assertThatThrownBy(() -> validator.validate(schema, Map.of("name", 7)))
        .isInstanceOf(InvalidArguments.class);
  }

  @Test
  void rejectsUnknownPropertiesWhenTheSchemaIsClosed() {
    assertThatThrownBy(() -> validator.validate(schema, Map.of("name", "Rex", "extra", true)))
        .isInstanceOf(InvalidArguments.class)
        .hasMessageContaining("not allowed");
  }

  @Test
  void unionsAcceptAnyMatchingVariant() {
    SchemaNode union =
        new UnionSchema(
            List.of(
                new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()),
                new ScalarSchema(ScalarType.INTEGER, SchemaMeta.empty())),
            null,
            SchemaMeta.empty());
    assertThatCode(() -> validator.validate(union, "x")).doesNotThrowAnyException();
    assertThatCode(() -> validator.validate(union, 3)).doesNotThrowAnyException();
    assertThatThrownBy(() -> validator.validate(union, true)).isInstanceOf(InvalidArguments.class);
  }
}
