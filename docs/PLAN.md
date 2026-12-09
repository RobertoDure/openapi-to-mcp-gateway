# Development Plan — OpenAPI → MCP Gateway

**Version:** 2 (Clean Architecture + SOLID)
**Status:** ready for implementation
**Audience:** an autonomous or semi-autonomous coding agent
**Companion to:** [README.md](../../README.md)

**What changed in v2:** the system is organised as a Clean Architecture with a compiler-enforced dependency rule. Every phase now has architecture gates, not just behaviour gates. Phase 9 is deliberately designed as an **Open/Closed proof** — if adding the second protocol requires editing the core, the design failed.


---

## Implementation status (2026-12-03)

Phases **0–8** are implemented and verified; **9** is deferred; **10** is partial.
The detailed gate evidence is in [PHASE-EVIDENCE.md](PHASE-EVIDENCE.md).

| Phase | Status | Notes |
|---|---|---|
| 0 — Spike | done | Option A proven with a real client; ADR-0005, [spike](spike/0001-mcp-integration.md) |
| 1 — Skeleton/enforcement | done | 8 modules, Enforcer, ArchUnit, CI, compose |
| 2 — Domain | done | Value objects, sealed schemas, policies, table/property tests |
| 3 — Application | done | 9 use cases, ports, translation, in-memory fakes |
| 4 — MCP adapter | done | Two-gateway client round trip; 50-cycle cache bound |
| 5 — Persistence/REST | done with adaptation | REST over MockMvc; JPA on H2; Postgres/Flyway path provided but not run (no Docker) |
| 6 — Security | done, two gaps | Matrix green; SSRF pinning and full meta-schema validation deferred |
| 7 — Quotas | done | InMemory contract green; Redis contract compiled/skipped without Docker |
| 8 — Surface budget | done | Petstore 19 tools/1,901 tokens; synthetic 400 ops → 5 tools/1,308 tokens |
| 9 — Legacy | **deferred** | README claim downgraded to Modern-only |
| 10 — Observability/packaging | partial | Compose, k6 script, README; spans/benchmarks not measured |

### Divergences from the plan

1. **No Docker in the build environment.** Testcontainers suites are compiled and
   skipped; persistence runs on H2 in PostgreSQL mode. The Postgres JDBC URL uses
   `stringtype=unspecified` so jsonb columns accept text from Hibernate.
2. **springdoc removed.** springdoc 3.2.1 needs Swagger Core 3, while
   swagger-parser 2.1.49 needs Core 2; they cannot coexist at runtime. ADR-0008.
3. **Schema validation is structural**, not a full 2020-12 meta-schema check.
   ADR-0006.
4. **SSRF validates before connecting, but does not pin** the resolved address.
   ADR-0007.
5. **Jackson 2 is used at the persistence edge** for the jsonb codec; the core
   remains Jackson-free. ADR-0009.
6. **Legacy is not implemented.** The adapter boundary is in place; the README
   does not claim dual-protocol support.
7. **The `/v3/api-docs` and Swagger UI surfaces are absent** in v1 for the same
   reason as (2).


---

## 0. How to use this plan

1. Execute phases **in order**. Each ends with an **Exit gate** — criteria that must be demonstrated, not asserted.
2. Architecture rules (section 9) are **not** style preferences. If a task appears to require violating the dependency rule, stop: the task is wrong, or the design is. Escalate.
3. Every phase has a **Stop-and-ask** note where a human decision is required.
4. When ambiguous, prefer the **smaller** interpretation and record the assumption.
5. Update this file when reality diverges.
6. Commit granularly (Conventional Commits). The history is part of the portfolio.

---

## 1. Guardrails

Violating any of these is a defect, not a style choice.

