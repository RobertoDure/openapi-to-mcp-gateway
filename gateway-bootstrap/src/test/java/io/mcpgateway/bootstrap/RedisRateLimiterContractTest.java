package io.mcpgateway.bootstrap;

import io.mcpgateway.adapter.out.external.redis.RedisRateLimiter;
import io.mcpgateway.application.port.out.RateLimiter;
import java.time.Duration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** The Liskov gate for the production limiter. Skipped when Docker is unavailable. */
@Testcontainers(disabledWithoutDocker = true)
class RedisRateLimiterContractTest extends RateLimiterContract {

  @Container
  static final GenericContainer<?> REDIS =
      new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

  @Override
  protected RateLimiter limiter() {
    LettuceConnectionFactory factory =
        new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(6379));
    factory.afterPropertiesSet();
    return new RedisRateLimiter(
        new ReactiveStringRedisTemplate(factory), 2, 4, Duration.ofMinutes(1), false);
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
