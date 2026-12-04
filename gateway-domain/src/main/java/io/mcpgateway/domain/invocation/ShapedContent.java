package io.mcpgateway.domain.invocation;

import io.mcpgateway.domain.exception.DomainValidationException;

/** The result of applying {@code ResultShapingPolicy}. Plain types only. */
public record ShapedContent(
    int status,
    String contentType,
    String text,
    int originalByteLength,
    boolean truncated,
    boolean error,
    boolean binary,
    TruncationHint hint) {

  public ShapedContent {
    if (status < 100 || status > 599) {
      throw new DomainValidationException("HTTP status out of range: " + status);
    }
    if (contentType == null || text == null || hint == null) {
      throw new DomainValidationException("ShapedContent requires type, text, and hint");
    }
  }
}
