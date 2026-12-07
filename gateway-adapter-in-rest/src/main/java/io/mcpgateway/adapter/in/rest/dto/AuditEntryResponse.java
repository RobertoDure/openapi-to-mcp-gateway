package io.mcpgateway.adapter.in.rest.dto;

import java.time.Instant;
import java.util.UUID;

/** One audit row. */
public record AuditEntryResponse(
    UUID id,
    UUID tenantId,
    UUID agentId,
    UUID gatewayId,
    String toolName,
    Instant occurredAt,
    long latencyMillis,
    String outcome,
    String requestFingerprint) {}
