package io.mcpgateway.domain.exception;

/** A value object rejected its inputs. */
public final class DomainValidationException extends DomainException {

  public DomainValidationException(String message) {
    super("invalid_value", message);
  }
}
