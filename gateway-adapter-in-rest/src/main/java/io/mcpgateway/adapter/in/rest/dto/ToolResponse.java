package io.mcpgateway.adapter.in.rest.dto;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** One tool in the admin view. */
public record ToolResponse(
    String name,
    String description,
    Map<String, Object> inputSchema,
    boolean mutating,
    List<String> tags,
    String group,
    Set<String> requiredScopes) {}
