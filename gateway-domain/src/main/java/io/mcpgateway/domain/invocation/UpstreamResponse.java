package io.mcpgateway.domain.invocation;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Status, headers, bytes, type, and duration: never a framework response object. */
public record UpstreamResponse(
    int status, Map<String, String> headers, byte[] body, String contentType, long durationMillis) {

  public UpstreamResponse {
    if (status < 100 || status > 599) {
      throw new DomainValidationException("Upstream status out of range: " + status);
    }
    headers = headers == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(headers));
    body = body == null ? new byte[0] : body.clone();
    if (contentType == null) {
      contentType = "application/octet-stream";
    }
    if (durationMillis < 0) {
      throw new DomainValidationException("Upstream duration must not be negative");
    }
  }
}
