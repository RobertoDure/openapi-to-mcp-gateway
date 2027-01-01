package io.mcpgateway.application.usecase;

import io.mcpgateway.application.command.UpdateGatewayCredentialCommand;
import io.mcpgateway.application.exception.InvalidArguments;
import io.mcpgateway.application.port.in.GetGatewayCredential;
import io.mcpgateway.application.port.in.UpdateGatewayCredential;
import io.mcpgateway.application.port.out.Clock;
import io.mcpgateway.application.port.out.CredentialProvider;
import io.mcpgateway.application.port.out.GatewayCredentialRepository;
import io.mcpgateway.application.result.GatewayCredentialView;
import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.Secret;
import java.util.Locale;
import java.util.Optional;

/** Stores a gateway-owned downstream credential, encrypting it in the persistence adapter. */
public final class UpdateGatewayCredentialService implements UpdateGatewayCredential {

  private final GatewayCredentialRepository credentials;
  private final CredentialProvider effective;
  private final GetGatewayCredential getCredential;
  private final Clock clock;

  public UpdateGatewayCredentialService(
      GatewayCredentialRepository credentials,
      CredentialProvider effective,
      GetGatewayCredential getCredential,
      Clock clock) {
    this.credentials = credentials;
    this.effective = effective;
    this.getCredential = getCredential;
    this.clock = clock;
  }

  @Override
  public GatewayCredentialView handle(UpdateGatewayCredentialCommand command) {
    CredentialKind kind = kind(command.kind());
    String parameterName = parameterName(kind, command.parameterName());
    if (command.parameterName() != null
        && !command.parameterName().isBlank()
        && (kind == CredentialKind.API_KEY_HEADER || kind == CredentialKind.API_KEY_QUERY)) {
      parameterName = command.parameterName().trim();
    }

    Secret secret;
    if (command.secret() != null && !command.secret().isBlank()) {
      secret = Secret.of(command.secret());
    } else {
      Optional<Credential> existing = credentials.find(command.gatewayId());
      if (existing.isEmpty()) {
        existing = effective.resolve(command.gatewayId());
      }
      if (existing.isEmpty()) {
        throw new InvalidArguments("A secret is required when no upstream credential exists");
      }
      secret = existing.get().secret();
    }

    credentials.save(command.gatewayId(), new Credential(kind, parameterName, secret), clock.now());
    return getCredential.handle(command.gatewayId());
  }

  private static CredentialKind kind(String value) {
    if (value == null || value.isBlank()) {
      throw new InvalidArguments("Authentication kind is required");
    }
    try {
      return CredentialKind.valueOf(value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new InvalidArguments("Unsupported authentication kind: " + value);
    }
  }

  private static String parameterName(CredentialKind kind, String requested) {
    return switch (kind) {
      case BEARER, BASIC -> "Authorization";
      case API_KEY_HEADER, API_KEY_QUERY -> {
        if (requested == null || requested.isBlank()) {
          throw new InvalidArguments("Parameter name is required for API key authentication");
        }
        yield requested.trim();
      }
    };
  }
}
