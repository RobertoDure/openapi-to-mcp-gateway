package io.mcpgateway.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.command.CreateGatewayCommand;
import io.mcpgateway.application.command.InvokeToolCommand;
import io.mcpgateway.application.fakes.FakeCredentialProvider;
import io.mcpgateway.application.fakes.FakeRateLimiter;
import io.mcpgateway.application.fakes.FakeSpecFetcher;
import io.mcpgateway.application.fakes.FakeSpecParser;
import io.mcpgateway.application.fakes.FixedClock;
import io.mcpgateway.application.fakes.InMemoryAuditRepository;
import io.mcpgateway.application.fakes.InMemoryGatewayRepository;
import io.mcpgateway.application.fakes.InMemoryOperationRepository;
import io.mcpgateway.application.fakes.RecordingUpstreamInvoker;
import io.mcpgateway.application.fakes.SequentialIdGenerator;
import io.mcpgateway.application.fakes.TestFixtures;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.application.result.ToolListView;
import io.mcpgateway.application.result.ToolResult;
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
import io.mcpgateway.domain.exception.RateLimitedException;
import io.mcpgateway.domain.exception.ScopeDeniedException;
import io.mcpgateway.domain.exception.ToolNotFoundException;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.InvocationOutcome;
import io.mcpgateway.domain.invocation.Secret;
import io.mcpgateway.domain.invocation.UpstreamResponse;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** CreateGateway and InvokeTool run end to end in memory, with no Spring context. */
class CreateAndInvokeInMemoryTest {

  private InMemoryGatewayRepository gateways;
  private InMemoryOperationRepository operations;
  private InMemoryAuditRepository audit;
  private FakeRateLimiter rateLimiter;
  private RecordingUpstreamInvoker upstream;
  private FakeCredentialProvider credentials;
  private FixedClock clock;
  private CreateGatewayService createGateway;
  private ListToolsService listTools;
  private InvokeToolService invokeTool;

  @BeforeEach
  void setUp() {
    gateways = new InMemoryGatewayRepository();
    operations = new InMemoryOperationRepository();
    audit = new InMemoryAuditRepository();
    rateLimiter = new FakeRateLimiter();
    upstream = new RecordingUpstreamInvoker();
    credentials = new FakeCredentialProvider();
    clock = new FixedClock(Instant.parse("2026-01-01T00:00:00Z"));
    SequentialIdGenerator ids = new SequentialIdGenerator();

    SchemaNormalizer normalizer = new SchemaNormalizer();
    OperationNormalizer operationNormalizer = new OperationNormalizer(normalizer);
    FakeSpecParser parser = new FakeSpecParser(TestFixtures.petApi());
    FakeSpecFetcher fetcher = new FakeSpecFetcher("{}");

    JsonSchemaWriter writer = new JsonSchemaWriter();
    BudgetPlanner budgetPlanner = new BudgetPlanner(writer);
    ToolSurfaceBuilder surfaceBuilder =
        new ToolSurfaceBuilder(
            new ToolNamePolicy(), new MutatingMethodPolicy(), writer, budgetPlanner);
    CredentialInjectorRegistry injectors =
        new CredentialInjectorRegistry(
            List.of(
                new BearerCredentialInjector(),
                new ApiKeyHeaderCredentialInjector(),
                new BasicCredentialInjector()));

    createGateway =
        new CreateGatewayService(
            gateways, operations, fetcher, parser, operationNormalizer, clock, ids);
    listTools = new ListToolsService(gateways, operations, surfaceBuilder, 6000);
    invokeTool =
        new InvokeToolService(
            gateways,
            operations,
            rateLimiter,
            credentials,
            injectors,
            upstream,
            audit,
            clock,
            ids,
            surfaceBuilder,
            new ArgumentValidator(),
            new UpstreamRequestFactory(),
            new ResultShapingPolicy(),
            new ScopePolicy(),
            new MutatingMethodPolicy(),
            new ShapingLimits(4096, 1024),
            Duration.ofSeconds(5),
            6000,
            true);
  }

