package io.mcpgateway.application.translation;

import io.mcpgateway.domain.exception.UnsupportedCredentialKindException;
import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.UpstreamRequest;
import java.util.List;

/** Dispatches to the first injector that supports the credential kind. */
public final class CredentialInjectorRegistry {

  private final List<CredentialInjector> injectors;

  public CredentialInjectorRegistry(List<CredentialInjector> injectors) {
    this.injectors = List.copyOf(injectors);
  }

  public UpstreamRequest inject(Credential credential, UpstreamRequest request) {
    return injectors.stream()
        .filter(injector -> injector.supports(credential.kind()))
        .findFirst()
        .orElseThrow(() -> new UnsupportedCredentialKindException(credential.kind().name()))
        .apply(request, credential);
  }
}