| # | Rule | Why |
|---|---|---|
| G1 | **Do not implement the MCP protocol by hand.** Use the MCP Java SDK. | Reimplementing JSON-RPC and transports drifts from spec and adds nothing. |
| G2 | **Never forward the inbound bearer token upstream.** | Spec-forbidden, and a credential-leak vector. Assert it in a test. |
| G3 | **Never log tokens, keys, decrypted credentials, or full request bodies.** | Logs leave the trust boundary. |
| G4 | **No blocking I/O on a reactive thread.** BlockHound in tests. | Silent event-loop starvation. |
| G5 | **No secrets in the repo.** Env vars only; .env.example with dummies. | Reviewers check. |
| G6 | **No dependency upgrades past the managed BOM** without an ADR. | Version drift is how these repos rot. |
| G7 | **Every surface gets a test at the level where it can fail.** | Coverage theatre beats nothing, but only barely. |
| G8 | **No TODO in a request path.** | Use a flag or do not merge. |
| G9 | **Pin the protocol revision you target.** | 2025-11-25 to 2026-07-28 is a real breaking change. |
| G10 | **Ask before adding infrastructure.** No K8s, no broker, no mesh in v1. | Scope discipline. |
| **G11** | **Dependencies point inward only.** domain is depended on by application, application by adapters, adapters by bootstrap. Never the reverse, never sideways. | This is the architecture. Enforced by Maven and ArchUnit. |
| **G12** | **No framework types in domain or application.** No Spring, no JPA, no SDK types, no WebClient, no Jackson in the core. | Portability and testability; the core must run in a plain JVM test. |
| **G13** | **Port before adapter.** A new capability starts with an interface owned by the core, then an implementation at the edge. | Keeps policy independent of mechanism. |
| **G14** | **One reason to change.** If a class changes for two unrelated reasons, split it. | SRP, applied literally. |

---

## 2. Target stack

| Concern | Choice | Notes |
|---|---|---|
| Language | Java 17 | SDK floor. No 21-only syntax. |
| Framework | Spring Boot 4.x | Governance via parent BOM. |
| MCP | MCP Java SDK 2.2.0+ | Required for the Modern (2026-07-28) server line. |
| Spring AI | 2.1.x | spring-ai-starter-mcp-server-webmvc; used **only** in the MCP adapter. |
| Build | Maven multi-module | Module graph makes the dependency rule partly compiler-enforced. |
| Persistence | PostgreSQL 16 + Flyway + JPA | JSONB for stored specs. |
| Cache and limits | Redis 7 | Token buckets. |
| HTTP client | WebFlux WebClient | Adapter layer only. |
| Spec parsing | swagger-parser | Adapter layer only. |
| Docs | springdoc-openapi | Admin API only. |
| Observability | Micrometer + OpenTelemetry | Recorded at the edges, not in the core. |
| Testing | JUnit 5, jqwik, Testcontainers, WireMock, MCP SDK client | See section 15. |

**Critical constraint:** Spring Boot dependency management applies to adapters and bootstrap only. gateway-domain and gateway-application must compile with **zero third-party jars** beyond the JDK. That is a feature, and it is testable (section 9).

---

## 3. Clean Architecture

### 3.1 Layers

```mermaid
flowchart TB
    subgraph Edge
      REST[adapter-in-rest]
      MCP[adapter-in-mcp]
    end
    subgraph Core
      APP[application - use cases and ports]
      DOM[domain - entities and policies]
    end
    subgraph Driven
      PERS[adapter-out-persistence]
      EXT[adapter-out-external]
      SPEC[adapter-out-spec]
    end
    BOOT[bootstrap - composition root]
    REST --> APP
    MCP --> APP
    APP --> DOM
    PERS --> APP
    EXT --> APP
    SPEC --> APP
    BOOT -.-> Edge
    BOOT -.-> Core
    BOOT -.-> Driven
```

Three ideas do the work:

1. **The dependency rule.** Source dependencies point inward. The domain knows nothing; the application knows only the domain and its own ports; adapters know the application; bootstrap knows everything and is the only place that constructs objects.
2. **Ports are owned by the inside.** A port interface lives with the layer that needs it (the application), not with the layer that implements it. Dependency inversion, applied structurally.
3. **The composition root is a single place.** Only gateway-bootstrap contains Spring configuration that wires ports to adapters. Use cases are plain classes with constructor injection and no annotations.

### 3.2 Why this is worth the ceremony here

Three concrete forces in this system, not architectural aesthetics:

- **Two protocol generations.** Modern and Legacy are both MCP, share one tool registry, and must not fork the business logic. An adapter boundary makes the second protocol additive.
- **Two inbound surfaces.** Admin REST and MCP call the same use cases from day one.
- **Swappable mechanics.** Rate limiting may start in memory and move to Redis; credential storage may move from env to Vault. Neither should touch the core.

### 3.3 Request flow (tools/call)

```mermaid
sequenceDiagram
    participant A as Agent
    participant M as adapter-in-mcp
    participant U as InvokeToolService
    participant D as domain policies
    participant P as ports
    participant O as adapters-out
    A->>M: MCP call with SDK types
    M->>M: map SDK types to InvokeToolCommand
    M->>U: handle command
    U->>P: load ToolDescriptor
    P->>O: repository
    U->>D: authorize scopes, validate args, shape result
    U->>P: rate limit, credential, upstream invoke, audit
    P->>O: redis, crypto, webclient, postgres
    U-->>M: ToolResult with plain types
    M->>M: map ToolResult to MCP content
    M-->>A: response
```