  @Test
  void createsAGatewayAndDerivesToolsWithoutSpring() {
    GatewayView view =
        createGateway.handle(
            new CreateGatewayCommand(
                "petstore", "https://spec.example.test/openapi.json", null, TestFixtures.TENANT));

    assertThat(view.name()).isEqualTo("petstore");
    assertThat(view.status()).isEqualTo("READY");
    assertThat(view.toolCount()).isEqualTo(3);
    assertThat(view.specHash()).matches("[0-9a-f]{64}");
    assertThat(gateways.size()).isOne();

    ToolListView tools =
        listTools.handle(io.mcpgateway.domain.gateway.GatewayId.of(view.gatewayId()));
    assertThat(tools.mode()).isEqualTo("FLAT");
    assertThat(tools.tools())
        .extracting(tool -> tool.name())
        .containsExactlyInAnyOrder("getPet", "listPets", "createPet");
    assertThat(tools.tools())
        .filteredOn(tool -> tool.name().equals("getPet"))
        .first()
        .satisfies(
            tool -> {
              assertThat(tool.inputSchema()).containsEntry("type", "object");
              assertThat(tool.inputSchema().toString()).contains("petId");
              assertThat(tool.requiredScopes()).containsExactly("pets:read");
              assertThat(tool.mutating()).isFalse();
            });
  }

  @Test
  void invokesUpstreamThroughPortsAndWritesAnAuditFingerprint() {
    Gateway gateway = createAndGet("petstore");
    ToolResult result =
        invokeTool.handle(
            command(gateway, "getPet", Map.of("petId", "42"), TestFixtures.scopes("pets:read")));

    assertThat(result.error()).isFalse();
    assertThat(result.status()).isEqualTo(200);
    assertThat(upstream.lastRequest().url()).isEqualTo("https://api.example.test/v1/pets/42");
    assertThat(upstream.lastRequest().method()).isEqualTo("GET");
    assertThat(upstream.lastRequest().headers()).doesNotContainKey("Authorization");

    assertThat(audit.entries()).hasSize(1);
    assertThat(audit.entries().get(0).outcome()).isEqualTo(InvocationOutcome.SUCCESS);
    assertThat(audit.entries().get(0).requestFingerprint()).matches("[0-9a-f]{64}");
    assertThat(audit.entries().get(0).requestFingerprint()).doesNotContain("42");
  }

  @Test
  void createsJsonBodiesFromArguments() {
    Gateway gateway = createAndGet("petstore");
    invokeTool.handle(
        command(gateway, "createPet", Map.of("name", "Rex"), TestFixtures.scopes("pets:write")));

    assertThat(upstream.lastRequest().method()).isEqualTo("POST");
    assertThat(upstream.lastRequest().url()).isEqualTo("https://api.example.test/v1/pets");
    assertThat(new String(upstream.lastRequest().body(), StandardCharsets.UTF_8))
        .isEqualTo("{\"name\":\"Rex\"}");
    assertThat(upstream.lastRequest().headers()).containsEntry("Content-Type", "application/json");
  }

  @Test
  void missingScopeIsRejectedBeforeUpstream() {
    Gateway gateway = createAndGet("petstore");
    assertThatThrownBy(
            () ->
                invokeTool.handle(
                    command(gateway, "getPet", Map.of("petId", "42"), TestFixtures.scopes())))
        .isInstanceOf(ScopeDeniedException.class);
    assertThat(upstream.requests()).isEmpty();
    assertThat(audit.entries())
        .extracting(entry -> entry.outcome())
        .containsExactly(InvocationOutcome.SCOPE_DENIED);
  }

  @Test
  void rateLimiterDenialIsATypedRejection() {
    Gateway gateway = createAndGet("petstore");
    rateLimiter.denyAll();

    assertThatThrownBy(
            () ->
                invokeTool.handle(
                    command(
                        gateway,
                        "getPet",
                        Map.of("petId", "42"),
                        TestFixtures.scopes("pets:read"))))
        .isInstanceOfSatisfying(
            RateLimitedException.class,
            exception -> assertThat(exception.retryAfterMillis()).isEqualTo(250));
    assertThat(upstream.requests()).isEmpty();
    assertThat(audit.entries())
        .extracting(entry -> entry.outcome())
        .containsExactly(InvocationOutcome.THROTTLED);
  }

