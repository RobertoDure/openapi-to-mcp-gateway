package io.mcpgateway.adapter.in.rest.dto;

import java.util.Set;
import java.util.UUID;

/** Agent provisioning response. The key is shown exactly once. */
public record AgentResponse(UUID agentId, String name, String apiKey, Set<String> scopes) {}
