package io.mcpgateway.application.translation;

import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import java.util.Base64;

/** Injects HTTP Basic credentials, encoded from {@code username:password}. */
public final class BasicCredentialInjector implements CredentialInjector {

  @Override
  public boolean supports(CredentialKind kind) {
    return kind == CredentialKind.BASIC;
  }

  @Override
  public UpstreamRequest apply(UpstreamRequest request, Credential credential) {
    String encoded = Base64.getEncoder().encodeToString(credential.secret().reveal());
    return request.withHeader("Authorization", "Basic " + encoded);
  }
}
