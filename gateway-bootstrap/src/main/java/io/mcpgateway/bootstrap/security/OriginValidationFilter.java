package io.mcpgateway.bootstrap.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.web.filter.OncePerRequestFilter;

/** Origin validation for the MCP transport, as the specification requires. */
public final class OriginValidationFilter extends OncePerRequestFilter {

  private final List<String> allowedOrigins;

  public OriginValidationFilter(List<String> allowedOrigins) {
    this.allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String origin = request.getHeader("Origin");
    if (origin == null || origin.isBlank() || allowedOrigins.isEmpty()) {
      chain.doFilter(request, response);
      return;
    }
    String sameOrigin =
        request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
    if (allowedOrigins.contains(origin)
        || allowedOrigins.contains("*")
        || origin.equals(sameOrigin)) {
      chain.doFilter(request, response);
      return;
    }
    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
    response.setContentType("application/problem+json");
    response
        .getWriter()
        .write(
            "{\"type\":\"https://openapi-mcp-gateway.dev/problems/origin_forbidden\","
                + "\"title\":\"Forbidden\",\"status\":403,"
                + "\"detail\":\"Origin is not allowed\"}");
  }
}
