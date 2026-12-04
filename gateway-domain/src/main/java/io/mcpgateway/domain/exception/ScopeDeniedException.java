package io.mcpgateway.domain.exception;

/** The caller lacks a scope required by the operation. */
public final class ScopeDeniedException extends DomainException {

  public ScopeDeniedException(String toolName) {
    super("scope_denied", "Caller lacks the scope required for tool " + toolName);
  }
}
