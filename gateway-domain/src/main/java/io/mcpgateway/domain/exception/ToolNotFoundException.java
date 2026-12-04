package io.mcpgateway.domain.exception;

/** The requested tool does not exist on the gateway. */
public final class ToolNotFoundException extends DomainException {

  public ToolNotFoundException(String toolName) {
    super("tool_not_found", "Unknown tool: " + toolName);
  }
}
