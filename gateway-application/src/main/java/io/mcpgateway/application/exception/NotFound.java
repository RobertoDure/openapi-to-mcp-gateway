package io.mcpgateway.application.exception;

/** The addressed resource does not exist for this tenant. */
public final class NotFound extends ApplicationException {

  public NotFound(String what, Object id) {
    super("not_found", what + " not found: " + id, 404);
  }
}
