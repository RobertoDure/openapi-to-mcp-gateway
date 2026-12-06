package io.mcpgateway.application.translation;

import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.UpstreamRequest;

/** The open/closed extension point for credential mechanisms. */
public interface CredentialInjector {

  boolean supports(CredentialKind kind);

  UpstreamRequest apply(UpstreamRequest request, Credential credential);
}
