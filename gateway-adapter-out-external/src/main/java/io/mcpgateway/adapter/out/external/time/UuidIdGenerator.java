package io.mcpgateway.adapter.out.external.time;

import io.mcpgateway.application.port.out.IdGenerator;
import java.util.UUID;

/** Random UUIDs, behind the port. */
public final class UuidIdGenerator implements IdGenerator {

  @Override
  public UUID newId() {
    return UUID.randomUUID();
  }
}
