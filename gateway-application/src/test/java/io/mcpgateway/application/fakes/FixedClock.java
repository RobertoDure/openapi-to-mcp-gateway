package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.Clock;
import java.time.Instant;

/** Deterministic clock, advanced by the test. */
public final class FixedClock implements Clock {

  private Instant instant;

  public FixedClock(Instant instant) {
    this.instant = instant;
  }

  @Override
  public Instant now() {
    return instant;
  }

  public void advanceMillis(long millis) {
    instant = instant.plusMillis(millis);
  }
}