Two translation seams matter: SDK types stop at the MCP adapter, and plain application results stop at the use case boundary. Nothing framework-shaped reaches the core.

---

## 4. Modules

Replace acme with your handle. This is the canonical repository tree — the single source of truth for where a file belongs:

```
openapi-mcp-gateway/
├── pom.xml                          parent: BOM, enforcer, plugins
├── README.md
├── LICENSE
├── .env.example                     dummy values only
├── docker-compose.yml               gateway + postgres + redis + otel-collector
├── .github/workflows/ci.yml
├── k6/load-test.js
├── docs/
│   ├── PLAN.md
│   ├── adr/
│   └── spike/
├── gateway-domain/
│   └── src/main/java/io/acme/mcpgateway/domain/
├── gateway-application/
│   └── src/main/java/io/acme/mcpgateway/application/
├── gateway-adapter-in-rest/
│   └── src/main/java/io/acme/mcpgateway/adapter/in/rest/
├── gateway-adapter-in-mcp/
│   └── src/main/java/io/acme/mcpgateway/adapter/in/mcp/
├── gateway-adapter-out-persistence/
│   ├── src/main/java/io/acme/mcpgateway/adapter/out/persistence/
│   └── src/main/resources/db/migration/
├── gateway-adapter-out-external/
│   └── src/main/java/io/acme/mcpgateway/adapter/out/external/
├── gateway-adapter-out-spec/
│   └── src/main/java/io/acme/mcpgateway/adapter/out/spec/
└── gateway-bootstrap/
    ├── src/main/java/io/acme/mcpgateway/bootstrap/
    ├── src/main/resources/application.yml
    └── src/test/java/io/acme/mcpgateway/arch/   ArchUnit suite
```

Internal packages for each module are specified in section 5.

| Module | Contents | May depend on |
|---|---|---|
| gateway-domain | Entities, value objects, pure policies, domain exceptions | nothing |
| gateway-application | Use cases, commands, results, ports in and out, translation, budgeting | domain |
| gateway-adapter-in-rest | Admin controllers, DTOs, mappers, problem+json handler | application |
| gateway-adapter-in-mcp | MCP endpoint, per-gateway server registry, SDK mapping, protocol variants | application, MCP SDK, Spring AI |
| gateway-adapter-out-persistence | JPA entities, Spring Data repositories, Flyway migrations, port implementations | application, JPA, Postgres driver |
| gateway-adapter-out-external | Upstream HTTP, Redis limiter, credential cipher, clock, id generator | application, WebClient, Redis client |
| gateway-adapter-out-spec | SSRF-guarded fetching and swagger-parser translation into the neutral model | application, swagger-parser, WebClient |
| gateway-bootstrap | Spring Boot main, configuration, composition root, resources | all of the above |

**Rules:** adapters never depend on other adapters. Bootstrap is never depended upon. If two adapters need shared code, that code belongs in the application as a policy or a port.

**Stop-and-ask** before adding a ninth module. Eight is already at the edge of what a small system justifies; more usually means a boundary drawn for the diagram rather than the code.

---

## 5. Package structure

Package naming inside each module matters as much as the module list: it is what readers actually navigate.

### gateway-domain

```
io.acme.mcpgateway.domain
├── gateway/      Gateway, GatewayId, GatewayStatus, SpecHash
├── tool/         ToolDescriptor, ToolName, ToolGroup, ToolSurface
├── operation/    Operation, HttpMethod, PathTemplate
├── schema/       SchemaNode, ObjectSchema, ArraySchema, ScalarSchema, SchemaRef
├── policy/       ToolNamePolicy, MutatingMethodPolicy, ScopePolicy, ResultShapingPolicy
├── invocation/   InvocationOutcome, ShapedContent, TruncationHint
├── agent/        AgentId, Scopes
├── audit/        AuditEntry, AuditFingerprint
└── exception/    DomainException and subtypes
```

No annotations. No imports outside java. Every value object validates itself in its constructor.

### gateway-application

```
io.acme.mcpgateway.application
├── port/in/      CreateGateway, RefreshGateway, GetGateway, ListGateways,
│                 DeleteGateway, ListTools, InvokeTool, ProvisionAgent, QueryAudit
├── port/out/     GatewayRepository, OperationRepository, AgentRepository,
│                 AuditWriter, SpecFetcher, SpecParser, UpstreamInvoker,
│                 CredentialProvider, CredentialCipher, RateLimiter, Clock, IdGenerator
├── usecase/      CreateGatewayService, InvokeToolService, and peers
├── translation/  ToolSurfaceBuilder, SchemaNormalizer, BudgetPlanner, JsonSchemaWriter
├── command/      CreateGatewayCommand, InvokeToolCommand, and peers
├── result/       GatewayView, ToolView, ToolResult, AuditPage
└── exception/    ApplicationException, NotFound, Conflict, Forbidden
```

