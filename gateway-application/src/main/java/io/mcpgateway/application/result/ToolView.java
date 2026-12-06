package io.mcpgateway.application.result;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** A tool as the admin API and MCP adapter see it. */
public record ToolView(
    String name,
    String description,
    Map<String, Object> inputSchema,
    boolean mutating,
    List<String> tags,
    String group,
    Set<String> requiredScopes) {

  public ToolView {
    inputSchema = inputSchema == null ? Map.of() : Map.copyOf(inputSchema);
    tags = tags == null ? List.of() : List.copyOf(tags);
    requiredScopes = requiredScopes == null ? Set.of() : Set.copyOf(requiredScopes);
  }
}
