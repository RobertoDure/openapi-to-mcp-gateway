package io.mcpgateway.adapter.in.rest;

import io.mcpgateway.adapter.in.rest.dto.AgentRequest;
import io.mcpgateway.adapter.in.rest.dto.AgentResponse;
import io.mcpgateway.adapter.in.rest.mapper.RestMapper;
import io.mcpgateway.application.command.ProvisionAgentCommand;
import io.mcpgateway.application.port.in.ProvisionAgent;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Provisions agent clients. The API key is returned exactly once. */
@RestController
@RequestMapping("/api/v1/agents")
public class AgentController {

  private final ProvisionAgent provisionAgent;

  public AgentController(ProvisionAgent provisionAgent) {
    this.provisionAgent = provisionAgent;
  }

  @PostMapping
  ResponseEntity<AgentResponse> create(
      @RequestHeader("X-Tenant-Id") String tenantHeader, @RequestBody AgentRequest request) {
    AgentResponse response =
        RestMapper.toDto(
            provisionAgent.handle(
                new ProvisionAgentCommand(
                    Tenants.resolve(tenantHeader), request.name(), request.scopes())));
    return ResponseEntity.status(201).body(response);
  }
}
