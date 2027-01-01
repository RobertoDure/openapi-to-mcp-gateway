package io.mcpgateway.adapter.in.rest.dto;

import java.time.Instant;

/** Redacted credential metadata; the secret is never returned. */
public record GatewayCredentialResponse(
    boolean configured, String kind, String parameterName, String source, Instant storedAt) {}
