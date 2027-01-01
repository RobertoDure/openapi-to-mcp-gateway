package io.mcpgateway.application.fakes;

import io.mcpgateway.application.port.out.GatewayCredentialRepository;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.invocation.Credential;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** In-memory credential store for use-case and controller tests. */
public final class InMemoryGatewayCredentialRepository implements GatewayCredentialRepository {

  private final Map<GatewayId, Entry> stored = new LinkedHashMap<>();

  @Override
  public Optional<Credential> find(GatewayId gatewayId) {
    return Optional.ofNullable(stored.get(gatewayId)).map(Entry::credential);
  }

  @Override
  public Optional<Metadata> metadata(GatewayId gatewayId) {
    return Optional.ofNullable(stored.get(gatewayId))
        .map(
            entry ->
                new Metadata(
                    entry.credential().kind(),
                    entry.credential().parameterName(),
                    entry.storedAt()));
  }

  @Override
  public void save(GatewayId gatewayId, Credential credential, Instant at) {
    stored.put(gatewayId, new Entry(credential, at));
  }

  @Override
  public void delete(GatewayId gatewayId) {
    stored.remove(gatewayId);
  }

  private record Entry(Credential credential, Instant storedAt) {}
}
