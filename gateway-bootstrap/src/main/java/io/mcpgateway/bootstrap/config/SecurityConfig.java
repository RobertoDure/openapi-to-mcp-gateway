package io.mcpgateway.bootstrap.config;

import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.port.out.AgentRepository;
import io.mcpgateway.bootstrap.security.AgentAuthenticationFilter;
import io.mcpgateway.bootstrap.security.OriginValidationFilter;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.agent.Scopes;
import io.mcpgateway.domain.gateway.TenantId;
import jakarta.servlet.Filter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/** Two edges, two authentication stories: agent keys for MCP, JWT for admin. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

  @Bean
  @Order(1)
  SecurityFilterChain mcpChain(
      HttpSecurity http,
      AgentRepository agents,
      GatewayProperties properties,
      CorsConfigurationSource corsConfigurationSource)
      throws Exception {
    CallerIdentity devCaller = devCaller(properties);
    Filter agentFilter = new AgentAuthenticationFilter(agents, properties, devCaller);
    Filter originFilter = new OriginValidationFilter(properties.getSecurity().getAllowedOrigins());
    http.securityMatcher("/mcp/**")
        .csrf(AbstractHttpConfigurer::disable)
        .cors(cors -> cors.configurationSource(corsConfigurationSource))
        .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
        .addFilterBefore(agentFilter, UsernamePasswordAuthenticationFilter.class)
        .addFilterBefore(originFilter, AgentAuthenticationFilter.class);
    return http.build();
  }

  @Bean
  @Order(2)
  SecurityFilterChain apiChain(
      HttpSecurity http, GatewayProperties properties, CorsConfigurationSource cors)
      throws Exception {
    http.securityMatcher("/api/**")
        .csrf(AbstractHttpConfigurer::disable)
        .cors(corsConfigurer -> corsConfigurer.configurationSource(cors));
    if (properties.getSecurity().isEnabled()) {
      http.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
          .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
    } else {
      http.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
    }
    return http.build();
  }

  @Bean
  @Order(3)
  SecurityFilterChain publicChain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(
            authorize ->
                authorize
                    .requestMatchers(
                        "/actuator/health/**",
                        "/actuator/info",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html")
                    .permitAll()
                    .anyRequest()
                    .permitAll())
        .csrf(AbstractHttpConfigurer::disable);
    return http.build();
  }

  @Bean
  @ConditionalOnProperty(
      name = "gateway.security.enabled",
      havingValue = "true",
      matchIfMissing = true)
  JwtDecoder jwtDecoder(GatewayProperties properties) {
    String secret = properties.getSecurity().getJwtSecret();
    if (secret == null || secret.length() < 32) {
      throw new IllegalStateException(
          "gateway.security.jwt-secret must be at least 32 characters when security is enabled");
    }
    return NimbusJwtDecoder.withSecretKey(
            new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
        .macAlgorithm(MacAlgorithm.HS256)
        .build();
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource(GatewayProperties properties) {
    CorsConfiguration configuration = new CorsConfiguration();
    List<String> origins = properties.getSecurity().getAllowedOrigins();
    configuration.setAllowedOriginPatterns(origins.isEmpty() ? List.of("*") : origins);
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(
        List.of(
            "Authorization",
            "Content-Type",
            "X-Tenant-Id",
            "Mcp-Protocol-Version",
            "Mcp-Method",
            "Mcp-Name"));
    configuration.setExposedHeaders(List.of("Mcp-Protocol-Version"));
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }

  private static CallerIdentity devCaller(GatewayProperties properties) {
    if (properties.getSecurity().isEnabled()) {
      return null;
    }
    GatewayProperties.Dev dev = properties.getDev();
    if (dev.getTenantId() == null || dev.getAgentId() == null) {
      return null;
    }
    return new CallerIdentity(
        AgentId.of(dev.getAgentId()), TenantId.of(dev.getTenantId()), Scopes.of(dev.getScopes()));
  }
}
