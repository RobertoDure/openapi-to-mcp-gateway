package io.mcpgateway.adapter.in.rest.dto;

/** Set a gateway-owned credential. A blank secret preserves the currently resolved secret. */
public record UpdateGatewayCredentialRequest(String kind, String parameterName, String secret) {}
