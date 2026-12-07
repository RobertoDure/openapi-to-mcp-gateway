package io.mcpgateway.adapter.in.rest.dto;

import java.util.List;

/** The exposed surface and its budget. */
public record ToolListResponse(
    String mode,
    List<ToolResponse> tools,
    List<ToolGroupResponse> groups,
    boolean searchEnabled,
    int estimatedTokens) {}
