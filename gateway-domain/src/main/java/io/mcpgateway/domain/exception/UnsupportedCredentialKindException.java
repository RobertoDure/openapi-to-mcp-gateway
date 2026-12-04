package io.mcpgateway.domain.exception;

/** No credential injector supports the requested kind. */
public final class UnsupportedCredentialKindException extends DomainException {

  public UnsupportedCredentialKindException(String kind) {
    super("unsupported_credential_kind", "No credential injector supports kind " + kind);
  }
}
