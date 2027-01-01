package io.mcpgateway.application.usecase;

import io.mcpgateway.application.exception.Conflict;
import io.mcpgateway.application.port.in.DeleteGatewayCredential;
import io.mcpgateway.application.port.out.CredentialProvider;
import io.mcpgateway.application.port.out.GatewayCredentialRepository;
import io.mcpgateway.domain.gateway.GatewayId;

/**
 * Deletes a database-stored credential; environment credentials remain managed by configuration.
 */
public final class DeleteGatewayCredentialService implements DeleteGatewayCredential {

  private final GatewayCredentialRepository credentials;
  private final CredentialProvider effective;

  public DeleteGatewayCredentialService(
      GatewayCredentialRepository credentials, CredentialProvider effective) {
    this.credentials = credentials;
    this.effective = effective;
  }

  @Override
  public void handle(GatewayId gatewayId) {
    if (credentials.metadata(gatewayId).isEmpty() && effective.resolve(gatewayId).isPresent()) {
      throw new Conflict(
          "This credential is supplied by environment configuration; configure a gateway override instead");
    }
    credentials.delete(gatewayId);
  }
}
