package io.mcpgateway.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.mcpgateway.adapter.out.persistence.repository.UpstreamCredentialJpaRepository;
import io.mcpgateway.application.port.out.AuditQuery;
import io.mcpgateway.application.port.out.AuditSlice;
import io.mcpgateway.domain.agent.Agent;
import io.mcpgateway.domain.agent.AgentId;
import io.mcpgateway.domain.agent.Scopes;
import io.mcpgateway.domain.audit.AuditEntry;
import io.mcpgateway.domain.gateway.Gateway;
import io.mcpgateway.domain.gateway.GatewayId;
import io.mcpgateway.domain.gateway.GatewayStatus;
import io.mcpgateway.domain.gateway.SpecHash;
import io.mcpgateway.domain.gateway.TenantId;
import io.mcpgateway.domain.invocation.Credential;
import io.mcpgateway.domain.invocation.CredentialKind;
import io.mcpgateway.domain.invocation.InvocationOutcome;
import io.mcpgateway.domain.invocation.Secret;
import io.mcpgateway.domain.operation.HttpMethod;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.Parameter;
import io.mcpgateway.domain.operation.ParameterLocation;
import io.mcpgateway.domain.operation.PathTemplate;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import io.mcpgateway.domain.schema.SchemaNode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
    classes = PersistenceTestApplication.class,
    properties = {
      "spring.datasource.url=jdbc:h2:mem:persistence;MODE=PostgreSQL;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS VARCHAR;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
      "spring.datasource.driver-class-name=org.h2.Driver",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "spring.jpa.open-in-view=false",
      "spring.flyway.enabled=false"
    })
class PersistenceAdapterTest {

  @Autowired GatewayRepositoryAdapter gateways;
  @Autowired OperationRepositoryAdapter operations;
  @Autowired AgentRepositoryAdapter agents;
  @Autowired AuditRepositoryAdapter audit;
  @Autowired GatewayCredentialRepositoryAdapter credentials;
  @Autowired UpstreamCredentialJpaRepository credentialRows;

  private static final TenantId TENANT = new TenantId(UUID.randomUUID());

  @Test
  void gatewaysRoundTrip() {
    Gateway gateway = gateway("pets");
    assertThat(gateways.save(gateway).id()).isEqualTo(gateway.id());
    assertThat(gateways.findById(gateway.id())).contains(gateway);
    assertThat(gateways.findByTenant(TENANT)).hasSize(1);

    Gateway updated =
        new Gateway(
            gateway.id(),
            gateway.tenantId(),
            "pets-v2",
            gateway.specUrl(),
            gateway.specDocument(),
            SpecHash.of("ab".repeat(32)),
            gateway.baseUrl(),
            GatewayStatus.FAILED,
            gateway.createdAt(),
            gateway.updatedAt().plusSeconds(1));
    gateways.save(updated);
    assertThat(gateways.findById(gateway.id()).orElseThrow().name()).isEqualTo("pets-v2");
    assertThat(gateways.findById(gateway.id()).orElseThrow().status())
        .isEqualTo(GatewayStatus.FAILED);

    gateways.delete(gateway.id());
    assertThat(gateways.findById(gateway.id())).isEmpty();
  }

  @Test
  void operationsRoundTripWithTheirSchemas() {
    Gateway gateway = gateway("operations");
    gateways.save(gateway);
    SchemaNode body =
        new ObjectSchema(
            Map.of("name", new ScalarSchema(ScalarType.STRING, SchemaMeta.description("Pet name"))),
            Set.of("name"),
            false,
            SchemaMeta.empty());
    Operation operation =
        new Operation(
            "createPet",
            HttpMethod.POST,
            new PathTemplate("/pets/{petId}"),
            "Create",
            "Creates a pet",
            List.of("pets"),
            List.of(
                new Parameter(
                    "petId",
                    ParameterLocation.PATH,
                    true,
                    new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()))),
            body,
            Map.of("201", body),
            Set.of("pets:write"),
            false);

    operations.replace(gateway.id(), List.of(operation));
    List<Operation> read = operations.findByGateway(gateway.id());

