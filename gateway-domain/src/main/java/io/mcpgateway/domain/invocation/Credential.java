package io.mcpgateway.domain.invocation;

import io.mcpgateway.domain.exception.DomainValidationException;

/** A credential resolved for a gateway. Secrets stay opaque to the core. */
public record Credential(CredentialKind kind, String parameterName, Secret secret) {

  public Credential {
    if (kind == null || secret == null) {
      throw new DomainValidationException("Credential requires a kind and secret");
    }
    if (parameterName == null || parameterName.isBlank()) {
      throw new DomainValidationException("Credential requires a parameter name");
    }
  }
}
