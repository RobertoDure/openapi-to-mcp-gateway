package io.mcpgateway.domain.invocation;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class SecretTest {

  @Test
  void neverRevealsItselfInToString() {
    Secret secret = Secret.of("super-secret");
    assertThat(secret.toString()).isEqualTo("Secret[redacted]").doesNotContain("super-secret");
  }

  @Test
  void revealReturnsACopy() {
    Secret secret = Secret.of("abc");
    byte[] revealed = secret.reveal();
    revealed[0] = 'z';
    assertThat(new String(secret.reveal(), StandardCharsets.UTF_8)).isEqualTo("abc");
  }
}
