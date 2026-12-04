package io.mcpgateway.domain.tool;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.List;

/** A composite tool grouping operations by tag when the flat surface exceeds budget. */
public record ToolGroup(String name, String description, List<ToolDescriptor> tools) {

  public ToolGroup {
    if (name == null || name.isBlank()) {
      throw new DomainValidationException("ToolGroup name must not be blank");
    }
    tools = tools == null ? List.of() : List.copyOf(tools);
  }
}
