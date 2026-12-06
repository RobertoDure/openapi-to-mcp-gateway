package io.mcpgateway.application.translation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.mcpgateway.domain.exception.UnsupportedCredentialKindException;
import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.Secret;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CredentialInjectorTest {

  private final UpstreamRequest request =
      new UpstreamRequest(
          "GET", "https://api.example.test/pets", Map.of(), null, Duration.ofSeconds(5));

  private final CredentialInjectorRegistry registry =
      new CredentialInjectorRegistry(
          List.of(
              new BearerCredentialInjector(), new ApiKeyHeaderCredentialInjector(),
              new ApiKeyQueryCredentialInjector(), new BasicCredentialInjector()));

  @Test
  void bearerGoesToAuthorization() {
    UpstreamRequest injected =
        registry.inject(
            new Credential(CredentialKind.BEARER, "Authorization", Secret.of("upstream-token")),
            request);
    assertThat(injected.headers()).containsEntry("Authorization", "Bearer upstream-token");
  }

  @Test
  void apiKeyHeaderUsesTheConfiguredName() {
    UpstreamRequest injected =
        registry.inject(
            new Credential(CredentialKind.API_KEY_HEADER, "X-Api-Key", Secret.of("k")), request);
    assertThat(injected.headers()).containsEntry("X-Api-Key", "k");
  }

  @Test
  void apiKeyQueryAppendsAnEncodedParameter() {
    UpstreamRequest injected =
        registry.inject(
            new Credential(CredentialKind.API_KEY_QUERY, "api key", Secret.of("a b")), request);
    assertThat(injected.url()).isEqualTo("https://api.example.test/pets?api+key=a+b");
  }

  @Test
  void basicEncodesUserAndPassword() {
    byte[] plain = "user:pass".getBytes(StandardCharsets.UTF_8);
    UpstreamRequest injected =
        registry.inject(
            new Credential(CredentialKind.BASIC, "Authorization", Secret.of(plain)), request);
    assertThat(injected.headers().get("Authorization"))
        .isEqualTo("Basic " + Base64.getEncoder().encodeToString(plain));
  }

  @Test
  void unknownKindsFailCleanly() {
    CredentialInjectorRegistry bearerOnly =
        new CredentialInjectorRegistry(List.of(new BearerCredentialInjector()));
    assertThatThrownBy(
            () ->
                bearerOnly.inject(
                    new Credential(CredentialKind.BASIC, "Authorization", Secret.of("x")), request))
        .isInstanceOf(UnsupportedCredentialKindException.class);
  }
}
