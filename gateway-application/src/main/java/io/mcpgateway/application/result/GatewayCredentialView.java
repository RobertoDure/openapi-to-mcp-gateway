package io.mcpgateway.application.result;

import java.time.Instant;

/** A safely redacted description of a gateway's upstream authentication. */
public record GatewayCredentialView(
    boolean configured, String kind, String parameterName, String source, Instant storedAt) {}
