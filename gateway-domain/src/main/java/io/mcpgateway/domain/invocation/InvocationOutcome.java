package io.mcpgateway.domain.invocation;

/** The audited outcome of a tool call. */
public enum InvocationOutcome {
  SUCCESS,
  UPSTREAM_ERROR,
  UPSTREAM_UNAVAILABLE,
  SCOPE_DENIED,
  THROTTLED,
  INVALID_ARGUMENTS,
  NOT_FOUND
}
