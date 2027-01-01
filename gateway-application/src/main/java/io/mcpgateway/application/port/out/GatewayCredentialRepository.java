package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import java.time.Instant;
import java.util.Optional;

/** Persist and read the gateway-owned downstream credential. */
public interface GatewayCredentialRepository {

  Optional<Credential> find(GatewayId gatewayId);

  Optional<Metadata> metadata(GatewayId gatewayId);

  void save(GatewayId gatewayId, Credential credential, Instant at);

  void delete(GatewayId gatewayId);

  /** Metadata is safe to show in the admin console; the secret is intentionally absent. */
  record Metadata(CredentialKind kind, String parameterName, Instant storedAt) {}
}
