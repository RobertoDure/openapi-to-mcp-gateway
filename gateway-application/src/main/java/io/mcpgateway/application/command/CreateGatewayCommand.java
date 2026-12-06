package io.mcpgateway.application.command;

import io.mcpgateway.domain.gateway.TenantId;

/** Create a gateway from a URL or an inline specification. Exactly one source is used. */
public record CreateGatewayCommand(
    String name, String specUrl, String specDocument, TenantId tenantId) {

  public CreateGatewayCommand {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("name is required");
    }
    if (tenantId == null) {
      throw new IllegalArgumentException("tenantId is required");
    }
    boolean hasUrl = specUrl != null && !specUrl.isBlank();
    boolean hasDocument = specDocument != null && !specDocument.isBlank();
    if (hasUrl == hasDocument) {
      throw new IllegalArgumentException("Provide exactly one of specUrl or specDocument");
    }
  }

  public boolean hasUrl() {
    return specUrl != null && !specUrl.isBlank();
  }
}
