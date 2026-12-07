package io.mcpgateway.adapter.in.rest;

import io.mcpgateway.domain.gateway.TenantId;

/** Resolves the tenant from the inbound request. A security filter may replace this. */
final class Tenants {

  private Tenants() {}

  static TenantId resolve(String header) {
    if (header == null || header.isBlank()) {
      throw new IllegalArgumentException("X-Tenant-Id is required");
    }
    return TenantId.of(header);
  }
}