Each use case is one interface with a single method plus one implementation. Services are plain classes, constructor-injected, no annotations.

### gateway-adapter-in-rest

```
io.acme.mcpgateway.adapter.in.rest
├── GatewayController, AgentController, AuditController
├── dto/      request and response records
├── mapper/   dto to command, result to dto
└── error/    ProblemDetailHandler
```

### gateway-adapter-in-mcp

```
io.acme.mcpgateway.adapter.in.mcp
├── McpEndpoint              Spring MVC entry point, POST /mcp/{gatewayId}
├── GatewayServerRegistry    per-gateway server instances, cache and eviction
├── ToolSurfaceMapper        ToolView to SDK tool definition
├── CallToolHandler          SDK request to command to SDK result
├── protocol/modern/         Modern wiring
└── protocol/legacy/         Legacy wiring (Phase 9)
```

### gateway-adapter-out-persistence

```
io.acme.mcpgateway.adapter.out.persistence
├── entity/     JPA entities, no domain logic
├── repository/ Spring Data interfaces
├── mapper/     entity to domain and back
├── GatewayRepositoryAdapter, OperationRepositoryAdapter, AuditRepositoryAdapter
└── resources/db/migration/   Flyway SQL
```

### gateway-adapter-out-external

```
io.acme.mcpgateway.adapter.out.external
├── http/      WebClientUpstreamInvoker, UpstreamRequestFactory, HeaderCredentialInjector
├── redis/     RedisRateLimiter
├── crypto/    AesGcmCredentialCipher, EnvKeyProvider
├── time/      SystemClock, UuidIdGenerator
└── telemetry/ TracingUpstreamObserver
```

### gateway-adapter-out-spec

```
io.acme.mcpgateway.adapter.out.spec
├── SsrfGuardedSpecFetcher    allow-list, resolve, pin, redirect revalidation
├── SwaggerSpecParser         document to neutral ParsedApi
└── mapper/                   OpenAPI objects to domain SchemaNode
```

### gateway-bootstrap

```
io.acme.mcpgateway.bootstrap
├── GatewayApplication
└── config/  UseCaseConfig, RestConfig, McpConfig, PersistenceConfig,
             ExternalConfig, SecurityConfig, ObservabilityConfig
```

---

## 6. Ports

### 6.1 Inbound (use cases)

| Port | Input | Output |
|---|---|---|
| CreateGateway | name, specUrl or inline spec, tenant | GatewayView |
| RefreshGateway | gatewayId | RefreshReport with added, removed, unchanged |
| GetGateway and ListGateways | id or page request | GatewayView or page |
| DeleteGateway | gatewayId | void |
| ListTools | gatewayId | ToolListView |
| InvokeTool | gatewayId, toolName, arguments, caller identity | ToolResult |
| ProvisionAgent | tenant, name, scopes | AgentCredentials |
| QueryAudit | filters and page | AuditPage |

Every inbound port is a **single-method interface**. Commands and results are records of plain JDK types: String, UUID, Map, List, byte[], and records you define.

### 6.2 Outbound

| Port | Responsibility | Implemented by |
|---|---|---|
| GatewayRepository | persist and load gateways | persistence adapter |
| OperationRepository | replace and query the derived tool surface | persistence adapter |
| AgentRepository | agent clients and scopes | persistence adapter |
| AuditWriter | append audit entries | persistence adapter |
| SpecFetcher | retrieve a spec document safely | spec adapter |
| SpecParser | parse a document into the neutral model | spec adapter |
| UpstreamInvoker | perform the upstream HTTP call | external adapter |
| CredentialProvider | resolve the credential for a gateway | external adapter |
| CredentialCipher | encrypt and decrypt secrets | external adapter |
| RateLimiter | admit or reject a call | external adapter |
| Clock and IdGenerator | time and identity | external adapter |

### 6.3 Port design rules

- **Interface segregation is literal.** No port has more than five methods; most have one or two. There is no generic CRUD-style base port.
- **Return domain types, never framework types.** UpstreamInvoker returns status, headers, body bytes, content type, and duration — not a WebClient response spec or an HTTP client response object.
- **Communicate failure through domain exceptions**, not nulls and not framework exceptions. Every port documents its failure modes; implementations must not leak library exceptions across the boundary; wrap them.
- **Substitutability is a contract.** Each port gets an abstract contract test suite that every implementation must pass, including failure semantics (section 15.2).

