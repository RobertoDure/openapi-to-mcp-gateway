package io.mcpgateway.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.application.port.out.RateLimitDecision;
import io.mcpgateway.application.port.out.RateLimitKey;
import io.mcpgateway.application.port.out.RateLimiter;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.gateway.GatewayId;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** One contract, every implementation. The Liskov gate. */
abstract class RateLimiterContract {

  protected abstract RateLimiter limiter();

  protected abstract int capacity();

  protected abstract int refillPerSecond();

  @Test
  void admitsUpToCapacityThenDeniesWithARetryHint() {
    RateLimiter limiter = limiter();
    RateLimitKey key = key();
    for (int i = 0; i < capacity(); i++) {
      assertThat(limiter.tryAcquire(key).allowed()).isTrue();
    }
    RateLimitDecision denied = limiter.tryAcquire(key);
    assertThat(denied.allowed()).isFalse();
    assertThat(denied.retryAfterMillis()).isPositive();
  }

  @Test
  void bucketsAreIndependentPerCaller() {
    RateLimiter limiter = limiter();
    RateLimitKey first = key();
    RateLimitKey second = key();
    for (int i = 0; i < capacity(); i++) {
      assertThat(limiter.tryAcquire(first).allowed()).isTrue();
    }
    assertThat(limiter.tryAcquire(first).allowed()).isFalse();
    assertThat(limiter.tryAcquire(second).allowed()).isTrue();
  }

  @Test
  void refillsOverTime() throws Exception {
    RateLimiter limiter = limiter();
    RateLimitKey key = key();
    for (int i = 0; i < capacity(); i++) {
      limiter.tryAcquire(key);
    }
    assertThat(limiter.tryAcquire(key).allowed()).isFalse();
    Thread.sleep((long) Math.ceil(1000.0 / refillPerSecond()) + 100);
    assertThat(limiter.tryAcquire(key).allowed()).isTrue();
  }

  private static RateLimitKey key() {
    return new RateLimitKey(new GatewayId(UUID.randomUUID()), new AgentId(UUID.randomUUID()));
  }
}
