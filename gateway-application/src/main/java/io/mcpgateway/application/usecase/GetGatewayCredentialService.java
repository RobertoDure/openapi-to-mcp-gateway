package io.mcpgateway.application.usecase;

import io.mcpgateway.application.port.in.GetGatewayCredential;
import io.mcpgateway.application.port.out.CredentialProvider;
import io.mcpgateway.application.port.out.GatewayCredentialRepository;
import io.mcpgateway.application.result.GatewayCredentialView;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.invocation.Credential;
import java.util.Optional;

/** Reports whether a gateway has downstream authentication, without ever returning its secret. */
public final class GetGatewayCredentialService implements GetGatewayCredential {

  private final GatewayCredentialRepository stored;
  private final CredentialProvider effective;

  public GetGatewayCredentialService(
      GatewayCredentialRepository stored, CredentialProvider effective) {
    this.stored = stored;
    this.effective = effective;
  }

  @Override
  public GatewayCredentialView handle(GatewayId gatewayId) {
    Optional<GatewayCredentialRepository.Metadata> storedCredential = stored.metadata(gatewayId);
    if (storedCredential.isPresent()) {
      GatewayCredentialRepository.Metadata metadata = storedCredential.get();
      return new GatewayCredentialView(
          true, metadata.kind().name(), metadata.parameterName(), "database", metadata.storedAt());
    }
    Optional<Credential> configured = effective.resolve(gatewayId);
    if (configured.isPresent()) {
      Credential credential = configured.get();
      return new GatewayCredentialView(
          true, credential.kind().name(), credential.parameterName(), "configuration", null);
    }
    return new GatewayCredentialView(false, null, null, null, null);
  }
}
