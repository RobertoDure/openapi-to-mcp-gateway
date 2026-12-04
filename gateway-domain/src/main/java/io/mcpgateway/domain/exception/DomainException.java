package io.mcpgateway.domain.exception;

/**
 * Root of every failure the domain knows how to describe. Adapters translate this into their own
 * error shape; nothing framework-shaped crosses this boundary.
 */
public class DomainException extends RuntimeException {

  private final String code;

  public DomainException(String code, String message) {
    super(message);
    this.code = code;
  }

  public DomainException(String code, String message, Throwable cause) {
    super(message, cause);
    this.code = code;
  }

  public String code() {
    return code;
  }
}