---

## 7. SOLID, concretely

| Principle | Where it shows up | The failure it prevents |
|---|---|---|
| Single responsibility | ToolSurfaceBuilder builds tools; BudgetPlanner decides grouping; SchemaNormalizer normalises; ResultShapingPolicy shapes; InvokeToolService only orchestrates. | The 1200-line GatewayService that cannot be tested. |
| Open/closed | A new protocol, credential kind, or shaping rule is a new class implementing an existing port, not an edit to a use case. | Accumulating conditionals in the core for every variant. |
| Liskov substitution | RedisRateLimiter and InMemoryRateLimiter satisfy the same contract, including behaviour when the store is unavailable. | One adapter passing tests while another silently violates the contract in production. |
| Interface segregation | Narrow role-based ports: AuditWriter is not part of a repository god-interface; the REST adapter never sees UpstreamInvoker. | Fat interfaces forcing every implementation to stub irrelevant methods. |
| Dependency inversion | The core declares interfaces; bootstrap chooses implementations; the core never imports an adapter. | Business logic welded to a library you will replace. |

### 7.1 Extension point pattern (Open/Closed)

Credential injection is the textbook case: bearer header, API key header, API key query, basic auth. Do **not** write an if/else chain in the executor.

```java
public interface CredentialInjector {
    boolean supports(CredentialKind kind);
    UpstreamRequest apply(UpstreamRequest request, Secret secret);
}

final class CredentialInjectorRegistry {
    private final List<CredentialInjector> injectors;

    UpstreamRequest inject(Credential credential, UpstreamRequest request) {
        return injectors.stream()
            .filter(i -> i.supports(credential.kind()))
            .findFirst()
            .orElseThrow(() -> new UnsupportedCredentialKind(credential.kind()))
            .apply(request, credential.secret());
    }
}
```

Adding a credential kind is a new class plus one bean. Nothing else changes.

### 7.2 Dependency inversion in the composition root

The core is annotation-free; wiring happens once, in bootstrap.

```java
@Configuration
class UseCaseConfig {

    @Bean
    InvokeTool invokeTool(GatewayRepository gateways,
                          OperationRepository operations,
                          RateLimiter limiter,
                          CredentialProvider credentials,
                          UpstreamInvoker upstream,
                          AuditWriter audit,
                          Clock clock) {
        return new InvokeToolService(gateways, operations, limiter,
                                     credentials, upstream, audit, clock);
    }
}
```

The cost of the ceremony is visible in one file. The benefit is that a unit test of InvokeToolService passes fakes and never starts Spring.

### 7.3 What NOT to do in the name of SOLID

- **No port for a single trivial implementation** with no test double and no plausible second implementation. YAGNI applies here too.
- **No mappers for the sake of mappers.** At most three representations (DTO, domain, entity), and only where a boundary requires it.
- **Do not abstract the JDK.** No ClockPort wrapping another ClockPort.

---

## 8. Where does this code go?

The most-used table in this plan. Check here before creating a class.

| The change is... | It belongs in... |
|---|---|
| A rule about tools, names, scopes, shaping, or mutating operations | domain/policy |
| A new value or entity concept | domain |
| Normalising or translating a spec into tools | application/translation |
| Deciding grouping versus flat exposure | application/translation/BudgetPlanner |
| Orchestrating several ports for one business action | application/usecase |
| A new inbound surface (HTTP route, MCP method) | adapter-in-* |
| A new external system (queue, vault, provider) | a new port plus adapter-out-* |
| SQL, JPA, Flyway | adapter-out-persistence |
| Library types, HTTP clients, SDK classes | the relevant adapter |
| Bean wiring, properties, profiles | bootstrap/config |
| Anything Spring-shaped | never domain or application |

---

## 9. Enforcement

Architecture that is not enforced erodes within a month. Two layers of defence.

**Maven (compile-time, free):** undeclared module dependencies do not compile. This already blocks sideways and outward dependencies.

**Maven Enforcer (banned dependencies per module):** gateway-domain and gateway-application ban spring-*, jakarta.*, org.hibernate.*, io.modelcontextprotocol.*, reactor.*, com.fasterxml.jackson.*, org.slf4j.*.

**ArchUnit (test-time, in gateway-bootstrap test scope — the only module that sees every package):**

1. domain depends only on java.* and its own package.
2. application depends only on domain, java.*, and its own package.
3. No class in domain or application carries a Spring stereotype annotation.
4. Adapters implement ports declared in the application; each port has exactly one implementation per profile.
5. Adapters do not depend on other adapters.
6. Use-case interfaces have exactly one abstract method.
7. No domain or application class throws a framework exception.
8. Every class named Adapter implements an interface from the application layer.

