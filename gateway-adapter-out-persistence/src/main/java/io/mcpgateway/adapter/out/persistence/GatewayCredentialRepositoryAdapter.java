package io.mcpgateway.adapter.out.persistence;

import io.mcpgateway.adapter.out.persistence.entity.UpstreamCredentialEntity;
import io.mcpgateway.adapter.out.persistence.repository.UpstreamCredentialJpaRepository;
import io.mcpgateway.application.port.out.CredentialCipher;
import io.mcpgateway.application.port.out.GatewayCredentialRepository;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.Secret;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Encrypts at the edge; the rest of the application only sees opaque secrets. */
public class GatewayCredentialRepositoryAdapter implements GatewayCredentialRepository {

  private final UpstreamCredentialJpaRepository repository;
  private final CredentialCipher cipher;

  public GatewayCredentialRepositoryAdapter(
      UpstreamCredentialJpaRepository repository, CredentialCipher cipher) {
    this.repository = repository;
    this.cipher = cipher;
  }

  @Override
  public Optional<Credential> find(GatewayId gatewayId) {
    return repository.findByGatewayId(gatewayId.value()).map(entity -> toCredential(entity));
  }

  @Override
  public Optional<Metadata> metadata(GatewayId gatewayId) {
    return repository
        .findByGatewayId(gatewayId.value())
        .map(
            entity ->
                new Metadata(
                    CredentialKind.valueOf(entity.getKind()),
                    entity.getParameterName(),
                    entity.getCreatedAt()));
  }

  @Override
  public void save(GatewayId gatewayId, Credential credential, Instant at) {
    byte[] ciphertext = cipher.encrypt(credential.secret().reveal());
    Optional<UpstreamCredentialEntity> existing = repository.findByGatewayId(gatewayId.value());
    if (existing.isPresent()) {
      existing.get().update(credential.kind().name(), credential.parameterName(), ciphertext, at);
      repository.save(existing.get());
      return;
    }
    repository.save(
        new UpstreamCredentialEntity(
            UUID.randomUUID(),
            gatewayId.value(),
            credential.kind().name(),
            credential.parameterName(),
            ciphertext,
            at));
  }

  @Override
  public void delete(GatewayId gatewayId) {
    repository.findByGatewayId(gatewayId.value()).ifPresent(repository::delete);
  }

  private Credential toCredential(UpstreamCredentialEntity entity) {
    return new Credential(
        CredentialKind.valueOf(entity.getKind()),
        entity.getParameterName(),
        Secret.of(cipher.decrypt(entity.getCiphertext())));
  }
}
