package io.mcpgateway.adapter.in.rest.dto;

import java.util.List;

/** A grouped composite tool and its members. */
public record ToolGroupResponse(String name, String description, List<String> tools) {}