**Gate:** each rule must be proven to fail when deliberately violated once, then the violation reverted. An ArchUnit rule that has never failed has never worked.

---

## 10. Domain model

### 10.1 Value objects with invariants

Records with validating compact constructors. Validation failures throw domain exceptions, never library exceptions.

| Type | Invariant |
|---|---|
| GatewayId, TenantId, AgentId | non-null UUID |
| ToolName | allowed character set and length cap; static factory |
| SpecHash | non-empty hex digest |
| PathTemplate | starts with slash; braces balanced |
| Scopes | immutable set; matching is case-sensitive |
| SchemaNode | sealed; constructible only through validated factories |

### 10.2 SchemaNode — the neutral schema model

The domain cannot depend on Jackson or swagger-parser, yet it must reason about schemas. Resolve this with a small sealed hierarchy and two pure functions, read and write:

```java
public sealed interface SchemaNode
    permits ObjectSchema, ArraySchema, ScalarSchema, SchemaRef, UnionSchema {
    // no framework types, no I/O
}
```

- **Parsing** JSON into SchemaNode happens in adapter-out-spec, where Jackson lives.
- **Normalising** (reference resolution, allOf merge, union flattening) is pure application code over SchemaNode.
- **Serialising** SchemaNode to JSON for MCP is a hand-written writer in application/translation, roughly 60 lines, no dependency.

This is the most valuable structural decision in the plan: the two heaviest libraries stay at the edge while the interesting logic stays testable in microseconds.

> **Escape hatch:** if SchemaNode work exceeds about 1.5 days, stop and escalate. The fallback allows JsonNode in the application layer with ADR-0006 recording the trade. Do not unilaterally import Jackson into the domain.

---

## 11. Persistence schema

Tables: tenant, gateway, operation, tool_group, agent_client, upstream_credential, audit_event, spec_import.

- operation.input_schema is jsonb, written by the persistence adapter from the schema the application produced.
- upstream_credential.ciphertext is bytea; encryption happens in the external adapter, and the core never handles a secret beyond an opaque wrapper.
- audit_event is append-only; request_fingerprint is a SHA-256 of the arguments, never the arguments.

**Mapping rule:** JPA entities are persistence records, not domain objects. Mappers live in the persistence adapter; no JPA annotation ever appears on a domain type.

---

## 12. Public surfaces

### Admin REST

| Method | Path | Use case |
|---|---|---|
| POST | /api/v1/gateways | CreateGateway |
| GET | /api/v1/gateways | ListGateways |
| GET | /api/v1/gateways/{id} | GetGateway |
| POST | /api/v1/gateways/{id}/refresh | RefreshGateway |
| GET | /api/v1/gateways/{id}/tools | ListTools |
| DELETE | /api/v1/gateways/{id} | DeleteGateway |
| POST | /api/v1/agents | ProvisionAgent |
| GET | /api/v1/audit | QueryAudit |

RFC 7807 errors; DTOs only; pagination everywhere; controllers map, call, map, and contain no business logic.

### MCP

POST /mcp/{gatewayId} — Streamable HTTP, Modern protocol. server/discover, tools/list, tools/call.

---

## 13. Core algorithms

Ownership by layer is part of the design: each algorithm lives where its rules live.

### 13.1 Tool name derivation — domain/policy/ToolNamePolicy

1. Use operationId when present, replacing invalid characters with underscore.
2. Otherwise derive from method and path: lowercase, slashes and braces become underscore.
3. Empty or invalid becomes op_N.
4. Uniqueness by deterministic suffix, assigned after sorting operations by path then method.

**Acceptance:** the same spec twice produces byte-identical names.

### 13.2 Schema normalisation — application/translation/SchemaNormalizer

1. Resolve local references; depth cap 8; cycle detection; on overflow emit an object placeholder plus a warning.
2. Merge allOf; conflicts warn.
3. oneOf and anyOf become a union when representable, otherwise a permissive object listing the variants.
4. Nullable becomes a type union with null.
5. Carry default, example, enum, format, description.
6. Strip auth-bearing parameters.
7. Force the root to object with non-empty properties.
8. Validate the serialised output against the JSON Schema 2020-12 meta-schema. Validation happens in the spec adapter, invoked through a port, so the core stays dependency-free.

**Acceptance:** a property test proves valid output, no references, and depth within cap.

### 13.3 Budget and grouping — application/translation/BudgetPlanner

