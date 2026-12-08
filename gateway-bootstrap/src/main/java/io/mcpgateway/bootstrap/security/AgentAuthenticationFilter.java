package io.mcpgateway.bootstrap.security;

import io.mcpgateway.adapter.in.mcp.CallerContext;
import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.port.out.AgentRepository;
import io.mcpgateway.application.translation.Hashing;
import io.mcpgateway.bootstrap.config.GatewayProperties;
import io.mcpgateway.domain.agent.Agent;
import io.mcpgateway.domain.agent.AgentId;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;
import java.util.UUID;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Resolves the MCP caller from an opaque agent key ({@code agentId.key}). The inbound token stays
 * here; it never travels to an upstream API.
 */
public final class AgentAuthenticationFilter extends OncePerRequestFilter {

  private final AgentRepository agents;
  private final boolean securityEnabled;
  private final CallerIdentity devCaller;

  public AgentAuthenticationFilter(
      AgentRepository agents, GatewayProperties properties, CallerIdentity devCaller) {
    this.agents = agents;
    this.securityEnabled = properties.getSecurity().isEnabled();
    this.devCaller = devCaller;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    Optional<CallerIdentity> caller =
        securityEnabled ? fromBearer(request) : Optional.ofNullable(devCaller);
    if (caller.isEmpty()) {
      unauthorized(response);
      return;
    }
    request.setAttribute(CallerContext.REQUEST_ATTRIBUTE, caller.get());
    chain.doFilter(request, response);
  }

  private Optional<CallerIdentity> fromBearer(HttpServletRequest request) {
    String header = request.getHeader("Authorization");
    if (header == null || !header.startsWith("Bearer ")) {
      return Optional.empty();
    }
    String token = header.substring("Bearer ".length()).trim();
    int separator = token.indexOf('.');
    if (separator <= 0 || separator == token.length() - 1) {
      return Optional.empty();
    }
    try {
      AgentId agentId = AgentId.of(UUID.fromString(token.substring(0, separator)));
      String presented = token.substring(separator + 1);
      Optional<Agent> agent = agents.findById(agentId);
      if (agent.isEmpty() || !hashMatches(presented, agent.get().apiKeyHash())) {
        return Optional.empty();
      }
      Agent found = agent.get();
      return Optional.of(new CallerIdentity(found.id(), found.tenantId(), found.scopes()));
    } catch (RuntimeException e) {
      return Optional.empty();
    }
  }

  private static boolean hashMatches(String presented, String storedHash) {
    byte[] actual = Hashing.sha256Hex(presented).getBytes(StandardCharsets.UTF_8);
    byte[] expected = storedHash.getBytes(StandardCharsets.UTF_8);
    return MessageDigest.isEqual(actual, expected);
  }

  private static void unauthorized(HttpServletResponse response) throws IOException {
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.setContentType("application/problem+json");
    response
        .getWriter()
        .write(
            "{\"type\":\"https://openapi-mcp-gateway.dev/problems/unauthorized\","
                + "\"title\":\"Unauthorized\",\"status\":401,"
                + "\"detail\":\"A valid agent bearer token is required\"}");
  }
}
