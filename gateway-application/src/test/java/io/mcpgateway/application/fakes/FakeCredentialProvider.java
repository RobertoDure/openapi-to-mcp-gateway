package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.CredentialProvider;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.invocation.Credential;
import java.util.Optional;

/** Returns a configured credential, if any. */
public final class FakeCredentialProvider implements CredentialProvider {

  private Credential credential;

  public FakeCredentialProvider with(Credential credential) {
    this.credential = credential;
    return this;
  }

  @Override
  public Optional<Credential> resolve(GatewayId gatewayId) {
    return Optional.ofNullable(credential);
  }
}
