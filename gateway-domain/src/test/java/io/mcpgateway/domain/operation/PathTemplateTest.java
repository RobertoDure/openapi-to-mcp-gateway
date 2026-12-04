package io.mcpgateway.domain.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PathTemplateTest {

  @Test
  void validatesShapeAndListsVariables() {
    PathTemplate template = new PathTemplate("/pets/{petId}/owners/{ownerId}");
    assertThat(template.variables()).containsExactly("petId", "ownerId");
    assertThat(template.render(Map.of("petId", "1", "ownerId", "a b")))
        .isEqualTo("/pets/1/owners/a%20b");
  }

  @Test
  void rejectsMalformedTemplates() {
    assertThatThrownBy(() -> new PathTemplate("pets"))
        .isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> new PathTemplate("/pets/{id"))
        .isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> new PathTemplate("/pets/id}"))
        .isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> new PathTemplate("/pets/{{id}}"))
        .isInstanceOf(DomainValidationException.class);
  }

  @Test
  void renderingAMissingVariableFails() {
    assertThatThrownBy(() -> new PathTemplate("/pets/{id}").render(Map.of()))
        .isInstanceOf(DomainValidationException.class);
  }
}
