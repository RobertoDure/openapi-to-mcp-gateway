package io.mcpgateway.application.usecase;

import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.command.InvokeToolCommand;
import io.mcpgateway.application.exception.Forbidden;
import io.mcpgateway.application.exception.InvalidArguments;
import io.mcpgateway.application.exception.NotFound;
import io.mcpgateway.application.port.in.InvokeTool;
import io.mcpgateway.application.port.out.AuditWriter;
import io.mcpgateway.application.port.out.Clock;
import io.mcpgateway.application.port.out.CredentialProvider;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.IdGenerator;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.application.port.out.RateLimitDecision;
import io.mcpgateway.application.port.out.RateLimitKey;
import io.mcpgateway.application.port.out.RateLimiter;
import io.mcpgateway.application.port.out.UpstreamInvoker;
import io.mcpgateway.application.result.ToolResult;
import io.mcpgateway.application.translation.ArgumentValidator;
import io.mcpgateway.application.translation.CredentialInjectorRegistry;
import io.mcpgateway.application.translation.JsonWriter;
import io.mcpgateway.application.translation.SurfacePlan;
import io.mcpgateway.application.translation.ToolSurfaceBuilder;
import io.mcpgateway.application.translation.UpstreamRequestFactory;
import io.mcpgateway.domain.audit.AuditEntry;
import io.mcpgateway.domain.audit.InvocationFingerprint;
import io.mcpgateway.domain.exception.DomainException;
import io.mcpgateway.domain.exception.RateLimitedException;
import io.mcpgateway.domain.exception.ScopeDeniedException;
import io.mcpgateway.domain.exception.ToolNotFoundException;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.invocation.InvocationOutcome;
import io.mcpgateway.domain.invocation.ShapedContent;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import io.mcpgateway.domain.invocation.UpstreamResponse;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.policy.MutatingMethodPolicy;
import io.mcpgateway.domain.policy.ResultShapingPolicy;
import io.mcpgateway.domain.policy.ScopePolicy;
import io.mcpgateway.domain.policy.ShapingLimits;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Orchestration only: load, authorize, throttle, validate, invoke, shape, audit. Every mechanism is
 * a port; this class contains no HTTP, SQL, Redis, or crypto.
 */
public final class InvokeToolService implements InvokeTool {

  private final GatewayRepository gateways;
  private final OperationRepository operations;
  private final RateLimiter rateLimiter;
  private final CredentialProvider credentials;
  private final CredentialInjectorRegistry injectors;
  private final UpstreamInvoker upstream;
  private final AuditWriter audit;
  private final Clock clock;
  private final IdGenerator ids;
  private final ToolSurfaceBuilder surfaceBuilder;
  private final ArgumentValidator argumentValidator;
  private final UpstreamRequestFactory requestFactory;
  private final ResultShapingPolicy shapingPolicy;
  private final ScopePolicy scopePolicy;
  private final MutatingMethodPolicy mutatingPolicy;
  private final ShapingLimits shapingLimits;
  private final Duration upstreamTimeout;
  private final int tokenThreshold;
  private final boolean allowMutating;

  public InvokeToolService(
      GatewayRepository gateways,
      OperationRepository operations,
      RateLimiter rateLimiter,
      CredentialProvider credentials,
      CredentialInjectorRegistry injectors,
      UpstreamInvoker upstream,
      AuditWriter audit,
      Clock clock,
      IdGenerator ids,
      ToolSurfaceBuilder surfaceBuilder,
      ArgumentValidator argumentValidator,
      UpstreamRequestFactory requestFactory,
      ResultShapingPolicy shapingPolicy,
      ScopePolicy scopePolicy,
      MutatingMethodPolicy mutatingPolicy,
      ShapingLimits shapingLimits,
      Duration upstreamTimeout,
      int tokenThreshold,
      boolean allowMutating) {
    this.gateways = gateways;
    this.operations = operations;
    this.rateLimiter = rateLimiter;
    this.credentials = credentials;
    this.injectors = injectors;
    this.upstream = upstream;
    this.audit = audit;
    this.clock = clock;
    this.ids = ids;
    this.surfaceBuilder = surfaceBuilder;
    this.argumentValidator = argumentValidator;
    this.requestFactory = requestFactory;
    this.shapingPolicy = shapingPolicy;
    this.scopePolicy = scopePolicy;
    this.mutatingPolicy = mutatingPolicy;
    this.shapingLimits = shapingLimits;
    this.upstreamTimeout = upstreamTimeout;
    this.tokenThreshold = tokenThreshold;
    this.allowMutating = allowMutating;
  }

