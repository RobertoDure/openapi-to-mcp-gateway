package io.mcpgateway.application.port.in;

import io.mcpgateway.application.command.InvokeToolCommand;
import io.mcpgateway.application.result.ToolResult;

/** Invoke one tool as an authenticated agent. */
public interface InvokeTool {

  ToolResult handle(InvokeToolCommand input);
}
