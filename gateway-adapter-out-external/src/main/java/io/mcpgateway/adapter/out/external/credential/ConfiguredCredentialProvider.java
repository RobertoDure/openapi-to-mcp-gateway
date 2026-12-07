package io.mcpgateway.adapter.out.external.credential;

import io.mcpgateway.application.port.out.CredentialProvider;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.invocation.Credential;
import java.util.Map;
import java.util.Optional;

/** Credentials configured outside the repository; the secret never appears in a file. */
public final class ConfiguredCredentialProvider implements CredentialProvider {

  private final Map<GatewayId, Credential> credentials;

  public ConfiguredCredentialProvider(Map<GatewayId, Credential> credentials) {
    this.credentials = Map.copyOf(credentials);
  }

  @Override
  public Optional<Credential> resolve(GatewayId gatewayId) {
    return Optional.ofNullable(credentials.get(gatewayId));
  }
}