  @Test
  void unknownToolIsATypedNotFound() {
    Gateway gateway = createAndGet("petstore");
    assertThatThrownBy(
            () ->
                invokeTool.handle(
                    command(gateway, "nope", Map.of(), TestFixtures.scopes("pets:read"))))
        .isInstanceOf(ToolNotFoundException.class);
  }

  @Test
  void upstreamErrorsBecomeErrorResults() {
    Gateway gateway = createAndGet("petstore");
    upstream.respondWith(
        new UpstreamResponse(
            500, Map.of(), "boom".getBytes(StandardCharsets.UTF_8), "text/plain", 1));
    ToolResult result =
        invokeTool.handle(
            command(gateway, "getPet", Map.of("petId", "42"), TestFixtures.scopes("pets:read")));
    assertThat(result.error()).isTrue();
    assertThat(result.status()).isEqualTo(500);
    assertThat(result.text()).isEqualTo("boom");
    assertThat(audit.entries().get(0).outcome()).isEqualTo(InvocationOutcome.UPSTREAM_ERROR);
  }

  @Test
  void theGatewayOwnCredentialIsInjectedNeverTheCallerToken() {
    Gateway gateway = createAndGet("petstore");
    credentials.with(
        new Credential(CredentialKind.BEARER, "Authorization", Secret.of("upstream-secret")));

    invokeTool.handle(
        command(gateway, "getPet", Map.of("petId", "42"), TestFixtures.scopes("pets:read")));

    assertThat(upstream.lastRequest().headers())
        .containsEntry("Authorization", "Bearer upstream-secret");
  }

  @Test
  void invalidArgumentsAreRejectedBeforeUpstream() {
    Gateway gateway = createAndGet("petstore");
    assertThatThrownBy(
            () ->
                invokeTool.handle(
                    command(gateway, "getPet", Map.of(), TestFixtures.scopes("pets:read"))))
        .hasMessageContaining("petId");
    assertThat(upstream.requests()).isEmpty();
  }

  @Test
  void searchFindsGroupedOperations() {
    FakeSpecParser parser = new FakeSpecParser(TestFixtures.syntheticApi(400));
    CreateGatewayService creator =
        new CreateGatewayService(
            gateways,
            operations,
            new FakeSpecFetcher("{}"),
            parser,
            new OperationNormalizer(new SchemaNormalizer()),
            clock,
            new SequentialIdGenerator());
    GatewayView view =
        creator.handle(new CreateGatewayCommand("big", null, "{}", TestFixtures.TENANT));

    JsonSchemaWriter writer = new JsonSchemaWriter();
    ToolSurfaceBuilder surfaceBuilder =
        new ToolSurfaceBuilder(
            new ToolNamePolicy(), new MutatingMethodPolicy(), writer, new BudgetPlanner(writer));
    ToolListView tools =
        new ListToolsService(gateways, operations, surfaceBuilder, 6000)
            .handle(io.mcpgateway.domain.gateway.GatewayId.of(view.gatewayId()));

    assertThat(tools.mode()).isEqualTo("GROUPED");
    assertThat(tools.searchEnabled()).isTrue();
    assertThat(tools.tools()).extracting(tool -> tool.name()).contains("search_operations");
    assertThat(tools.groups()).hasSize(4);
  }

  private Gateway createAndGet(String name) {
    GatewayView view =
        createGateway.handle(
            new CreateGatewayCommand(
                name, "https://spec.example.test/openapi.json", null, TestFixtures.TENANT));
    return gateways
        .findById(io.mcpgateway.domain.gateway.GatewayId.of(view.gatewayId()))
        .orElseThrow();
  }

  private InvokeToolCommand command(
      Gateway gateway,
      String tool,
      Map<String, Object> arguments,
      io.mcpgateway.domain.agent.Scopes scopes) {
    return new InvokeToolCommand(
        gateway.id(),
        tool,
        arguments,
        new CallerIdentity(TestFixtures.AGENT, TestFixtures.TENANT, scopes));
  }
}
