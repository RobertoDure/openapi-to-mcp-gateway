package io.mcpgateway.application.usecase;

import io.mcpgateway.application.command.UpdateGatewayCommand;
import io.mcpgateway.application.exception.Conflict;
import io.mcpgateway.application.exception.InvalidArguments;
import io.mcpgateway.application.exception.NotFound;
import io.mcpgateway.application.port.in.UpdateGateway;
import io.mcpgateway.application.port.out.Clock;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.application.translation.ViewMapper;
import io.mcpgateway.domain.gateway.Gateway;
import java.net.URI;
import java.time.Instant;

/** Updates the operator-editable parts of a gateway without discarding its imported tools. */
public final class UpdateGatewayService implements UpdateGateway {

  private final GatewayRepository gateways;
  private final OperationRepository operations;
  private final Clock clock;

  public UpdateGatewayService(
      GatewayRepository gateways, OperationRepository operations, Clock clock) {
    this.gateways = gateways;
    this.operations = operations;
    this.clock = clock;
  }

  @Override
  public GatewayView handle(UpdateGatewayCommand command) {
    Gateway gateway =
        gateways
            .findById(command.gatewayId())
            .filter(found -> found.tenantId().equals(command.tenantId()))
            .orElseThrow(() -> new NotFound("gateway", command.gatewayId()));

    String name = required(command.name(), "Name");
    if (name.length() > 80) {
      throw new InvalidArguments("Name must be 80 characters or fewer");
    }
    boolean duplicate =
        gateways.findByTenant(gateway.tenantId()).stream()
            .anyMatch(other -> !other.id().equals(gateway.id()) && other.name().equals(name));
    if (duplicate) {
      throw new Conflict("A gateway named '" + name + "' already exists");
    }

    String baseUrl = httpUrl(command.baseUrl(), "Base URL", true);
    String specUrl = optionalHttpUrl(command.specUrl());
    Instant now = clock.now();
    Gateway saved = gateways.save(gateway.withDetails(name, specUrl, baseUrl, now));
    return ViewMapper.toView(saved, operations.findByGateway(saved.id()));
  }

  private static String optionalHttpUrl(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return httpUrl(value, "Specification URL", false);
  }

  private static String httpUrl(String value, String label, boolean stripTrailingSlash) {
    String trimmed = required(value, label);
    try {
      URI uri = URI.create(trimmed);
      String scheme = uri.getScheme();
      if (scheme == null
          || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))
          || uri.getHost() == null
          || uri.getHost().isBlank()) {
        throw new InvalidArguments(label + " must be an absolute http(s) URL");
      }
    } catch (IllegalArgumentException e) {
      throw new InvalidArguments(label + " must be a valid http(s) URL");
    }
    return stripTrailingSlash && trimmed.endsWith("/")
        ? trimmed.substring(0, trimmed.length() - 1)
        : trimmed;
  }

  private static String required(String value, String label) {
    if (value == null || value.isBlank()) {
      throw new InvalidArguments(label + " is required");
    }
    return value.trim();
  }
}
