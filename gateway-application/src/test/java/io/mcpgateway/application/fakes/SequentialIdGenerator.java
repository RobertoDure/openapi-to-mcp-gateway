package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.IdGenerator;
import java.util.UUID;

/** Deterministic UUIDs, so assertions can name them. */
public final class SequentialIdGenerator implements IdGenerator {

  private long counter;

  @Override
  public UUID newId() {
    counter++;
    return new UUID(0L, counter);
  }

  public long count() {
    return counter;
  }
}
