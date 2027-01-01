package io.mcpgateway.bootstrap.config;

import io.mcpgateway.adapter.out.external.credential.ConfiguredCredentialProvider;
import io.mcpgateway.adapter.out.external.crypto.EnvCredentialCipher;
import io.mcpgateway.adapter.out.external.http.WebClientUpstreamInvoker;
import io.mcpgateway.adapter.out.external.redis.RedisRateLimiter;
import io.mcpgateway.adapter.out.external.time.SystemClock;
import io.mcpgateway.adapter.out.external.time.UuidIdGenerator;
import io.mcpgateway.adapter.out.spec.SpecFetchProperties;
import io.mcpgateway.adapter.out.spec.SsrfGuardedSpecFetcher;
import io.mcpgateway.adapter.out.spec.SwaggerSpecParser;
import io.mcpgateway.application.port.out.Clock;
import io.mcpgateway.application.port.out.CredentialCipher;
import io.mcpgateway.application.port.out.CredentialProvider;
import io.mcpgateway.application.port.out.GatewayCredentialRepository;
import io.mcpgateway.application.port.out.IdGenerator;
import io.mcpgateway.application.port.out.RateLimiter;
import io.mcpgateway.application.port.out.SpecFetcher;
import io.mcpgateway.application.port.out.SpecParser;
import io.mcpgateway.application.port.out.UpstreamInvoker;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.Secret;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.web.reactive.function.client.WebClient;

/** Wires the driven adapters: HTTP, Redis, time, SSRF-guarded spec import. */
@Configuration
public class ExternalConfig {

  @Bean
  Clock clock() {
    return new SystemClock();
  }

  @Bean
  IdGenerator idGenerator() {
    return new UuidIdGenerator();
  }

  @Bean
  WebClient upstreamWebClient() {
    return WebClientUpstreamInvoker.defaultClient(16 * 1024 * 1024);
  }

  @Bean
  UpstreamInvoker upstreamInvoker(WebClient upstreamWebClient) {
    return new WebClientUpstreamInvoker(upstreamWebClient);
  }

  @Bean
  SpecFetcher specFetcher(GatewayProperties properties) {
    GatewayProperties.Spec spec = properties.getSpec();
    return new SsrfGuardedSpecFetcher(
        new SpecFetchProperties(
            spec.getAllowedHosts(),
            spec.getMaxRedirects(),
            spec.getTimeout(),
            spec.getMaxBytes(),
            false));
  }

  @Bean
  SpecParser specParser() {
    return new SwaggerSpecParser();
  }

  @Bean
  CredentialCipher credentialCipher(GatewayProperties properties) {
    return new EnvCredentialCipher(properties.getCredentialKey());
  }

  @Bean
  CredentialProvider credentialProvider(
      GatewayProperties properties, GatewayCredentialRepository storedCredentials) {
    Map<GatewayId, Credential> credentials = new LinkedHashMap<>();
    properties
        .getCredentials()
        .forEach(
            (gatewayId, config) -> {
              if (config.getSecret() == null || config.getSecret().isBlank()) {
                return;
              }
              credentials.put(
                  GatewayId.of(gatewayId),
                  new Credential(
                      CredentialKind.valueOf(config.getKind()),
                      config.getParameterName(),
                      Secret.of(config.getSecret())));
            });
    ConfiguredCredentialProvider configured = new ConfiguredCredentialProvider(credentials);
    return gatewayId -> storedCredentials.find(gatewayId).or(() -> configured.resolve(gatewayId));
  }

  @Bean
  RateLimiter rateLimiter(ReactiveStringRedisTemplate redis, GatewayProperties properties) {
    GatewayProperties.RateLimit rateLimit = properties.getRateLimit();
    return new RedisRateLimiter(
        redis,
        rateLimit.getCapacity(),
        rateLimit.getRefillPerSecond(),
        rateLimit.getTtl(),
        rateLimit.isFailOpen());
  }
}
