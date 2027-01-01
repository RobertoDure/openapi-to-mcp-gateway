package io.mcpgateway.bootstrap;

import io.mcpgateway.adapter.in.mcp.GatewayServerRegistry;
import io.mcpgateway.adapter.in.mcp.McpEndpoint;
import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.fakes.FakeCredentialProvider;
import io.mcpgateway.application.fakes.InMemoryAgentRepository;
import io.mcpgateway.application.fakes.InMemoryAuditRepository;
import io.mcpgateway.application.fakes.InMemoryGatewayCredentialRepository;
import io.mcpgateway.application.fakes.InMemoryGatewayRepository;
import io.mcpgateway.application.fakes.InMemoryOperationRepository;
import io.mcpgateway.application.fakes.TestFixtures;
import io.mcpgateway.application.port.in.CreateGateway;
import io.mcpgateway.application.port.in.DeleteGateway;
import io.mcpgateway.application.port.in.DeleteGatewayCredential;
import io.mcpgateway.application.port.in.GetGateway;
import io.mcpgateway.application.port.in.GetGatewayCredential;
import io.mcpgateway.application.port.in.InvokeTool;
import io.mcpgateway.application.port.in.ListGateways;
import io.mcpgateway.application.port.in.ListTools;
import io.mcpgateway.application.port.in.ProvisionAgent;
import io.mcpgateway.application.port.in.QueryAudit;
import io.mcpgateway.application.port.in.RefreshGateway;
import io.mcpgateway.application.port.in.UpdateGateway;
import io.mcpgateway.application.port.in.UpdateGatewayCredential;
import io.mcpgateway.application.port.out.AgentRepository;
import io.mcpgateway.application.port.out.AuditReader;
import io.mcpgateway.application.port.out.AuditWriter;
import io.mcpgateway.application.port.out.Clock;
import io.mcpgateway.application.port.out.CredentialProvider;
import io.mcpgateway.application.port.out.GatewayCredentialRepository;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.IdGenerator;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.application.port.out.RateLimitDecision;
import io.mcpgateway.application.port.out.RateLimiter;
import io.mcpgateway.application.port.out.SpecFetcher;
import io.mcpgateway.application.port.out.SpecParser;
import io.mcpgateway.application.port.out.UpstreamInvoker;
import io.mcpgateway.application.translation.ApiKeyHeaderCredentialInjector;
import io.mcpgateway.application.translation.ArgumentValidator;
import io.mcpgateway.application.translation.BasicCredentialInjector;
import io.mcpgateway.application.translation.BearerCredentialInjector;
import io.mcpgateway.application.translation.BudgetPlanner;
import io.mcpgateway.application.translation.CredentialInjectorRegistry;
import io.mcpgateway.application.translation.JsonSchemaWriter;
import io.mcpgateway.application.translation.OperationNormalizer;
import io.mcpgateway.application.translation.SchemaNormalizer;
import io.mcpgateway.application.translation.ToolSurfaceBuilder;
import io.mcpgateway.application.translation.UpstreamRequestFactory;
import io.mcpgateway.application.usecase.CreateGatewayService;
import io.mcpgateway.application.usecase.DeleteGatewayCredentialService;
import io.mcpgateway.application.usecase.DeleteGatewayService;
import io.mcpgateway.application.usecase.GetGatewayCredentialService;
import io.mcpgateway.application.usecase.GetGatewayService;
import io.mcpgateway.application.usecase.InvokeToolService;
import io.mcpgateway.application.usecase.ListGatewaysService;
import io.mcpgateway.application.usecase.ListToolsService;
import io.mcpgateway.application.usecase.ProvisionAgentService;
import io.mcpgateway.application.usecase.QueryAuditService;
import io.mcpgateway.application.usecase.RefreshGatewayService;
import io.mcpgateway.application.usecase.UpdateGatewayCredentialService;
import io.mcpgateway.application.usecase.UpdateGatewayService;
import io.mcpgateway.bootstrap.config.WebMvcConfig;
import io.mcpgateway.domain.agent.Scopes;
import io.mcpgateway.domain.invocation.UpstreamResponse;
import io.mcpgateway.domain.operation.SpecDocument;
import io.mcpgateway.domain.policy.MutatingMethodPolicy;
import io.mcpgateway.domain.policy.ResultShapingPolicy;
import io.mcpgateway.domain.policy.ScopePolicy;
import io.mcpgateway.domain.policy.ShapingLimits;
import io.mcpgateway.domain.policy.ToolNamePolicy;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

/** A Spring context for the MCP round-trip gate, wired entirely with in-memory fakes. */
@SpringBootConfiguration
@Profile("!smoke")
@Import(WebMvcConfig.class)
@ComponentScan(basePackages = "io.mcpgateway.adapter.in.rest")
@EnableAutoConfiguration(
    excludeName = {
      "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
      "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
      "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration",
      "org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration",
      "org.springframework.boot.data.redis.autoconfigure.DataRedisReactiveAutoConfiguration",
      "org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration",
      "org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration",
      "org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration",
      "org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration",
      "org.springframework.boot.security.autoconfigure.actuate.web.servlet.ManagementWebSecurityAutoConfiguration",
      "org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration"
    })
class TestMcpApplication {

  private final InMemoryGatewayRepository gateways = new InMemoryGatewayRepository();
  private final InMemoryGatewayCredentialRepository credentials =
      new InMemoryGatewayCredentialRepository();
  private final InMemoryOperationRepository operations = new InMemoryOperationRepository();
  private final InMemoryAgentRepository agents = new InMemoryAgentRepository();
  private final InMemoryAuditRepository audit = new InMemoryAuditRepository();
  private final Clock clock = () -> Instant.parse("2026-01-01T00:00:00Z");

