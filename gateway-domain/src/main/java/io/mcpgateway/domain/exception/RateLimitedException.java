package io.mcpgateway.domain.exception;

/** The caller exceeded its quota for the gateway. */
public final class RateLimitedException extends DomainException {

  private final long retryAfterMillis;

  public RateLimitedException(long retryAfterMillis) {
    super("rate_limited", "Caller is rate limited");
    this.retryAfterMillis = retryAfterMillis;
  }

  public long retryAfterMillis() {
    return retryAfterMillis;
  }
}
