package io.mcpgateway.application.result;

import java.time.Instant;
import java.util.UUID;

/** Admin-facing gateway representation. Plain types only. */
public record GatewayView(
    UUID gatewayId,
    UUID tenantId,
    String name,
    String specUrl,
    String baseUrl,
    String status,
    String specHash,
    int toolCount,
    Instant createdAt,
    Instant updatedAt) {}
