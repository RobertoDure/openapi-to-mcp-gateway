package io.mcpgateway.application.translation;

import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Injects an API key as a query parameter. */
public final class ApiKeyQueryCredentialInjector implements CredentialInjector {

  @Override
  public boolean supports(CredentialKind kind) {
    return kind == CredentialKind.API_KEY_QUERY;
  }

  @Override
  public UpstreamRequest apply(UpstreamRequest request, Credential credential) {
    String key = URLEncoder.encode(credential.parameterName(), StandardCharsets.UTF_8);
    String value =
        URLEncoder.encode(
            new String(credential.secret().reveal(), StandardCharsets.UTF_8),
            StandardCharsets.UTF_8);
    String url = request.url() + (request.url().contains("?") ? "&" : "?") + key + "=" + value;
    return new UpstreamRequest(
        request.method(), url, request.headers(), request.body(), request.timeout());
  }
}
