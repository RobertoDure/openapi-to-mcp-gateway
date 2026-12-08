package io.mcpgateway.bootstrap.security;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.adapter.in.mcp.CallerContext;
import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.fakes.InMemoryAgentRepository;
import io.mcpgateway.application.fakes.TestFixtures;
import io.mcpgateway.application.translation.Hashing;
import io.mcpgateway.bootstrap.config.GatewayProperties;
import io.mcpgateway.domain.agent.Agent;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.agent.Scopes;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AgentAuthenticationFilterTest {

  private final InMemoryAgentRepository agents = new InMemoryAgentRepository();
  private final Agent agent = provisioned();

  @Test
  void resolvesAGatewayKeyIntoACaller() throws Exception {
    GatewayProperties properties = securityEnabled(true);
    AgentAuthenticationFilter filter = new AgentAuthenticationFilter(agents, properties, null);
    String token = agent.id().value() + ".the-secret";
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("Authorization", "Bearer " + token);
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain chain = new MockFilterChain();

    filter.doFilter(request, response, chain);

    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(request.getAttribute(CallerContext.REQUEST_ATTRIBUTE))
        .isInstanceOfSatisfying(
            CallerIdentity.class,
            caller -> {
              assertThat(caller.agentId()).isEqualTo(agent.id());
              assertThat(caller.scopes().asSet()).containsExactly("pets:read");
            });
  }

  @Test
  void rejectsAMissingOrWrongKey() throws Exception {
    AgentAuthenticationFilter filter =
        new AgentAuthenticationFilter(agents, securityEnabled(true), null);

    MockHttpServletResponse missing = new MockHttpServletResponse();
    filter.doFilter(new MockHttpServletRequest(), missing, new MockFilterChain());
    assertThat(missing.getStatus()).isEqualTo(401);

    MockHttpServletRequest wrongRequest = new MockHttpServletRequest();
    wrongRequest.addHeader("Authorization", "Bearer " + agent.id().value() + ".wrong");
    MockHttpServletResponse wrong = new MockHttpServletResponse();
    filter.doFilter(wrongRequest, wrong, new MockFilterChain());
    assertThat(wrong.getStatus()).isEqualTo(401);
  }

  @Test
  void usesTheConfiguredDevCallerWhenSecurityIsOff() throws Exception {
    GatewayProperties properties = securityEnabled(false);
    properties.getDev().setTenantId(TestFixtures.TENANT.value().toString());
    properties.getDev().setAgentId(TestFixtures.AGENT.value().toString());
    properties.getDev().setScopes(List.of("pets:read"));

    CallerIdentity dev =
        new CallerIdentity(TestFixtures.AGENT, TestFixtures.TENANT, Scopes.of("pets:read"));
    AgentAuthenticationFilter filter = new AgentAuthenticationFilter(agents, properties, dev);
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();
    filter.doFilter(request, response, new MockFilterChain());

    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(request.getAttribute(CallerContext.REQUEST_ATTRIBUTE)).isEqualTo(dev);
  }

  private Agent provisioned() {
    Agent value =
        new Agent(
            new AgentId(java.util.UUID.randomUUID()),
            TestFixtures.TENANT,
            "assistant",
            Scopes.of("pets:read"),
            Hashing.sha256Hex("the-secret"),
            Instant.parse("2026-01-01T00:00:00Z"));
    agents.save(value);
    return value;
  }

  private static GatewayProperties securityEnabled(boolean enabled) {
    GatewayProperties properties = new GatewayProperties();
    properties.getSecurity().setEnabled(enabled);
    return properties;
  }
}
