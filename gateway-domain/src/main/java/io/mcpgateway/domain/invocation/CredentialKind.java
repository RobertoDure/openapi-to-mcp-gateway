package io.mcpgateway.domain.invocation;

/** The credential mechanisms the gateway can inject upstream. */
public enum CredentialKind {
  BEARER,
  API_KEY_HEADER,
  API_KEY_QUERY,
  BASIC
}
