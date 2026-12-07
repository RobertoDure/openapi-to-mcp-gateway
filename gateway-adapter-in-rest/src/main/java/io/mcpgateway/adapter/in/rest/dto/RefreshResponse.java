package io.mcpgateway.adapter.in.rest.dto;

import java.util.List;
import java.util.UUID;

/** What changed on refresh. */
public record RefreshResponse(
    UUID gatewayId, String specHash, List<String> added, List<String> removed, int unchanged) {}
