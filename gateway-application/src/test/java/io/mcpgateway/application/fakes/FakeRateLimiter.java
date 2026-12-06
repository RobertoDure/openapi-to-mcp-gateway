package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.RateLimitDecision;
import io.mcpgateway.application.port.out.RateLimitKey;
import io.mcpgateway.application.port.out.RateLimiter;
import java.util.concurrent.atomic.AtomicInteger;

/** Records calls; can deny everything to prove typed rejection. */
public final class FakeRateLimiter implements RateLimiter {

  private final AtomicInteger calls = new AtomicInteger();
  private boolean allow = true;
  private long retryAfterMillis = 250;

  @Override
  public RateLimitDecision tryAcquire(RateLimitKey key) {
    calls.incrementAndGet();
    return allow ? RateLimitDecision.allow(99) : RateLimitDecision.deny(retryAfterMillis);
  }

  public FakeRateLimiter denyAll() {
    this.allow = false;
    return this;
  }

  public int calls() {
    return calls.get();
  }

  public long retryAfterMillis() {
    return retryAfterMillis;
  }
}
