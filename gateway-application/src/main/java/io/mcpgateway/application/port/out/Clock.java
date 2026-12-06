package io.mcpgateway.application.port.out;

import java.time.Instant;

/** Time, injected so tests are deterministic. */
public interface Clock {

  Instant now();
}
