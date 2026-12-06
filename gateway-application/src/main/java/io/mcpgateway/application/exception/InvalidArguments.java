package io.mcpgateway.application.exception;

/** Tool arguments failed schema validation. */
public final class InvalidArguments extends ApplicationException {

  public InvalidArguments(String message) {
    super("invalid_arguments", message, 422);
  }
}
