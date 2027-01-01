package io.mcpgateway.domain.exception;

/** Stored downstream credentials cannot be read or written until a credential key is configured. */
public final class CredentialEncryptionUnavailableException extends DomainException {

  public CredentialEncryptionUnavailableException() {
    super(
        "credential_encryption_unavailable",
        "Stored credentials require GATEWAY_CREDENTIAL_KEY to be configured");
  }
}
