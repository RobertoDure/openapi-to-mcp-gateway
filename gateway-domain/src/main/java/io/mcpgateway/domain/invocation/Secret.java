package io.mcpgateway.domain.invocation;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * An opaque secret. Its {@code toString} never reveals the value: logs leave the trust boundary
 * (guardrail G3).
 */
public final class Secret {

  private final byte[] value;

  private Secret(byte[] value) {
    this.value = value.clone();
  }

  public static Secret of(byte[] value) {
    if (value == null || value.length == 0) {
      throw new DomainValidationException("Secret must not be empty");
    }
    return new Secret(value);
  }

  public static Secret of(String value) {
    if (value == null || value.isEmpty()) {
      throw new DomainValidationException("Secret must not be empty");
    }
    return new Secret(value.getBytes(StandardCharsets.UTF_8));
  }

  /** A copy, so callers cannot mutate the stored value. */
  public byte[] reveal() {
    return value.clone();
  }

  public int length() {
    return value.length;
  }

  @Override
  public String toString() {
    return "Secret[redacted]";
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Secret secret && Arrays.equals(value, secret.value);
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(value);
  }
}
