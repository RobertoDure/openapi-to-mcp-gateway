package io.mcpgateway.domain.tool;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.regex.Pattern;

/** An MCP tool name. The character set is deliberately narrow: models handle it best. */
public record ToolName(String value) {

  private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9_-]{1,64}");

  public ToolName {
    if (value == null || !ALLOWED.matcher(value).matches()) {
      throw new DomainValidationException("ToolName must match [A-Za-z0-9_-]{1,64}, was: " + value);
    }
  }

  public static ToolName of(String value) {
    return new ToolName(value);
  }

  @Override
  public String toString() {
    return value;
  }
}
