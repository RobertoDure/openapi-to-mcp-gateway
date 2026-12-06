package io.mcpgateway.application.port.in;

import io.mcpgateway.application.command.ProvisionAgentCommand;
import io.mcpgateway.application.result.AgentCredentials;

/** Create an agent client and return its key once. */
public interface ProvisionAgent {

  AgentCredentials handle(ProvisionAgentCommand input);
}