    assertThat(read).hasSize(1);
    Operation roundTripped = read.get(0);
    assertThat(roundTripped.key()).isEqualTo("POST /pets/{petId}");
    assertThat(roundTripped.parameters()).hasSize(1);
    assertThat(roundTripped.parameters().get(0).location()).isEqualTo(ParameterLocation.PATH);
    assertThat(roundTripped.requestBody()).isInstanceOf(ObjectSchema.class);
    assertThat(((ObjectSchema) roundTripped.requestBody()).required()).containsExactly("name");
    assertThat(roundTripped.responses()).containsKey("201");
    assertThat(roundTripped.requiredScopes()).containsExactly("pets:write");

    operations.deleteByGateway(gateway.id());
    assertThat(operations.findByGateway(gateway.id())).isEmpty();
  }

  @Test
  void agentsRoundTripWithTheirScopes() {
    Agent agent =
        new Agent(
            new AgentId(UUID.randomUUID()),
            TENANT,
            "assistant",
            Scopes.of("pets:read", "pets:write"),
            "a".repeat(64),
            Instant.parse("2026-01-01T00:00:00Z"));
    agents.save(agent);

    assertThat(agents.findById(agent.id()).orElseThrow().scopes().asSet())
        .containsExactlyInAnyOrder("pets:read", "pets:write");
    assertThat(agents.findByApiKeyHash("a".repeat(64))).contains(agent);
  }

  @Test
  void auditIsAppendOnlyAndPages() {
    Gateway gateway = gateway("audit");
    gateways.save(gateway);
    AuditEntry first = auditEntry(gateway, "getPet", InvocationOutcome.SUCCESS, 10);
    AuditEntry second = auditEntry(gateway, "listPets", InvocationOutcome.THROTTLED, 20);
    audit.append(first);
    audit.append(second);

    AuditSlice slice = audit.query(new AuditQuery(gateway.id(), null, null, null, 0, 20));
    assertThat(slice.total()).isEqualTo(2);
    assertThat(slice.entries())
        .extracting(AuditEntry::toolName)
        .containsExactlyInAnyOrder("getPet", "listPets");
    assertThat(slice.entries())
        .allSatisfy(entry -> assertThat(entry.requestFingerprint()).matches("[0-9a-f]{64}"));
  }

  @Test
  void credentialsRoundTripAndStoreCiphertext() {
    Gateway gateway = gateway("credentials");
    gateways.save(gateway);
    Credential credential =
        new Credential(CredentialKind.API_KEY_HEADER, "X-API-KEY", Secret.of("super-secret"));
    Instant storedAt = Instant.parse("2026-01-02T00:00:00Z");

    credentials.save(gateway.id(), credential, storedAt);

    assertThat(credentials.find(gateway.id())).contains(credential);
    assertThat(credentials.metadata(gateway.id()))
        .get()
        .satisfies(
            metadata -> {
              assertThat(metadata.kind()).isEqualTo(CredentialKind.API_KEY_HEADER);
              assertThat(metadata.parameterName()).isEqualTo("X-API-KEY");
              assertThat(metadata.storedAt()).isEqualTo(storedAt);
            });
    assertThat(credentialRows.findByGatewayId(gateway.id().value()))
        .get()
        .extracting(row -> row.getCiphertext())
        .isNotEqualTo("super-secret".getBytes(StandardCharsets.UTF_8));

    credentials.delete(gateway.id());
    assertThat(credentials.find(gateway.id())).isEmpty();
  }

  private static AuditEntry auditEntry(
      Gateway gateway, String tool, InvocationOutcome outcome, long latency) {
    return new AuditEntry(
        UUID.randomUUID(),
        gateway.tenantId(),
        new AgentId(UUID.randomUUID()),
        gateway.id(),
        tool,
        Instant.parse("2026-01-01T00:00:00Z"),
        latency,
        outcome,
        "b".repeat(64));
  }

  private static Gateway gateway(String name) {
    Instant now = Instant.parse("2026-01-01T00:00:00Z");
    return new Gateway(
        new GatewayId(UUID.randomUUID()),
        TENANT,
        name,
        "https://spec.test/" + name,
        "{}",
        SpecHash.of("cd".repeat(32)),
        "https://api.test",
        GatewayStatus.READY,
        now,
        now);
  }
}
