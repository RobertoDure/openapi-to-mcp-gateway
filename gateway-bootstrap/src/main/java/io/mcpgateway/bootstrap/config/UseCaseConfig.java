package io.mcpgateway.bootstrap.config;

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
import io.mcpgateway.application.port.out.RateLimiter;
import io.mcpgateway.application.port.out.SpecFetcher;
import io.mcpgateway.application.port.out.SpecParser;
import io.mcpgateway.application.port.out.UpstreamInvoker;
import io.mcpgateway.application.translation.ApiKeyHeaderCredentialInjector;
import io.mcpgateway.application.translation.ApiKeyQueryCredentialInjector;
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
import io.mcpgateway.domain.policy.MutatingMethodPolicy;
import io.mcpgateway.domain.policy.ResultShapingPolicy;
import io.mcpgateway.domain.policy.ScopePolicy;
import io.mcpgateway.domain.policy.ShapingLimits;
import io.mcpgateway.domain.policy.ToolNamePolicy;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The only place that constructs use cases. */
@Configuration
public class UseCaseConfig {

  @Bean
  ToolNamePolicy toolNamePolicy() {
    return new ToolNamePolicy();
  }

  @Bean
  MutatingMethodPolicy mutatingMethodPolicy() {
    return new MutatingMethodPolicy();
  }

  @Bean
  ScopePolicy scopePolicy() {
    return new ScopePolicy();
  }

  @Bean
  JsonSchemaWriter jsonSchemaWriter() {
    return new JsonSchemaWriter();
  }

  @Bean
  SchemaNormalizer schemaNormalizer() {
    return new SchemaNormalizer();
  }

  @Bean
  OperationNormalizer operationNormalizer(SchemaNormalizer normalizer) {
    return new OperationNormalizer(normalizer);
  }

  @Bean
  BudgetPlanner budgetPlanner(JsonSchemaWriter writer) {
    return new BudgetPlanner(writer);
  }

  @Bean
  ToolSurfaceBuilder toolSurfaceBuilder(
      ToolNamePolicy names,
      MutatingMethodPolicy mutating,
      JsonSchemaWriter writer,
      BudgetPlanner planner) {
    return new ToolSurfaceBuilder(names, mutating, writer, planner);
  }

  @Bean
  ArgumentValidator argumentValidator() {
    return new ArgumentValidator();
  }

  @Bean
  UpstreamRequestFactory upstreamRequestFactory() {
    return new UpstreamRequestFactory();
  }

  @Bean
  ResultShapingPolicy resultShapingPolicy() {
    return new ResultShapingPolicy();
  }

  @Bean
  CredentialInjectorRegistry credentialInjectorRegistry() {
    return new CredentialInjectorRegistry(
        List.of(
            new BearerCredentialInjector(),
            new ApiKeyHeaderCredentialInjector(),
            new ApiKeyQueryCredentialInjector(),
            new BasicCredentialInjector()));
  }

  @Bean
  CreateGateway createGateway(
      GatewayRepository gateways,
      OperationRepository operations,
      SpecFetcher fetcher,
      SpecParser parser,
      OperationNormalizer normalizer,
      Clock clock,
      IdGenerator ids) {
    return new CreateGatewayService(gateways, operations, fetcher, parser, normalizer, clock, ids);
  }

  @Bean
  RefreshGateway refreshGateway(
      GatewayRepository gateways,
      OperationRepository operations,
      SpecFetcher fetcher,
      SpecParser parser,
      OperationNormalizer normalizer,
      ToolNamePolicy names,
      Clock clock) {
    return new RefreshGatewayService(
        gateways, operations, fetcher, parser, normalizer, names, clock);
  }

  @Bean
  GetGateway getGateway(GatewayRepository gateways, OperationRepository operations) {
    return new GetGatewayService(gateways, operations);
  }

  @Bean
  ListGateways listGateways(GatewayRepository gateways, OperationRepository operations) {
    return new ListGatewaysService(gateways, operations);
  }

  @Bean
  DeleteGateway deleteGateway(GatewayRepository gateways, OperationRepository operations) {
    return new DeleteGatewayService(gateways, operations);
  }

  @Bean
  UpdateGateway updateGateway(
      GatewayRepository gateways, OperationRepository operations, Clock clock) {
    return new UpdateGatewayService(gateways, operations, clock);
  }

  @Bean
  GetGatewayCredential getGatewayCredential(
      GatewayCredentialRepository credentials, CredentialProvider effective) {
    return new GetGatewayCredentialService(credentials, effective);
  }

  @Bean
  UpdateGatewayCredential updateGatewayCredential(
      GatewayCredentialRepository credentials,
      CredentialProvider effective,
      GetGatewayCredential getCredential,
      Clock clock) {
    return new UpdateGatewayCredentialService(credentials, effective, getCredential, clock);
  }

  @Bean
  DeleteGatewayCredential deleteGatewayCredential(
      GatewayCredentialRepository credentials, CredentialProvider effective) {
    return new DeleteGatewayCredentialService(credentials, effective);
  }

  @Bean
  ListTools listTools(
      GatewayRepository gateways,
      OperationRepository operations,
      ToolSurfaceBuilder surfaceBuilder,
      GatewayProperties properties) {
    return new ListToolsService(
        gateways, operations, surfaceBuilder, properties.getTools().getMaxSurfaceTokens());
  }

  @Bean
  InvokeTool invokeTool(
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
      ArgumentValidator validator,
      UpstreamRequestFactory requestFactory,
      ResultShapingPolicy shaping,
      ScopePolicy scopePolicy,
      MutatingMethodPolicy mutatingPolicy,
      GatewayProperties properties) {
    return new InvokeToolService(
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
        validator,
        requestFactory,
        shaping,
        scopePolicy,
        mutatingPolicy,
        new ShapingLimits(
            properties.getTools().getMaxResultBytes(), properties.getTools().getMaxErrorBytes()),
        properties.getTools().getUpstreamTimeout(),
        properties.getTools().getMaxSurfaceTokens(),
        properties.getTools().isAllowMutating());
  }

  @Bean
  ProvisionAgent provisionAgent(AgentRepository agents, Clock clock, IdGenerator ids) {
    return new ProvisionAgentService(agents, clock, ids);
  }

  @Bean
  QueryAudit queryAudit(AuditReader reader) {
    return new QueryAuditService(reader);
  }
}
