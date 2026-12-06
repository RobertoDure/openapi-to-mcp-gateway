package io.mcpgateway.application.usecase;

import io.mcpgateway.application.command.RefreshGatewayCommand;
import io.mcpgateway.application.exception.NotFound;
import io.mcpgateway.application.port.in.RefreshGateway;
import io.mcpgateway.application.port.out.Clock;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.OperationRepository;
import io.mcpgateway.application.port.out.SpecFetcher;
import io.mcpgateway.application.port.out.SpecParser;
import io.mcpgateway.application.result.RefreshReport;
import io.mcpgateway.application.translation.Hashing;
import io.mcpgateway.application.translation.OperationNormalizer;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.gateway.GatewayStatus;
import io.mcpgateway.domain.gateway.SpecHash;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.operation.SpecDocument;
import io.mcpgateway.domain.policy.ToolNamePolicy;
import io.mcpgateway.domain.tool.ToolName;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Re-imports the spec behind a gateway and reports the tool-level diff. */
public final class RefreshGatewayService implements RefreshGateway {

  private final GatewayRepository gateways;
  private final OperationRepository operations;
  private final SpecFetcher fetcher;
  private final SpecParser parser;
  private final OperationNormalizer normalizer;
  private final ToolNamePolicy namePolicy;
  private final Clock clock;

  public RefreshGatewayService(
      GatewayRepository gateways,
      OperationRepository operations,
      SpecFetcher fetcher,
      SpecParser parser,
      OperationNormalizer normalizer,
      ToolNamePolicy namePolicy,
      Clock clock) {
    this.gateways = gateways;
    this.operations = operations;
    this.fetcher = fetcher;
    this.parser = parser;
    this.normalizer = normalizer;
    this.namePolicy = namePolicy;
    this.clock = clock;
  }

  @Override
  public RefreshReport handle(RefreshGatewayCommand command) {
    Gateway gateway =
        gateways
            .findById(command.gatewayId())
            .orElseThrow(() -> new NotFound("gateway", command.gatewayId()));
    SpecDocument document =
        gateway.specUrl() != null
            ? fetcher.fetch(gateway.specUrl())
            : new SpecDocument(
                gateway.specDocument().getBytes(StandardCharsets.UTF_8),
                "application/json",
                "inline:" + gateway.name());
    ParsedApi api = parser.parse(document);
    OperationNormalizer.NormalizedOperations normalized = normalizer.normalize(api);

    List<Operation> previous = operations.findByGateway(gateway.id());
    Set<String> oldNames = names(previous);
    Set<String> newNames = names(normalized.operations());
    List<String> added = new ArrayList<>(newNames);
    added.removeAll(oldNames);
    List<String> removed = new ArrayList<>(oldNames);
    removed.removeAll(newNames);
    int unchanged = (int) newNames.stream().filter(oldNames::contains).count();

    Instant now = clock.now();
    Gateway updated =
        new Gateway(
            gateway.id(),
            gateway.tenantId(),
            gateway.name(),
            gateway.specUrl(),
            document.text(),
            SpecHash.of(Hashing.sha256Hex(document.text())),
            api.baseUrl(),
            GatewayStatus.READY,
            gateway.createdAt(),
            now);
    gateways.save(updated);
    operations.replace(gateway.id(), normalized.operations());
    return new RefreshReport(
        gateway.id().value(), updated.specHash().value(), added, removed, unchanged);
  }

  private Set<String> names(List<Operation> operations) {
    Map<String, ToolName> assigned = namePolicy.assign(operations);
    return new LinkedHashSet<>(assigned.values().stream().map(ToolName::value).toList());
  }
}
