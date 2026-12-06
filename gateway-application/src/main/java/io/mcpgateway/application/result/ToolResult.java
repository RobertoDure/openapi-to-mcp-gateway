package io.mcpgateway.application.result;

/** The outcome of an invocation, in plain types the MCP adapter can map. */
public record ToolResult(
    String toolName,
    boolean error,
    int status,
    String contentType,
    String text,
    int originalByteLength,
    boolean truncated,
    String truncationHint,
    long latencyMillis) {

  public ToolResult {
    if (toolName == null || contentType == null || text == null || truncationHint == null) {
      throw new IllegalArgumentException("ToolResult is missing required fields");
    }
  }
}