Token estimate equals ceiling of (name length plus description length plus schema length) divided by 4. Under threshold, one tool per operation. Over threshold, group by first tag into composite tools with an operation enum plus an arguments object, and expose search_operations.

**Acceptance:** Petstore flat; a synthetic 400-operation spec grouped; measured token counts published in the README.

### 13.4 Execution — application/usecase/InvokeToolService

Orchestration only: load descriptor, check scope, check rate limit, validate arguments, resolve credential, invoke upstream, shape result, write audit. Every mechanism is a port. The service contains no HTTP, no SQL, no Redis, no crypto.

### 13.5 Shaping — domain/policy/ResultShapingPolicy

A pure function of status, content type, body size, and configured caps to a ShapedContent decision. No I/O, no logging. Exactly the logic that should be covered by a table-driven test with twenty rows running in under a millisecond.

---

## 14. Phases

### Phase 0 — Feasibility spike (0.5 to 1 day)

Prove the integration model before building on it: Spring AI 2.1 plus SDK 2.2.0, protocol MODERN, one hard-coded tool, a real client completing discover, list, and call. Probe whether one Spring context can host N MCP servers at N paths. Option A is programmatic McpServer instances behind a custom router; Option B is a single endpoint with gateway selection from credentials.

Write docs/spike/0001-mcp-integration.md and ADR-0005.

**Exit gate:** a real client completes a call; ADR written; spike branch deleted.

> **Stop-and-ask** if neither option works without forking Spring AI.

### Phase 1 — Skeleton and architecture harness (1.5 days)

Eight modules; parent POM; Spotless and Checkstyle; Enforcer banned-dependency rules; the ArchUnit rules from section 9; CI; docker-compose; health endpoint. Add the ArchUnit suite in gateway-bootstrap test scope now — retrofitted enforcement never happens.

**Exit gate:** clean-clone build green; compose healthy; every ArchUnit rule demonstrated to fail on a deliberate violation and then reverted; the domain module dependency tree contains only the JDK.

### Phase 2 — Domain core (2 days)

Value objects with invariants; the SchemaNode hierarchy; pure policies for naming, mutating methods, scopes, and shaping; the exception hierarchy. Pure JUnit and jqwik. No Spring, no mocks.

**Exit gate:** every policy covered by table-driven tests; a hostile test constructing an invalid ToolName fails; the domain jar dependency tree is empty.

### Phase 3 — Application core (3 days)

All nine use cases plus ports plus translation. Hand-written fakes for every outbound port live in test scope.

**Exit gate:** CreateGateway and InvokeTool run end to end entirely in memory with no Spring context; property tests prove no reference survives normalisation; a fake RateLimiter that always denies produces a clean typed rejection.

### Phase 4 — MCP adapter and composition root (2 days)

McpEndpoint, GatewayServerRegistry with eviction, ToolSurfaceMapper, CallToolHandler, and bootstrap wiring of the real use cases. SDK round trip against two gateways.

**Exit gate:** real client round trip for two gateways with no surface leakage; a create/delete loop of 50 shows no growth; SDK types appear nowhere outside the MCP adapter.

### Phase 5 — Persistence and REST adapters (3 days)

Flyway migrations; JPA entities; mappers; repository adapters; REST controllers, DTOs, problem+json; springdoc.

**Exit gate:** all admin endpoints over HTTP on Testcontainers; refresh reports added and removed tools; no entity in a response body; each port has exactly one wired implementation per profile.

### Phase 6 — Security (3 days)

OAuth2 resource server at the edges; scope checks in the core through ScopePolicy; AES-GCM cipher adapter; credential provider adapter; SSRF-guarded fetcher in the spec adapter; Origin validation; audit writes.

Security matrix: metadata-address spec URL rejected; loopback rejected; redirect to metadata rejected at hop 2; file and gopher schemes rejected; inbound bearer never reaches upstream; a missing scope means the tool is absent and the call rejected; invalid Origin returns 403; audit holds a fingerprint and not arguments.

**Exit gate:** full matrix green; a repository-wide search shows the inbound token never crosses the application boundary; crypto round trip passes; the core still has no Spring imports.

### Phase 7 — Quotas (1.5 days)

RedisRateLimiter implementing the port; Lua token bucket; retry-after; throttle counter. The in-memory implementation stays in test scope.

**Exit gate:** a shared contract suite passes identically against both implementations — this is the Liskov gate; a 100-way burst against 20 per second admits within tolerance 1; throttled calls never reach upstream; Redis outage behaviour is explicit and documented.

### Phase 8 — Surface budget (2 days)

Grouping and search_operations wired from the core through the MCP adapter; admin visibility into the mode; measured token counts.

