package io.mcpgateway.application.port.out;

import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.invocation.Credential;
import java.util.Optional;

/** Resolve the upstream credential configured for a gateway. */
public interface CredentialProvider {

  Optional<Credential> resolve(GatewayId gatewayId);
}
