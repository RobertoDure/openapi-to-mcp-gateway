package io.mcpgateway.domain.gateway;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.Locale;
import java.util.regex.Pattern;

/** A hex digest of the imported specification. Identifies an import for refresh diffs. */
public record SpecHash(String value) {

  private static final Pattern HEX = Pattern.compile("[0-9a-f]+");

  public SpecHash {
    if (value == null || value.isBlank()) {
      throw new DomainValidationException("SpecHash must not be blank");
    }
    String normalized = value.toLowerCase(Locale.ROOT);
    if (!HEX.matcher(normalized).matches()) {
      throw new DomainValidationException("SpecHash must be hexadecimal");
    }
    value = normalized;
  }

  public static SpecHash of(String value) {
    return new SpecHash(value);
  }

  @Override
  public String toString() {
    return value;
  }
}
