package io.mcpgateway.domain.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScopesTest {

  @Test
  void matchingIsCaseSensitiveAndAllOf() {
    Scopes scopes = Scopes.of("pets:read", "pets:write");
    assertThat(scopes.containsAll(List.of("pets:read"))).isTrue();
    assertThat(scopes.containsAll(List.of("pets:read", "pets:write"))).isTrue();
    assertThat(scopes.containsAll(List.of("PETS:READ"))).isFalse();
    assertThat(scopes.containsAll(List.of("pets:read", "admin"))).isFalse();
  }

  @Test
  void immutableAndValidated() {
    Scopes scopes = Scopes.of("a");
    assertThatThrownBy(() -> scopes.asSet().add("b"))
        .isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> Scopes.of(" ")).isInstanceOf(DomainValidationException.class);
  }
}
