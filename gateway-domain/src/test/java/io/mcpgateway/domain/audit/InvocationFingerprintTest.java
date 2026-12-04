package io.mcpgateway.domain.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class InvocationFingerprintTest {

  @Test
  void isIndependentOfMapOrderAndNesting() {
    Map<String, Object> first = new LinkedHashMap<>();
    first.put("b", 2);
    first.put("a", Map.of("y", List.of(1, 2), "x", "z"));
    Map<String, Object> second = new LinkedHashMap<>();
    second.put("a", Map.of("x", "z", "y", List.of(1, 2)));
    second.put("b", 2);
    assertThat(InvocationFingerprint.of(first)).isEqualTo(InvocationFingerprint.of(second));
    assertThat(InvocationFingerprint.of(first)).matches("[0-9a-f]{64}");
  }

  @Test
  void differentArgumentsGiveDifferentFingerprints() {
    assertThat(InvocationFingerprint.of(Map.of("a", 1)))
        .isNotEqualTo(InvocationFingerprint.of(Map.of("a", 2)));
  }

  @Test
  void emptyArgumentsStillHash() {
    assertThat(InvocationFingerprint.of(Map.of())).hasSize(64);
  }
}
