package io.mcpgateway.application.translation;

import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import java.nio.charset.StandardCharsets;

/** Injects an API key as a header. */
public final class ApiKeyHeaderCredentialInjector implements CredentialInjector {

  @Override
  public boolean supports(CredentialKind kind) {
    return kind == CredentialKind.API_KEY_HEADER;
  }

  @Override
  public UpstreamRequest apply(UpstreamRequest request, Credential credential) {
    return request.withHeader(
        credential.parameterName(),
        new String(credential.secret().reveal(), StandardCharsets.UTF_8));
  }
}
