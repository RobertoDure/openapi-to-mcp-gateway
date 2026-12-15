package io.mcpgateway.adapter.out.spec;

import java.time.Duration;
import java.util.List;

/** Configuration for spec fetching. The allow-list is the primary control. */
public record SpecFetchProperties(
    List<String> allowedHosts,
    int maxRedirects,
    Duration timeout,
    int maxBytes,
    boolean allowPrivateAddresses) {

  public SpecFetchProperties {
    allowedHosts =
        allowedHosts == null
            ? List.of()
            : allowedHosts.stream()
                .filter(host -> host != null && !host.isBlank())
                .map(String::trim)
                .toList();
    if (maxRedirects < 0 || maxRedirects > 10) {
      throw new IllegalArgumentException("maxRedirects must be between 0 and 10");
    }
    if (timeout == null || timeout.isNegative() || timeout.isZero()) {
      throw new IllegalArgumentException("timeout must be positive");
    }
    if (maxBytes < 1024) {
      throw new IllegalArgumentException("maxBytes must be at least 1024");
    }
  }

  public static SpecFetchProperties defaults() {
    return new SpecFetchProperties(List.of(), 3, Duration.ofSeconds(10), 8 * 1024 * 1024, false);
  }
}
