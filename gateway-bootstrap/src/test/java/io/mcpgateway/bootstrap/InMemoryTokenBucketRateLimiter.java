package io.mcpgateway.bootstrap;

import io.mcpgateway.application.port.out.RateLimitDecision;
import io.mcpgateway.application.port.out.RateLimitKey;
import io.mcpgateway.application.port.out.RateLimiter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The test-scope implementation; production uses Redis. Same contract. */
public final class InMemoryTokenBucketRateLimiter implements RateLimiter {

  private static final class Bucket {
    double tokens;
    long lastRefillNanos;

    Bucket(double tokens, long now) {
      this.tokens = tokens;
      this.lastRefillNanos = now;
    }
  }

  private final int capacity;
  private final double refillPerNano;
  private final Map<RateLimitKey, Bucket> buckets = new ConcurrentHashMap<>();

  public InMemoryTokenBucketRateLimiter(int capacity, int refillPerSecond) {
    if (capacity < 1 || refillPerSecond < 1) {
      throw new IllegalArgumentException("Capacity and refill must be positive");
    }
    this.capacity = capacity;
    this.refillPerNano = refillPerSecond / 1_000_000_000.0;
  }

  @Override
  public synchronized RateLimitDecision tryAcquire(RateLimitKey key) {
    long now = System.nanoTime();
    Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(capacity, now));
    double refill = Math.max(0, now - bucket.lastRefillNanos) * refillPerNano;
    bucket.tokens = Math.min(capacity, bucket.tokens + refill);
    bucket.lastRefillNanos = now;
    if (bucket.tokens >= 1) {
      bucket.tokens -= 1;
      return RateLimitDecision.allow((long) Math.floor(bucket.tokens));
    }
    long retryMillis = (long) Math.ceil((1 - bucket.tokens) / refillPerNano / 1_000_000.0);
    return RateLimitDecision.deny(Math.max(1, retryMillis));
  }
}
