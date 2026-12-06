package io.mcpgateway.application.port.out;

import java.util.UUID;

/** Identity, injected so tests are deterministic. */
public interface IdGenerator {

  UUID newId();
}
