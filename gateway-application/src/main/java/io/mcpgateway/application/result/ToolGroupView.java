package io.mcpgateway.application.result;

import java.util.List;

/** A grouped composite tool and the operations it contains. */
public record ToolGroupView(String name, String description, List<String> tools) {

  public ToolGroupView {
    tools = tools == null ? List.of() : List.copyOf(tools);
  }
}
