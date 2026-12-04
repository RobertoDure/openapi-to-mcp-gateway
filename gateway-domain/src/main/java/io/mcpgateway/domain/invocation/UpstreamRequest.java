package io.mcpgateway.domain.invocation;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/** A framework-free description of the upstream call an adapter must perform. */
public record UpstreamRequest(
    String method, String url, Map<String, String> headers, byte[] body, Duration timeout) {

  public UpstreamRequest {
    if (method == null || method.isBlank()) {
      throw new DomainValidationException("Upstream method must not be blank");
    }
    if (url == null || url.isBlank()) {
      throw new DomainValidationException("Upstream URL must not be blank");
    }
    headers = headers == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(headers));
    body = body == null ? new byte[0] : body.clone();
    if (timeout == null || timeout.isNegative() || timeout.isZero()) {
      throw new DomainValidationException("Upstream timeout must be positive");
    }
  }

  public UpstreamRequest withHeader(String name, String value) {
    Map<String, String> updated = new LinkedHashMap<>(headers);
    updated.put(name, value);
    return new UpstreamRequest(method, url, updated, body, timeout);
  }
}
