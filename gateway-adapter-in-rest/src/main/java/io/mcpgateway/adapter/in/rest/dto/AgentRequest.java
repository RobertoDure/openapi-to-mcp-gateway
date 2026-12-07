package io.mcpgateway.adapter.in.rest.dto;

import java.util.Set;

/** Request body for POST /api/v1/agents. */
public record AgentRequest(String name, Set<String> scopes) {}
