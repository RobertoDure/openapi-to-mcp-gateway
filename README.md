# OpenAPI → MCP Gateway

> Point it at an OpenAPI 3.x document and get a working, multi-tenant MCP server —
> stateless, scope-aware, SSRF-hardened, and auditable.

[![Java](https://img.shields.io/badge/Java-17-blue)](https://openjdk.org/projects/jdk/17/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F)](https://spring.io/projects/spring-boot)
[![MCP](https://img.shields.io/badge/MCP-2026--07--28-blueviolet)](https://modelcontextprotocol.io)
[![License](https://img.shields.io/badge/license-Apache--2.0-lightgrey)](LICENSE)

---

## What it is

Agents discover tools at runtime, guess URL shapes, retry in bursts, and behave
non-deterministically. Most APIs are not built for that. This gateway takes the
asset every team already has — an OpenAPI document — and derives the agent
surface from it, with auth, quotas, audit, and SSRF controls treated as
first-class.

It is a **Java 17 / Spring Boot 4.2** service organised as a Clean Architecture:
a dependency-free domain, an application core with ports, and adapters for MCP,
REST, PostgreSQL, Redis, HTTP, and spec import. Maven and ArchUnit enforce the
dependency rule rather than trusting reviewers.

---

## Quickstart

```bash
cp .env.example .env
# fill in GATEWAY_JWT_SECRET and GATEWAY_REQUEST_STATE_SECRET (32+ chars each)
docker compose up -d
open http://localhost:8080/actuator/health
```

Register a gateway from the public Petstore document:

```bash
TOKEN=$(./scripts/dev-jwt.sh)   # reads GATEWAY_JWT_SECRET from .env
TENANT=00000000-0000-0000-0000-000000000001

curl -s -X POST localhost:8080/api/v1/gateways \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H 'Content-Type: application/json' \
  -d '{"name":"petstore","specUrl":"https://petstore3.swagger.io/api/v3/openapi.json"}'
# => {"gatewayId":"…","toolCount":19,"status":"READY",…}
```

The MCP endpoint for that gateway is `POST http://localhost:8080/mcp/{gatewayId}`.
A Modern client can now run `server/discover`, `tools/list`, and `tools/call`.

### Admin console

Open [http://localhost:8080/](http://localhost:8080/) — it redirects to `/admin/`.

The console is a **React 19 + TypeScript** app in [`frontend/`](frontend/), built
with Vite and packaged into the boot jar by Maven. It uses TanStack Query for server
state, React Router for sections, and React Hook Form + Zod for typed forms. There
is no CDN, no separate frontend server, and no extra infrastructure in production.

Paste an admin JWT and tenant in **Connection**; they are kept in this browser’s
`localStorage` and sent as Bearer / `X-Tenant-Id` headers.

![Admin overview](docs/screenshots/overview.png)

It covers every admin operation:

- **Overview** — gateway/tool/audit counts, platform health, recent activity.
- **Gateways** — register from a URL or pasted document, inspect the derived tool
  surface and JSON schemas, refresh, delete.
- **Agents** — provision scoped keys; the key is shown once with a copy action.
- **Audit** — filter by gateway, agent, and time; outcome, latency, and fingerprint.
- **Dark mode and mobile layout** are built in.

| | |
|---|---|
| ![Gateway list](docs/screenshots/gateways.png) | ![Tool drawer](docs/screenshots/tools.png) |
| ![Agent provisioning](docs/screenshots/agents.png) | ![Audit](docs/screenshots/audit.png) |

A step-by-step walkthrough (admin JWT, gateway creation, agent provisioning, Java
SDK and raw HTTP clients, credentials, troubleshooting) is in
[docs/USAGE.md](docs/USAGE.md).

### Developing the console

```bash
cd frontend
npm install
npm run dev       # http://localhost:5173/admin/, proxies /api to :8080
npm run lint
npm test
```

The Maven build runs `npm ci` and `npm run build` through
`frontend-maven-plugin`, so `./mvnw verify` builds the console and packages it
into the boot jar. See [`frontend/README.md`](frontend/README.md) for the React
structure and integration details.

Without Docker, the backend test suite still runs: persistence is covered on H2,
and the Redis contract test is skipped only when Docker is absent.

---

## Architecture

```mermaid
flowchart TB
    subgraph Edge
      REST[adapter-in-rest]
      MCP[adapter-in-mcp]
    end
    subgraph Core
      APP[application — use cases and ports]
      DOM[domain — entities and policies]
    end
    subgraph Driven
      PERS[adapter-out-persistence]
      EXT[adapter-out-external]
      SPEC[adapter-out-spec]
    end
    BOOT[bootstrap — composition root]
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

| Module | Contents | May depend on |
|---|---|---|
| `gateway-domain` | Entities, value objects, sealed `SchemaNode`, pure policies, exceptions | **nothing** (JDK only) |
| `gateway-application` | 9 use cases, in/out ports, translation, budgeting | domain |
| `gateway-adapter-in-rest` | Admin controllers, DTOs, mappers, RFC 7807 handler | application |
| `gateway-adapter-in-mcp` | Per-gateway Modern servers, router, SDK mapping | application, MCP SDK, Spring AI transport |
| `gateway-adapter-out-persistence` | JPA entities, Spring Data repositories, Flyway, adapters | application, JPA, PostgreSQL |
| `gateway-adapter-out-external` | WebClient upstream, Redis token bucket, AES-GCM, clock, ids | application, WebFlux, Redis |
| `gateway-adapter-out-spec` | SSRF-guarded fetcher, swagger-parser → neutral model | application, swagger-parser, WebFlux |
| `gateway-bootstrap` | Spring Boot main, composition root, resources, ArchUnit suite | all of the above |

The domain and application compile against **zero third-party jars**. The Maven
Enforcer bans Spring, JPA, Jackson, Reactor, SLF4J, and MCP SDK dependencies in
those modules; ArchUnit re-checks the rule from the only module that sees every
package.

---

## How OpenAPI becomes MCP tools

| OpenAPI construct | Becomes | Notes |
|---|---|---|
| `operationId` | tool name | Invalid characters become `_`; absent → method+path; collisions get deterministic suffixes |
| `summary` / `description` | tool description | The prompt for tool selection |
| path/query/header parameters | `inputSchema` properties | Required flags preserved; credential-bearing parameters stripped |
| request body schema | merged into `inputSchema` | Object bodies merge; a non-object body becomes a `body` property |
| `allOf` | merged object | Conflicts are rejected rather than silently merged |
| `oneOf` / `anyOf` | union schema | Rendered as `oneOf`, with a discriminator hint when present |
| `nullable` | type union with `null` | JSON Schema 2020-12 shape |
| 2xx response schema | output shape hint | Kept for result shaping |
| security requirement scopes | per-tool scopes | Checked in the core before an upstream call |

References are resolved with a depth cap of 8 and cycle detection; an overflow
becomes an object placeholder plus a warning. The core's sealed schema model
means both heavy libraries (Jackson and swagger-parser) stay at the edge.

---

## Tool-surface budget

Token estimate = `ceil((name length + description length + schema length) / 4)`
per tool. Under `gateway.tools.max-surface-tokens` (default 6,000), the surface
is flat. Over it, operations are grouped by first tag into composite tools with
an `operation` enum, and `search_operations` is added.

Measured by `RealSpecBudgetTest` on 2026-12-03:

| Spec | Operations | Mode | Tools exposed | Estimated tokens |
|---|---|---|---|---|
| Swagger Petstore 3.0.4 | 19 | flat | 19 | **1,901** |
| Synthetic tag-diverse spec | 400 | grouped | 5 | **1,308** |

The numbers come from `ToolSurfaceBuilder` + `BudgetPlanner`, not from a
spreadsheet; re-run `./mvnw -pl gateway-bootstrap test -Dtest=RealSpecBudgetTest`.

---

## Protocol support

| | Modern (2026-07-28) | Legacy (2025-11-25) |
|---|---|---|
| Handshake / session | None | initialize |
| Endpoint | `POST /mcp/{gatewayId}` | roadmap |
| Status | **Supported** | **Not implemented** |

Modern is stateless: any replica can answer any request. Legacy is deliberately
deferred rather than half-built. The adapter boundary was designed so a second
protocol is additive (ADR-0001, ADR-0005); the README does not claim it early.

---

## Security model

- **No token passthrough.** The edge authenticates the caller and passes only
  `CallerIdentity` (agent, tenant, scopes) inward. `InvokeToolCommand` has no
  token field, so the core cannot forward one. A test pins that the only
  `Authorization` header on an upstream request is the gateway-owned credential.
- **Agent keys for MCP.** Opaque `agentId.secret` bearer keys are hashed with
  SHA-256; comparison is constant-time. Admin endpoints use an HS256 JWT.
- **Scope-gated tools.** A tool the caller's scopes do not grant is absent from
  `tools/list` and cannot be resolved for a call.
- **SSRF-hardened import.** Scheme allow-list, host allow-list, resolve-then-
  validate (metadata, loopback, link-local, private, CGNAT, unique-local IPv6),
  manual redirect handling with per-hop revalidation, size and timeout caps.
- **Origin validation.** MCP requests with a disallowed `Origin` get 403.
- **Credential injection is Open/Closed.** Bearer, API-key header, API-key query,
  and Basic are separate `CredentialInjector` implementations selected by a
  registry; adding a kind is a new class plus one bean.
- **Audit holds fingerprints, not arguments.** `request_fingerprint` is a
  canonical SHA-256 of the arguments.
- **AES-256-GCM** at rest for credentials, random IV per encryption, tamper and
  wrong-key tests.

**Known residual risk:** the SSRF guard validates the resolved address before
connecting rather than pinning it into the socket. DNS rebinding in that window
is not prevented; ADR-0007 records the follow-up.

---

## Design decisions

| ADR | Decision |
|---|---|
| [0001](docs/adr/0001-modern-first.md) | Modern protocol first; Legacy behind an additive adapter |
| [0002](docs/adr/0002-no-token-passthrough.md) | Token exchange over credential forwarding |
| [0003](docs/adr/0003-webflux-for-upstream.md) | WebClient for upstream fan-out on Java 17 |
| [0004](docs/adr/0004-tool-search-over-flat-lists.md) | Grouping + search above the token budget |
| [0005](docs/adr/0005-mcp-routing-model.md) | Per-gateway Modern servers behind one router (Option A) |
| [0006](docs/adr/0006-neural-schema-model.md) | Neutral `SchemaNode`; structural meta-schema validation |
| [0007](docs/adr/0007-ssrf-resolve-validate.md) | SSRF resolve-then-validate, per hop |
| [0008](docs/adr/0008-springdoc-deferred.md) | Admin OpenAPI docs deferred (Swagger Core conflict) |
| [0009](docs/adr/0009-jackson2-at-persistence-edge.md) | Jackson 2 confined to the persistence edge |

---

## Hard problems (and what was done)

1. **Schema fidelity without framework coupling.** `$ref`, `allOf`, and
   `oneOf` do not map cleanly to a flat input schema. → Sealed `SchemaNode`,
   depth-capped resolver, union flattening, nullable unions, and a property test
   that no reference survives normalisation.
2. **Per-gateway MCP servers in one process.** Spring AI's transport binds a
   fixed endpoint per server. → Programmatic `McpServer` + transport per gateway
   behind a custom router (ADR-0005), with LRU eviction and spec-hash rebuilds.
3. **Context budget.** 400 tools degrade tool selection. → Tag grouping,
   composite tools, and `search_operations`; token counts published above.
4. **SSRF on import.** Server-side fetch of a user URL is a textbook sink. →
   Resolve-then-validate with an allow-list and per-hop redirect checks, covered
   by tests including a redirect to 169.254.169.254.
5. **Keeping the core portable.** → Maven Enforcer + ArchUnit; the domain and
   application dependency trees are empty, and SDK types are confined to the MCP
   adapter by a rule that has been observed to fail on a deliberate violation.

---

## Testing

```bash
./mvnw verify          # unit + architecture + REST/MCP round trips
./mvnw verify -Pit     # reserved for container-backed suites
```

| Level | What it proves | Tooling | Status |
|---|---|---|---|
| Domain | Naming, shaping table, schema invariants, fingerprinting | JUnit 5, jqwik | 44 tests, green |
| Application | Create/invoke in memory, normalisation property, budget, ports | JUnit 5, hand-written fakes | green |
| Adapters-in | REST lifecycle + MCP discover/list/call against two gateways | MockMvc, MCP SDK client | green |
| Adapters-out | Persistence round trip, SSRF matrix, AES-GCM, WebClient | H2, JDK HttpServer | green |
| Quotas | One contract suite against InMemory and Redis | JUnit 5, Testcontainers | InMemory green; Redis skipped without Docker |
| Console | React shell, deep links, assets; forms exercised in a headless browser | Vitest, MockMvc, Chromium | green |

**Current total:** 126 backend tests + 2 frontend tests, 0 failures, 3 backend tests
skipped (Docker-gated Redis contract).

The real composition root is also booted once (`ApplicationSmokeTest`) with H2 and
security off: it creates the Petstore gateway, serves the admin REST list, and a
real MCP client lists all 19 tools.

No mocking framework is used in domain or application tests. Fakes implement the
port and record calls, which is where the port contract gets defined.

See [docs/PHASE-EVIDENCE.md](docs/PHASE-EVIDENCE.md) for the gate-by-gate
commands and captured results.

---

## Configuration

| Property / env | Default | Purpose |
|---|---|---|
| `GATEWAY_SECURITY_ENABLED` | `true` | JWT for admin, agent keys for MCP |
| `GATEWAY_JWT_SECRET` | — (required when security on) | HS256 admin JWT secret, 32+ chars |
| `GATEWAY_REQUEST_STATE_SECRET` | — | Seals Modern multi-round-trip state; same on every replica |
| `GATEWAY_SPEC_ALLOWED_HOSTS` | empty | Comma-separated host suffixes allowed for import |
| `GATEWAY_ALLOWED_ORIGINS` | `http://localhost:3000` | CORS + MCP Origin allow-list |
| `gateway.tools.max-surface-tokens` | 6000 | Flat vs grouped surface |
| `gateway.tools.max-result-bytes` | 65536 | Response truncation threshold |
| `gateway.tools.max-error-bytes` | 8192 | Error-body cap |
| `gateway.tools.upstream-timeout` | 5s | Per upstream call |
| `gateway.tools.allow-mutating` | true | Deployment write-operation gate |
| `gateway.mcp.max-servers` | 64 | LRU cap on per-gateway servers |
| `gateway.rate-limit.capacity` | 20 | Token bucket size |
| `gateway.rate-limit.refill-per-second` | 20 | Refill rate |
| `gateway.rate-limit.fail-open` | false | Redis outage policy |
| `gateway.credentials.<gatewayId>.secret` | — | Gateway-owned upstream credential (env only) |
| `JDBC_URL`, `JDBC_USER`, `JDBC_PASSWORD` | local compose values | PostgreSQL |
| `REDIS_HOST`, `REDIS_PORT` | localhost:6379 | Quotas |

---

## Status and known gaps

Phases 0–8 of [docs/PLAN.md](docs/PLAN.md) are implemented and verified.
Phase 9 (Legacy) is deferred and Phase 10 is partial. Honest gaps:

- **Legacy protocol** is not implemented; the README says Modern-only.
- **springdoc** is removed because springdoc 3 (Swagger Core 3) and
  swagger-parser 2.1 (Swagger Core 2) cannot share a runtime classpath
  (ADR-0008). There is no `/v3/api-docs` in v1.
- **Full JSON Schema 2020-12 meta-validation** is structural today
  (ADR-0006); swagger-parser and this validator are not a conformance suite.
- **SSRF DNS pinning** is not implemented (ADR-0007).
- **Redis and Testcontainers** suites are compiled and skipped in this
  environment because Docker is unavailable. Persistence is exercised on H2 in
  PostgreSQL mode; the Postgres/Flyway path is provided but not run here.
- **Observability spans** (`mcp.request`, `tool.execute`, `upstream.http`) and
  **k6 benchmarks** are not yet measured; the k6 script is included, numbers are
  not invented.
- The demo GIF is not recorded.

---

## Roadmap

- [ ] Legacy (2025-11-25) adapter and per-request protocol negotiation
- [ ] Full JSON Schema meta-schema validation and conformance tests
- [ ] Pin resolved addresses in the connecting resolver
- [ ] Micrometer spans end to end and published k6 numbers
- [ ] Swagger UI once the parser/core conflict is resolved
- [ ] Multi-provider OIDC discovery for admin identity
- [ ] GraalVM native image

**Non-goals:** implementing MCP by hand, becoming an LLM proxy, replacing your
API gateway.

---

## License

Apache 2.0 — see [LICENSE](LICENSE).
