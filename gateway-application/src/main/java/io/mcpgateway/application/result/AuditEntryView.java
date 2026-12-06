package io.mcpgateway.application.result;

import java.time.Instant;
import java.util.UUID;

/** One audit row, with a fingerprint rather than arguments. */
public record AuditEntryView(
    UUID id,
    UUID tenantId,
    UUID agentId,
    UUID gatewayId,
    String toolName,
    Instant occurredAt,
    long latencyMillis,
    String outcome,
    String requestFingerprint) {}
