package io.mcpgateway.application.port.out;

/** Admit or reject a call. Every implementation must satisfy the same contract. */
public interface RateLimiter {

  RateLimitDecision tryAcquire(RateLimitKey key);
}
