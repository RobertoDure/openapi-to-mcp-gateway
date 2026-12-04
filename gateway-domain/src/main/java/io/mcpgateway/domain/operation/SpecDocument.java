package io.mcpgateway.domain.operation;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.nio.charset.StandardCharsets;

/** A fetched specification document, already past the SSRF guard. */
public record SpecDocument(byte[] content, String contentType, String finalUrl) {

  public SpecDocument {
    if (content == null || content.length == 0) {
      throw new DomainValidationException("Specification document is empty");
    }
    if (finalUrl == null || finalUrl.isBlank()) {
      throw new DomainValidationException("Specification document requires a final URL");
    }
    content = content.clone();
  }

  public String text() {
    return new String(content, StandardCharsets.UTF_8);
  }
}
