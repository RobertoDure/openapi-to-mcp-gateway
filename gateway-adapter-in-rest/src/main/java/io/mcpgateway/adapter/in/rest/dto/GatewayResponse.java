package io.mcpgateway.adapter.in.rest.dto;

import java.time.Instant;
import java.util.UUID;

/** Admin representation of a gateway. */
public record GatewayResponse(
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
