package io.mcpgateway.adapter.out.external.redis;

import io.mcpgateway.application.port.out.RateLimitDecision;
import io.mcpgateway.application.port.out.RateLimitKey;
import io.mcpgateway.application.port.out.RateLimiter;
import io.mcpgateway.domain.exception.DomainException;
import java.time.Duration;
import java.util.List;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

/**
 * Token bucket in Lua: one round trip, no races, explicit outage behaviour. Fails closed unless
 * constructed with {@code failOpen}.
 */
public final class RedisRateLimiter implements RateLimiter {

  private static final String SCRIPT =
      """
      local key = KEYS[1]
      local capacity = tonumber(ARGV[1])
      local refillPerMs = tonumber(ARGV[2])
      local now = tonumber(ARGV[3])
      local ttl = tonumber(ARGV[4])
      local data = redis.call('HMGET', key, 'tokens', 'ts')
      local tokens = tonumber(data[1])
      local ts = tonumber(data[2])
      if tokens == nil then tokens = capacity end
      if ts == nil then ts = now end
      tokens = math.min(capacity, tokens + math.max(0, now - ts) * refillPerMs)
      local allowed = 0
      local retry = 0
      if tokens >= 1 then
        tokens = tokens - 1
        allowed = 1
      else
        retry = math.ceil((1 - tokens) / refillPerMs)
      end
      redis.call('HMSET', key, 'tokens', tokens, 'ts', now)
      redis.call('PEXPIRE', key, ttl)
      return {allowed, math.floor(tokens), retry}
      """;

  private final ReactiveStringRedisTemplate redis;
  private final int capacity;
  private final double refillPerMillis;
  private final long ttlMillis;
  private final boolean failOpen;
  private final RedisScript<List> script;

  public RedisRateLimiter(
      ReactiveStringRedisTemplate redis,
      int capacity,
      int refillPerSecond,
      Duration ttl,
      boolean failOpen) {
    if (capacity < 1 || refillPerSecond < 1) {
      throw new IllegalArgumentException("Capacity and refill must be positive");
    }
    this.redis = redis;
    this.capacity = capacity;
    this.refillPerMillis = refillPerSecond / 1000.0;
    this.ttlMillis = ttl.toMillis();
    this.failOpen = failOpen;
    this.script = new DefaultRedisScript<>(SCRIPT, List.class);
  }

  @Override
  public RateLimitDecision tryAcquire(RateLimitKey key) {
    String redisKey = "rl:" + key.gatewayId().value() + ":" + key.agentId().value();
    try {
      List<?> result =
          redis
              .execute(
                  script,
                  List.of(redisKey),
                  String.valueOf(capacity),
                  String.valueOf(refillPerMillis),
                  String.valueOf(System.currentTimeMillis()),
                  String.valueOf(ttlMillis))
              .next()
              .block(Duration.ofSeconds(2));
      if (result == null || result.size() < 3) {
        return unavailable();
      }
      boolean allowed = ((Number) result.get(0)).longValue() == 1L;
      long remaining = ((Number) result.get(1)).longValue();
      long retry = ((Number) result.get(2)).longValue();
      return allowed ? RateLimitDecision.allow(remaining) : RateLimitDecision.deny(retry);
    } catch (RuntimeException e) {
      return unavailable();
    }
  }

  private RateLimitDecision unavailable() {
    if (failOpen) {
      return RateLimitDecision.allow(0);
    }
    throw new RateLimiterUnavailable();
  }

  /** Redis is unreachable and the deployment fails closed. */
  public static final class RateLimiterUnavailable extends DomainException {

    public RateLimiterUnavailable() {
      super("rate_limiter_unavailable", "Rate limiter store is unavailable");
    }
  }
}
