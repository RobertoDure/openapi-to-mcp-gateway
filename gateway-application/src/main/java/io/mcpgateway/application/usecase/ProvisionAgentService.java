package io.mcpgateway.application.usecase;

import io.mcpgateway.application.command.ProvisionAgentCommand;
import io.mcpgateway.application.port.in.ProvisionAgent;
import io.mcpgateway.application.port.out.AgentRepository;
import io.mcpgateway.application.port.out.Clock;
import io.mcpgateway.application.port.out.IdGenerator;
import io.mcpgateway.application.result.AgentCredentials;
import io.mcpgateway.application.translation.Hashing;
import io.mcpgateway.domain.agent.Agent;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.agent.Scopes;
import java.security.SecureRandom;
import java.util.Base64;

/** Creates an agent client. The key is shown once; only its hash is stored. */
public final class ProvisionAgentService implements ProvisionAgent {

  private static final int KEY_BYTES = 32;

  private final AgentRepository agents;
  private final Clock clock;
  private final IdGenerator ids;
  private final SecureRandom random = new SecureRandom();

  public ProvisionAgentService(AgentRepository agents, Clock clock, IdGenerator ids) {
    this.agents = agents;
    this.clock = clock;
    this.ids = ids;
  }

  @Override
  public AgentCredentials handle(ProvisionAgentCommand command) {
    byte[] secret = new byte[KEY_BYTES];
    random.nextBytes(secret);
    String key = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
    AgentId id = new AgentId(ids.newId());
    Scopes scopes = Scopes.of(command.scopes());
    Agent agent =
        new Agent(
            id, command.tenantId(), command.name(), scopes, Hashing.sha256Hex(key), clock.now());
    agents.save(agent);
    return new AgentCredentials(id.value(), agent.name(), id.value() + "." + key, scopes.asSet());
  }
}
