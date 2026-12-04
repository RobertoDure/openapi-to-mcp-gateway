package io.mcpgateway.domain.invocation;

/** Why a shaped body differs from the upstream body. */
public enum TruncationHint {
  NONE,
  MAX_BYTES,
  BINARY_BASE64
}
