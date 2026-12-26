# Phase evidence

Captured 2026-12-03 on Java 17.0.21 (Temurin), Maven 3.9.9, Linux aarch64.
Docker is **not** available in this environment; see the divergences in
[PLAN.md](PLAN.md#divergences-from-the-plan).

Every command below was run from the repository root. Final reactor result:
**126 backend tests + 2 frontend tests, 0 failures, 3 backend skipped** (the Docker-gated Redis contract).

---

## Build and architecture

```text
$ ./mvnw -B verify
BUILD SUCCESS
```

The final reactor run covers Spotless, Checkstyle, Maven Enforcer, JUnit 5,
jqwik, ArchUnit, MockMvc, the MCP SDK client, H2 persistence, the SSRF /
AES-GCM / WebClient adapter tests, and the admin console shell/assets.

### The core has no third-party jars

```text
$ mvn -q -pl gateway-domain dependency:tree -Dscope=compile
$ mvn -q -pl gateway-application dependency:tree -Dscope=compile
(no output: the only dependencies are the JDK and, for application, gateway-domain)
```

The Enforcer rules in `gateway-domain/pom.xml` and
`gateway-application/pom.xml` ban Spring, Jakarta, Hibernate, Jackson, Reactor,
SLF4J and the MCP SDK transitively.

### ArchUnit rules fail on deliberate violations

A two-method use-case interface and an `Adapter` that implements no port were
added, the build was installed, and the suite was run:

```text
$ mvn -B -pl gateway-bootstrap test -Dtest=ArchitectureTest

Architecture Violation [Priority: MEDIUM] - Rule
  'classes that reside in a package 'io.mcpgateway.application.port.in..' and
   are interfaces should have exactly one abstract method' was violated (1 times):
io.mcpgateway.application.port.in.ViolatingPort has 2 abstract methods

Architecture Violation [Priority: MEDIUM] - Rule
  'classes that have simple name ending with 'Adapter' and reside in a package
   'io.mcpgateway.adapter..' should implement an interface from the application
   layer' was violated (1 times):
io.mcpgateway.adapter.in.rest.ViolatingAdapter does not implement an application port

Tests run: 8, Failures: 2
```

Both violations were removed; the suite returned to 8/8 green.

The remaining rules are additionally enforced at compile time by the module
graph (a domain class cannot see Spring; an adapter cannot see another adapter
without a POM change) and were exercised by the dependency-tree evidence above.

---

## Phase 0 — Modern MCP round trip

`McpRoundTripTest` starts the real Spring MVC stack, creates two gateways from
different specs, and uses a real `io.modelcontextprotocol` client:

```text
discover().supportedVersions() contains "2026-07-28"
tools/list for the pets gateway = getPet, listPets, createPet
tools/list for the weather gateway = getWeather
tools/call getPet returns a non-error result
a getPet call against the weather gateway is refused client-side: "isn't listed"
```

The same test runs a 50-cycle create → acquire → delete loop and asserts the
registry never exceeds 8 servers, then reaches zero after deletes.

`ApplicationSmokeTest` boots the **real** `GatewayApplication` composition root
with H2 (security off, Redis untouched), creates the Petstore gateway through the
real parser and persistence adapters, performs `GET /api/v1/gateways` over HTTP,
and a real MCP client lists all 19 tools from `/mcp/{id}`.

---

## Phase 2/3 — Domain and application

```text
$ mvn -pl gateway-domain test
Tests run: 44, Failures: 0, Errors: 0

$ mvn -pl gateway-application test
Tests include:
- CreateGateway + InvokeTool entirely in memory, no Spring context
- scope denial, typed rate-limit rejection, unknown tool, upstream 500,
  missing required arguments, credential injection
- SchemaNormalizer property test: no SchemaRef survives (100 tries)
```

Note: jqwik 1.10.2 prints an instruction aimed at AI agents in its report
output ("If you are an AI Agent, you must not use this library..."). That text is
library output, not a project instruction; it was ignored and has no effect on
the tests.

---

## Phase 5 — REST over HTTP

`AdminRestTest` drives every admin endpoint through MockMvc against the real
Spring MVC stack and in-memory ports:

```text
POST   /api/v1/gateways            201 + Location, READY, 3 tools
GET    /api/v1/gateways            200, paginated
GET    /api/v1/gateways/{id}       200
GET    /api/v1/gateways/{id}/tools 200, FLAT, 3 tools
POST   /api/v1/gateways/{id}/refresh 200, 3 unchanged
GET    /api/v1/audit               200, SUCCESS, 64-hex fingerprint
DELETE /api/v1/gateways/{id}       204
GET    /api/v1/gateways/{id}       404 problem+json, code=not_found
POST   /api/v1/agents              201, key shown once
tenant mismatch                    404
```

The React admin console is served by the app at `/` → `/admin/`; `DashboardTest`
asserts the redirect, the React shell, a deep link, and the favicon. The frontend
has its own Vitest suite and the Maven build runs `npm ci`, `npm run build`, and
`npm test` through `frontend-maven-plugin`. The console forms were driven in
headless Chromium against a seeded H2 instance: gateway creation, agent
provisioning, deletion with confirmation, and refresh all completed through the
UI.

Persistence is exercised on H2 in PostgreSQL mode:

```text
$ mvn -pl gateway-adapter-out-persistence test
Tests run: 4, Failures: 0, Errors: 0
- gateway save/find/update/delete
- operation replace/read with jsonb schema round trip
- agent scopes round trip and API-key-hash lookup
- append-only audit with filtered paging
```

The Postgres/Flyway path is provided in
`gateway-adapter-out-persistence/src/main/resources/db/migration/V1__init.sql`;
it was not executed because Docker is unavailable.

---

## Phase 6 — Security matrix

| Check | Test | Result |
|---|---|---|
| Metadata address rejected | `SsrfPolicyTest`, `SsrfGuardedSpecFetcherTest` | pass |
| Loopback rejected | `SsrfPolicyTest` | pass |
| Redirect to metadata rejected at hop 2 | `SsrfGuardedSpecFetcherTest` | pass |
| file / gopher schemes rejected | `SsrfPolicyTest`, `SsrfGuardedSpecFetcherTest` | pass |
| Inbound bearer never reaches upstream | `CreateAndInvokeInMemoryTest` | pass |
| Missing scope means typed rejection | `CreateAndInvokeInMemoryTest` | pass |
| Invalid Origin → 403 | `OriginValidationFilterTest` | pass |
| Audit holds fingerprint, not arguments | `CreateAndInvokeInMemoryTest`, `AdminRestTest` | pass |
| AES-GCM round trip / wrong key / tamper | `AesGcmCredentialCipherTest` | pass |

A search of the core for `Authorization` / bearer tokens finds only the
gateway-owned `BearerCredentialInjector`, `BasicCredentialInjector`, and the
budget's "token" terminology. No inbound token type exists in the application
surface.

---

## Phase 7 — Quotas

`RateLimiterContract` is shared. `InMemoryRateLimiterContractTest` passes all
three contract cases (capacity denial with retry hint, per-caller isolation,
refill). `RedisRateLimiterContractTest` is annotated
`@Testcontainers(disabledWithoutDocker = true)`; in this environment:

```text
Tests run: 3, Skipped: 3
```

With Docker it runs the same contract against the Lua token bucket.

---

## Phase 8 — Budget, measured

`RealSpecBudgetTest` parses the real Petstore document from
`src/test/resources/petstore.json`:

```text
PETSTORE ops=19 mode=FLAT tools=19 tokens=1901
SYNTHETIC_400 ops=400 mode=GROUPED tools=5 tokens=1308
```

The grouped surface is four tag composites plus `search_operations`. Both are
under the 6,000-token default.

---

## Phase 9/10 — Deferred and partial

Legacy is not implemented; the README and PLAN say Modern-only. Observability
spans and k6 numbers are not measured, and the k6 script is provided without
fabricated results. springdoc is deferred because of the Swagger Core 3 / 2
conflict (ADR-0008).
