package io.mcpgateway.application.result;

import java.util.List;

/** The exposed surface plus the budget that produced it. */
public record ToolListView(
    String mode,
    List<ToolView> tools,
    List<ToolGroupView> groups,
    boolean searchEnabled,
    int estimatedTokens) {

  public ToolListView {
    tools = tools == null ? List.of() : List.copyOf(tools);
    groups = groups == null ? List.of() : List.copyOf(groups);
  }
}
