package io.mcpgateway.adapter.out.external.time;

import io.mcpgateway.application.port.out.Clock;
import java.time.Instant;

/** The system clock, behind the port. */
public final class SystemClock implements Clock {

  @Override
  public Instant now() {
    return Instant.now();
  }
}
