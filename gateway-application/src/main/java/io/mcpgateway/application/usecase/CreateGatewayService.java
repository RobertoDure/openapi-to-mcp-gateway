package io.mcpgateway.application.usecase;

import io.mcpgateway.application.command.CreateGatewayCommand;
import io.mcpgateway.application.exception.Conflict;
import io.mcpgateway.application.port.in.CreateGateway;
import io.mcpgateway.application.port.out.Clock;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.IdGenerator;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.application.port.out.SpecFetcher;
import io.mcpgateway.application.port.out.SpecParser;
import io.mcpgateway.application.result.GatewayView;
import io.mcpgateway.application.translation.Hashing;
import io.mcpgateway.application.translation.OperationNormalizer;
import io.mcpgateway.application.translation.ViewMapper;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.GatewayStatus;
import io.mcpgateway.domain.gateway.SpecHash;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.operation.SpecDocument;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/** Imports a specification and registers a gateway. */
public final class CreateGatewayService implements CreateGateway {

  private final GatewayRepository gateways;
  private final OperationRepository operations;
  private final SpecFetcher fetcher;
  private final SpecParser parser;
  private final OperationNormalizer normalizer;
  private final Clock clock;
  private final IdGenerator ids;

  public CreateGatewayService(
      GatewayRepository gateways,
      OperationRepository operations,
      SpecFetcher fetcher,
      SpecParser parser,
      OperationNormalizer normalizer,
      Clock clock,
      IdGenerator ids) {
    this.gateways = gateways;
    this.operations = operations;
    this.fetcher = fetcher;
    this.parser = parser;
    this.normalizer = normalizer;
    this.clock = clock;
    this.ids = ids;
  }

  @Override
  public GatewayView handle(CreateGatewayCommand command) {
    boolean duplicate =
        gateways.findByTenant(command.tenantId()).stream()
            .anyMatch(gateway -> gateway.name().equals(command.name()));
    if (duplicate) {
      throw new Conflict("A gateway named '" + command.name() + "' already exists");
    }
    SpecDocument document =
        command.hasUrl()
            ? fetcher.fetch(command.specUrl())
            : new SpecDocument(
                command.specDocument().getBytes(StandardCharsets.UTF_8),
                "application/json",
                "inline:" + command.name());
    ParsedApi api = parser.parse(document);
    OperationNormalizer.NormalizedOperations normalized = normalizer.normalize(api);
    Instant now = clock.now();
    Gateway gateway =
        new Gateway(
            new GatewayId(ids.newId()),
            command.tenantId(),
            command.name(),
            command.hasUrl() ? command.specUrl() : null,
            document.text(),
            SpecHash.of(Hashing.sha256Hex(document.text())),
            api.baseUrl(),
            GatewayStatus.READY,
            now,
            now);
    Gateway saved = gateways.save(gateway);
    operations.replace(saved.id(), normalized.operations());
    List<Operation> exposed = normalized.operations();
    return ViewMapper.toView(saved, exposed);
  }
}
