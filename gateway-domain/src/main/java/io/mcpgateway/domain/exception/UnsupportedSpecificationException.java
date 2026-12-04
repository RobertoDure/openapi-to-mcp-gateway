package io.mcpgateway.domain.exception;

/** The imported document is not a supported OpenAPI specification. */
public final class UnsupportedSpecificationException extends DomainException {

  public UnsupportedSpecificationException(String message) {
    super("unsupported_specification", message);
  }
}
