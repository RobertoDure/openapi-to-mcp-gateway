package io.mcpgateway.bootstrap;

import io.mcpgateway.application.port.out.RateLimiter;

class InMemoryRateLimiterContractTest extends RateLimiterContract {

  private final InMemoryTokenBucketRateLimiter limiter = new InMemoryTokenBucketRateLimiter(2, 4);

  @Override
  protected RateLimiter limiter() {
    return limiter;
  }

  @Override
  protected int capacity() {
    return 2;
  }

  @Override
  protected int refillPerSecond() {
    return 4;
  }
}