  private final ToolSurfaceBuilder surfaceBuilder;

  TestMcpApplication() {
    JsonSchemaWriter writer = new JsonSchemaWriter();
    surfaceBuilder =
        new ToolSurfaceBuilder(
            new ToolNamePolicy(), new MutatingMethodPolicy(), writer, new BudgetPlanner(writer));
  }

  @Bean
  GatewayRepository gatewayRepository() {
    return gateways;
  }

  @Bean
  GatewayCredentialRepository gatewayCredentialRepository() {
    return credentials;
  }

  @Bean
  OperationRepository operationRepository() {
    return operations;
  }

  @Bean
  AgentRepository agentRepository() {
    return agents;
  }

  @Bean
  AuditWriter auditWriter() {
    return audit;
  }

  @Bean
  AuditReader auditReader() {
    return audit;
  }

  @Bean
  Clock clock() {
    return clock;
  }

  @Bean
  IdGenerator idGenerator() {
    return UUID::randomUUID;
  }

  @Bean
  SpecFetcher specFetcher() {
    return url -> new SpecDocument(url.getBytes(StandardCharsets.UTF_8), "application/json", url);
  }

  @Bean
  SpecParser specParser() {
    return document ->
        document.text().contains("weather") ? WeatherFixtures.weatherApi() : TestFixtures.petApi();
  }

  @Bean
  RateLimiter rateLimiter() {
    return key -> RateLimitDecision.allow(100);
  }

  @Bean
  CredentialProvider credentialProvider() {
    return new FakeCredentialProvider();
  }

  @Bean
  UpstreamInvoker upstreamInvoker() {
    return request ->
        new UpstreamResponse(
            200,
            Map.of("Content-Type", "application/json"),
            "{\"ok\":true}".getBytes(StandardCharsets.UTF_8),
            "application/json",
            2);
  }

  @Bean
  ScopePolicy scopePolicy() {
    return new ScopePolicy();
  }

  @Bean
  ToolSurfaceBuilder toolSurfaceBuilder() {
    return surfaceBuilder;
  }

  @Bean
  CreateGateway createGateway() {
    return new CreateGatewayService(
        gateways,
        operations,
        specFetcher(),
        specParser(),
        new OperationNormalizer(new SchemaNormalizer()),
        clock,
        idGenerator());
  }

  @Bean
  RefreshGateway refreshGateway() {
    return new RefreshGatewayService(
        gateways,
        operations,
        specFetcher(),
        specParser(),
        new OperationNormalizer(new SchemaNormalizer()),
        new ToolNamePolicy(),
        clock);
  }

  @Bean
  GetGateway getGateway() {
    return new GetGatewayService(gateways, operations);
  }

  @Bean
  ListGateways listGateways() {
    return new ListGatewaysService(gateways, operations);
  }

  @Bean
  DeleteGateway deleteGateway() {
    return new DeleteGatewayService(gateways, operations);
  }

  @Bean
  UpdateGateway updateGateway() {
    return new UpdateGatewayService(gateways, operations, clock);
  }

  @Bean
  GetGatewayCredential getGatewayCredential() {
    return new GetGatewayCredentialService(credentials, credentialProvider());
  }

  @Bean
  UpdateGatewayCredential updateGatewayCredential() {
    return new UpdateGatewayCredentialService(
        credentials, credentialProvider(), getGatewayCredential(), clock);
  }

  @Bean
  DeleteGatewayCredential deleteGatewayCredential() {
    return new DeleteGatewayCredentialService(credentials, credentialProvider());
  }

  @Bean
  ListTools listTools() {
    return new ListToolsService(gateways, operations, surfaceBuilder, 6000);
  }

  @Bean
  ProvisionAgent provisionAgent() {
    return new ProvisionAgentService(agents, clock, idGenerator());
  }

  @Bean
  QueryAudit queryAudit() {
    return new QueryAuditService(audit);
  }

  @Bean
  InvokeTool invokeTool() {
    return new InvokeToolService(
        gateways,
        operations,
        rateLimiter(),
        credentialProvider(),
        new CredentialInjectorRegistry(
            List.of(
                new BearerCredentialInjector(),
                new ApiKeyHeaderCredentialInjector(),
                new BasicCredentialInjector())),
        upstreamInvoker(),
        audit,
        clock,
        idGenerator(),
        surfaceBuilder,
        new ArgumentValidator(),
        new UpstreamRequestFactory(),
        new ResultShapingPolicy(),
        scopePolicy(),
        new MutatingMethodPolicy(),
        new ShapingLimits(65536, 8192),
        Duration.ofSeconds(5),
        6000,
        true);
  }

  @Bean
  GatewayServerRegistry gatewayServerRegistry(
      ListTools listTools, GetGateway getGateway, InvokeTool invokeTool, ScopePolicy scopePolicy) {
    return new GatewayServerRegistry(
        listTools,
        getGateway,
        invokeTool,
        scopePolicy,
        8,
        request ->
            new CallerIdentity(
                TestFixtures.AGENT,
                TestFixtures.TENANT,
                Scopes.of("pets:read", "pets:write", "weather:read", "admin")),
        "test-request-state-secret-32-bytes!".getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  @Bean
  McpEndpoint mcpEndpoint(GatewayServerRegistry registry) {
    return new McpEndpoint(registry);
  }

  @Bean
  RouterFunction<ServerResponse> mcpRouter(McpEndpoint endpoint) {
    return endpoint.routerFunction();
  }
}
