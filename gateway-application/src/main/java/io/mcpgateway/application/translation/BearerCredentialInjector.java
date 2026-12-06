package io.mcpgateway.application.translation;

import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import java.nio.charset.StandardCharsets;

/** Injects a gateway-owned bearer token. Never the caller's token (guardrail G2). */
public final class BearerCredentialInjector implements CredentialInjector {

  @Override
  public boolean supports(CredentialKind kind) {
    return kind == CredentialKind.BEARER;
  }

  @Override
  public UpstreamRequest apply(UpstreamRequest request, Credential credential) {
    String token = new String(credential.secret().reveal(), StandardCharsets.UTF_8);
    return request.withHeader("Authorization", "Bearer " + token);
  }
}