  @Override
  public ToolResult handle(InvokeToolCommand command) {
    Instant started = clock.now();
    Gateway gateway =
        gateways
            .findById(command.gatewayId())
            .orElseThrow(() -> new NotFound("gateway", command.gatewayId()));
    List<Operation> operationsForGateway = operations.findByGateway(gateway.id());
    SurfacePlan surface = surfaceBuilder.build(operationsForGateway, tokenThreshold);
    Optional<SurfacePlan.ResolvedCall> maybeResolved =
        surface.resolve(command.toolName(), command.arguments());

    if (maybeResolved.isEmpty()) {
      audit(command, gateway, InvocationOutcome.NOT_FOUND, started, command.arguments());
      throw new ToolNotFoundException(command.toolName());
    }
    SurfacePlan.ResolvedCall resolved = maybeResolved.get();
    if (resolved.search()) {
      ToolResult result = search(surface, command, started);
      audit(command, gateway, InvocationOutcome.SUCCESS, started, command.arguments());
      return result;
    }

    Operation operation = resolved.operation();
    if (!scopePolicy.permits(command.caller().scopes(), operation.requiredScopes())) {
      audit(command, gateway, InvocationOutcome.SCOPE_DENIED, started, resolved.arguments());
      throw new ScopeDeniedException(command.toolName());
    }
    if (!allowMutating && mutatingPolicy.isMutating(operation.method())) {
      audit(command, gateway, InvocationOutcome.SCOPE_DENIED, started, resolved.arguments());
      throw new Forbidden("Mutating operations are disabled for this deployment");
    }
    RateLimitDecision decision =
        rateLimiter.tryAcquire(new RateLimitKey(gateway.id(), command.caller().agentId()));
    if (!decision.allowed()) {
      audit(command, gateway, InvocationOutcome.THROTTLED, started, resolved.arguments());
      throw new RateLimitedException(decision.retryAfterMillis());
    }

    try {
      argumentValidator.validate(surface.inputSchemaFor(operation.key()), resolved.arguments());
      UpstreamRequest request =
          requestFactory.create(
              operation, gateway.baseUrl(), resolved.arguments(), upstreamTimeout);
      Optional<io.mcpgateway.domain.invocation.Credential> credential =
          credentials.resolve(gateway.id());
      if (credential.isPresent()) {
        request = injectors.inject(credential.get(), request);
      }
      UpstreamResponse response = upstream.invoke(request);
      ShapedContent shaped =
          shapingPolicy.shape(
              response.status(), response.contentType(), response.body(), shapingLimits);
      long latency = latencySince(started);
      audit(
          command,
          gateway,
          shaped.error() ? InvocationOutcome.UPSTREAM_ERROR : InvocationOutcome.SUCCESS,
          started,
          resolved.arguments());
      return new ToolResult(
          command.toolName(),
          shaped.error(),
          shaped.status(),
          shaped.contentType(),
          shaped.text(),
          shaped.originalByteLength(),
          shaped.truncated(),
          shaped.hint().name(),
          latency);
    } catch (InvalidArguments e) {
      audit(command, gateway, InvocationOutcome.INVALID_ARGUMENTS, started, resolved.arguments());
      throw e;
    } catch (DomainException e) {
      audit(
          command, gateway, InvocationOutcome.UPSTREAM_UNAVAILABLE, started, resolved.arguments());
      throw e;
    } catch (RuntimeException e) {
      audit(command, gateway, InvocationOutcome.UPSTREAM_ERROR, started, resolved.arguments());
      throw e;
    }
  }

  private ToolResult search(SurfacePlan surface, InvokeToolCommand command, Instant started) {
    Object query = command.arguments().get("query");
    String text =
        JsonWriter.write(
            Map.of("results", surface.search(query == null ? "" : String.valueOf(query))));
    return new ToolResult(
        command.toolName(),
        false,
        200,
        "application/json",
        text,
        text.getBytes(StandardCharsets.UTF_8).length,
        false,
        "NONE",
        latencySince(started));
  }

  private void audit(
      InvokeToolCommand command,
      Gateway gateway,
      InvocationOutcome outcome,
      Instant started,
      Map<String, Object> arguments) {
    CallerIdentity caller = command.caller();
    audit.append(
        new AuditEntry(
            ids.newId(),
            gateway.tenantId(),
            caller.agentId(),
            gateway.id(),
            command.toolName(),
            clock.now(),
            latencySince(started),
            outcome,
            InvocationFingerprint.of(arguments == null ? Map.of() : arguments)));
  }

  private long latencySince(Instant started) {
    return Math.max(0, Duration.between(started, clock.now()).toMillis());
  }
}