**Exit gate:** Petstore flat, 400-operation spec grouped, both under threshold; search returns relevant results for five fixed queries; README numbers are real.

### Phase 9 — Legacy protocol (2 days) — the Open/Closed proof

Add the legacy adapter path and negotiation. This phase tests the architecture, not just the protocol.

**Exit gate:** a legacy client completes discover, list, and call; both suites in CI; and the decisive criterion — **the git diff for this phase touches only gateway-adapter-in-mcp and gateway-bootstrap**. If the core had to change, stop: record what leaked and fix it, or downgrade the README claim about extensibility.

### Phase 10 — Observability, benchmarks, packaging (2 days)

Tracing recorded in adapters from the plain results the core returns, so the core never depends on Micrometer. Spans mcp.request, tool.execute, upstream.http; k6 script; compose demo; README numbers; demo GIF.

**Exit gate:** one trace shows all three spans; k6 produces the published numbers; clean clone to working demo under five minutes.

---

## 15. Test strategy

### 15.1 By layer

| Layer | Style | Tools | Speed |
|---|---|---|---|
| domain | pure unit, table-driven, property-based | JUnit 5, jqwik | milliseconds |
| application | use case tests with hand-written fakes | JUnit 5 | milliseconds |
| adapters-in | MVC slice and MCP round trip | MockMvc, MCP SDK client | seconds |
| adapters-out | containers and stubs | Testcontainers, WireMock | tens of seconds |
| bootstrap | end to end through HTTP and MCP | Testcontainers plus client | minutes |

**No mocking framework in domain or application tests.** Fakes are small hand-written classes that implement the port and record calls. This is not purism: a mock asserts interactions you already know about, while a fake forces you to define the port contract — which is the design work you want at that layer.

### 15.2 Contract tests (the Liskov gate)

One abstract test class per port, run against every implementation:

- RateLimiter: InMemory and Redis pass the same suite, including denial, retry-after, and outage behaviour.
- CredentialCipher: round trip, wrong key, tampered ciphertext.
- Repositories: the same suite against Testcontainers Postgres.

### 15.3 What must never be tested

Framework behaviour, getters, or log strings. Those tests cost maintenance and prove nothing.

---

## 16. Definition of Done (per phase)

- [ ] Exit-gate criteria demonstrated by a command or a test.
- [ ] Tests at the correct layer, passing in CI.
- [ ] Dependency rule intact: no new outward or sideways dependency.
- [ ] No framework type in the core; no annotation on a core class.
- [ ] New capability arrived as a new adapter, not a new conditional.
- [ ] No TODO in a request path.
- [ ] Configuration documented in the README.
- [ ] ADR written for any non-obvious decision.
- [ ] This plan updated if reality diverged.
- [ ] Conventional Commit.

---

## 17. Risks

| Risk | Likelihood | Mitigation |
|---|---|---|
| Spring AI Modern API differs from section 2 | Medium | Phase 0 first; stop-and-ask |
| SchemaNode work balloons | Medium | Escape hatch in 10.2 with ADR-0006 |
| Over-abstraction: ports with one trivial implementation | High | Section 7.3 rules; review every new port |
| Mapper proliferation slows delivery | Medium | Cap at DTO, domain, entity; mappers only at boundaries |
| OpenAPI 3.1 edge cases | High | Warn and reject rather than corrupt |
| Legacy support forces core edits | Medium | The Phase 9 gate is designed to catch exactly this |
| Schedule pressure leads to shortcutting the core | Medium | Phase 9 cannot pass if the core is dirty |
| The 18 to 22 day estimate slips | — | Cut Phase 9, then Phase 8; both are separable |

---

## 18. Human decision gates

1. Phase 0: routing model A or B.
2. Phase 4: one gateway per deployment, or many.
3. Phase 6: fail-open or fail-closed when Redis or the identity provider is down.
4. Phase 8: default token budget.
5. Phase 10.2: the SchemaNode escape hatch, if required.
6. Any phase: a dependency not listed in section 2, or a ninth module.

---

## 19. Schedule

| Week | Phases | Outcome |
|---|---|---|
| 1 | 0, 1, 2 | Architecture harness green; pure domain tested |
| 2 | 3, 4 | Full MCP round trip through the in-memory core, then real wiring |
| 3 | 5, 6 | Persisted, secured, multi-tenant |
| 4 | 7, 8, 10 | Quotas, budget, observability, demo |

Phase 9 folds into week 4 or slips to the roadmap. A working Modern-only gateway with a clean core beats a dual-protocol one with a compromised core — and the architecture is what you are actually showing off.