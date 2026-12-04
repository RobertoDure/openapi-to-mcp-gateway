package io.mcpgateway.domain.policy;

import io.mcpgateway.domain.exception.DomainValidationException;

/** Configured caps for a shaped result. */
public record ShapingLimits(int maxBodyBytes, int maxErrorBodyBytes) {

  public ShapingLimits {
    if (maxBodyBytes <= 0 || maxErrorBodyBytes <= 0) {
      throw new DomainValidationException("Shaping limits must be positive");
    }
  }
}
