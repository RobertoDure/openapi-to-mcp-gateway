package io.mcpgateway.application.exception;

/** The caller is authenticated but not authorized. */
public final class Forbidden extends ApplicationException {

  public Forbidden(String message) {
    super("forbidden", message, 403);
  }
}
