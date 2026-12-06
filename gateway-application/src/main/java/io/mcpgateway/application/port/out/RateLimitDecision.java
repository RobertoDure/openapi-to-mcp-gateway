package io.mcpgateway.application.port.out;

/** The admission decision for one call. */
public record RateLimitDecision(boolean allowed, long retryAfterMillis, long remaining) {

  public RateLimitDecision {
    if (retryAfterMillis < 0 || remaining < 0) {
      throw new IllegalArgumentException("Rate limit values must not be negative");
    }
  }

  public static RateLimitDecision allow(long remaining) {
    return new RateLimitDecision(true, 0, remaining);
  }

  public static RateLimitDecision deny(long retryAfterMillis) {
    return new RateLimitDecision(false, retryAfterMillis, 0);
  }
}
