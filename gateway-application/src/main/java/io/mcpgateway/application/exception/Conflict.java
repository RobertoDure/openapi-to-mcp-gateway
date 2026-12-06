package io.mcpgateway.application.exception;

/** The request conflicts with current state. */
public final class Conflict extends ApplicationException {

  public Conflict(String message) {
    super("conflict", message, 409);
  }
}
