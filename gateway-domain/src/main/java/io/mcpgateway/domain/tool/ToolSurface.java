package io.mcpgateway.domain.tool;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.List;

/** The complete surface a gateway exposes: flat tools, groups, and optional search. */
public record ToolSurface(
    ToolSurfaceMode mode,
    List<ToolDescriptor> tools,
    List<ToolGroup> groups,
    boolean searchEnabled) {

  public ToolSurface {
    if (mode == null) {
      throw new DomainValidationException("ToolSurface requires a mode");
    }
    tools = tools == null ? List.of() : List.copyOf(tools);
    groups = groups == null ? List.of() : List.copyOf(groups);
  }

  public static ToolSurface flat(List<ToolDescriptor> tools) {
    return new ToolSurface(ToolSurfaceMode.FLAT, tools, List.of(), false);
  }
}
