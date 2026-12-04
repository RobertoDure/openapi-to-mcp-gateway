package io.mcpgateway.domain.tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.domain.exception.DomainValidationException;
import org.junit.jupiter.api.Test;

class ToolNameTest {

  @Test
  void acceptsTheDocumentedCharacterSet() {
    assertThat(ToolName.of("get_pets-1").value()).isEqualTo("get_pets-1");
    assertThat(ToolName.of("A".repeat(64)).value()).hasSize(64);
  }

  @Test
  void rejectsHostileNames() {
    assertThatThrownBy(() -> ToolName.of(null)).isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> ToolName.of("")).isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> ToolName.of("has space"))
        .isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> ToolName.of("semi;colon"))
        .isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> ToolName.of("A".repeat(65)))
        .isInstanceOf(DomainValidationException.class);
    assertThatThrownBy(() -> ToolName.of("path/../escape"))
        .isInstanceOf(DomainValidationException.class);
  }
}
