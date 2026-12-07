package io.mcpgateway.adapter.in.mcp;

import io.mcpgateway.application.command.CallerIdentity;
import io.modelcontextprotocol.common.McpTransportContext;
import java.util.Optional;

/** The transport-context key under which the authenticated caller travels. */
public final class CallerContext {

  public static final String KEY = "io.mcpgateway.caller";

  /** Servlet request attribute under which an inbound adapter places the caller. */
  public static final String REQUEST_ATTRIBUTE = "io.mcpgateway.caller";

  private CallerContext() {}

  public static Optional<CallerIdentity> caller(McpTransportContext context) {
    if (context == null) {
      return Optional.empty();
    }
    Object value = context.get(KEY);
    return value instanceof CallerIdentity caller ? Optional.of(caller) : Optional.empty();
  }
}
