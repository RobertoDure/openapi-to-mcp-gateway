# OpenAPI → MCP Gateway

> Turn any OpenAPI 3.x document into a governed, multi-tenant MCP server —
> stateless, scope-aware, SSRF-hardened, auditable, and operable from one console.

[![Java](https://img.shields.io/badge/Java-17-blue)](https://openjdk.org/projects/jdk/17/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F)](https://spring.io/projects/spring-boot)
[![MCP](https://img.shields.io/badge/MCP-2026--07--28-blueviolet)](https://modelcontextprotocol.io)
[![React](https://img.shields.io/badge/React-19-61DAFB)](https://react.dev/)
[![License](https://img.shields.io/badge/license-Apache--2.0-lightgrey)](LICENSE)

---

## Contents

1. [Business solution](#business-solution)
2. [Target audience](#target-audience)
3. [What it does](#what-it-does)
4. [Architecture](#architecture)
5. [Setup](#setup)
6. [Admin console](#admin-console)
7. [Admin API](#admin-api)
8. [MCP endpoint](#mcp-endpoint)
9. [How OpenAPI becomes MCP tools](#how-openapi-becomes-mcp-tools)
10. [Technical details](#technical-details)
11. [Data model](#data-model)
12. [Security model](#security-model)
13. [Configuration](#configuration)
14. [Testing](#testing)
15. [Deployment](#deployment)
16. [Status and known gaps](#status-and-known-gaps)
17. [Repository layout](#repository-layout)
18. [Design decisions](#design-decisions)

---

## Business solution

### The problem

Agents are becoming real API consumers, but most APIs are described for humans.
An agent has to discover operations, understand their schemas, choose an
authentication story, respect quotas, and leave an audit trail. Building a
bespoke MCP server for every API does not scale: each one re-implements
discovery, validation, retries, authorization, and observability.

### The solution

The gateway treats the existing **OpenAPI document** as the source of truth and
derives an agent-ready MCP surface from it:

- **Import once, expose immediately.** A URL or inline document becomes a set of
  typed MCP tools. No per-API server, no redeploy.
- **One control plane, many APIs.** Tenants, gateways, agents, scopes, quotas,
  and audit live in one place instead of being copied into every service.
- **Governance by construction.** The inbound caller's token is never forwarded.
  Tools are filtered by scope. Quotas are per gateway and per agent. Every call
  is audited with a fingerprint rather than raw arguments.
- **Safe by default.** Spec import is SSRF-hardened; admin routes use JWT; MCP
  routes use opaque agent keys; origins are validated.
- **Operable.** A React admin console covers every admin operation, and a
  stateless Modern MCP transport lets replicas serve any request.

### Outcomes

| Goal | How the gateway addresses it |
|---|---|
| Reduce time to an agent surface | Import an OpenAPI URL and get tools in one request |
| Avoid rewriting APIs | The REST API stays as-is; the gateway is the adapter |
| Central security policy | Scopes, quotas, origin checks, SSRF controls, no token passthrough |
| Understand agent usage | Per-call audit with caller, gateway, tool, latency, outcome |
| Control context cost | Deterministic grouping and on-demand operation search |
| Multi-tenant operations | Tenant-partitioned gateways, agents, and audit |

### Typical use cases

- Internal API platforms exposing a curated catalog to coding agents.
- API product teams shipping an MCP surface alongside REST documentation.
- Regulated environments that need scope checks, audit evidence, and no
  credential passthrough.
- Prototyping an agent integration without building a dedicated MCP service.

### Non-goals

- Implementing the MCP protocol by hand.
- Becoming an LLM proxy or replacing an API gateway.
- Supporting Legacy MCP clients in v1 (see [known gaps](#status-and-known-gaps)).

---

## Target audience

| Audience | What they use it for |
|---|---|
| **API platform / developer experience teams** | Publish an agent surface from existing specifications and govern it centrally |
| **AI / agent engineering teams** | Discover typed tools and call REST APIs without bespoke glue |
| **Security and identity teams** | Enforce scopes, prevent token passthrough, validate origins, audit calls |
| **SRE / platform operations** | Run replicas with shared PostgreSQL/Redis, health checks, quotas, and audit |
| **API product owners** | Expose a curated subset of operations with descriptions and budgets |

The project is also a reference implementation of Clean Architecture and the
Open/Closed principle in a realistic Java service.

---

## What it does

```mermaid
flowchart LR
    subgraph Clients
      A["AI agent / MCP client"]
      O["Operator"]
    end

    subgraph Gateway["OpenAPI → MCP Gateway"]
      M["MCP edge<br/>Modern 2026-07-28"]
      R["Admin REST + React console"]
      C["Application core<br/>use cases and ports"]
      I["Spec import pipeline"]
      X["Tool execution pipeline"]
    end

    PG[("PostgreSQL")]
    RD[("Redis")]
    API["Upstream REST APIs"]
    OTEL["OTel collector"]

    A -->|"agent key"| M
    O -->|"JWT + tenant"| R
    M --> C
    R --> C
    C --> PG
    C --> RD
    C --> I
    C --> X
    X -->|"gateway-owned credential"| API
    C -.->|"metrics / traces (roadmap)"| OTEL
```

The gateway is a **Java 17 / Spring Boot 4.2** service with a dependency-free
domain and application core, plus adapters for MCP, REST, PostgreSQL, Redis,
HTTP, and OpenAPI parsing. Maven and ArchUnit enforce the dependency rule.

---

## Architecture

### Module graph

```mermaid
flowchart TB
    subgraph Inbound["Inbound adapters"]
      REST["gateway-adapter-in-rest<br/>admin MVC"]
      MCP["gateway-adapter-in-mcp<br/>Modern MCP + router"]
    end
    subgraph Core["Core"]
      APP["gateway-application<br/>9 use cases + ports"]
      DOM["gateway-domain<br/>entities, schemas, policies"]
    end
    subgraph Outbound["Outbound adapters"]
      PERS["adapter-out-persistence<br/>JPA + Flyway"]
      EXT["adapter-out-external<br/>WebClient + Redis"]
      SPEC["adapter-out-spec<br/>SSRF guard + swagger-parser"]
    end
    BOOT["gateway-bootstrap<br/>composition root"]
    UI["frontend<br/>React 19 + Vite"]

    REST --> APP
    MCP --> APP
    APP --> DOM
    PERS --> APP
    EXT --> APP
    SPEC --> APP
    UI -.built into.-> REST
    BOOT -.wires.-> Inbound
    BOOT -.wires.-> Core
    BOOT -.wires.-> Outbound
```

| Module | Responsibility | May depend on |
|---|---|---|
| `gateway-domain` | IDs, value objects, sealed `SchemaNode`, naming/mutating/scope/shaping policies, audit fingerprint | **JDK only** |
| `gateway-application` | Nine use cases, inbound/outbound ports, normalisation, tool-surface budget, request translation | domain |
| `gateway-adapter-in-rest` | Admin controllers, DTOs, mappers, RFC 7807 errors, dashboard entry points | application |
| `gateway-adapter-in-mcp` | Per-gateway Modern servers, registry, scope-aware tool repository, SDK mapping | application, MCP SDK, Spring AI transport |
| `gateway-adapter-out-persistence` | JPA entities, Spring Data repositories, Flyway migration, adapters | application, JPA, PostgreSQL |
| `gateway-adapter-out-external` | WebClient invoker, Redis token bucket, AES-GCM cipher, clock, IDs | application, WebFlux, Redis |
| `gateway-adapter-out-spec` | SSRF-guarded fetch, swagger-parser → neutral model, schema validation | application, swagger-parser, WebFlux |
| `gateway-bootstrap` | Spring Boot main, composition root, resources, ArchUnit suite | all modules |
| `frontend` | React admin console source, Vite build, tests | browser APIs, REST/MCP endpoints |

The domain and application compile against **zero third-party jars**. The Maven
Enforcer bans Spring, JPA, Jackson, Reactor, SLF4J, and MCP SDK dependencies in
those modules; ArchUnit re-checks the rule from the only module that sees every
package.

### Request flow

```mermaid
sequenceDiagram
    autonumber
    participant Agent as MCP client
    participant Edge as MCP edge
    participant Auth as Agent authentication
    participant Registry as GatewayServerRegistry
    participant App as InvokeToolService
    participant Limiter as RateLimiter
    participant Up as Upstream API
    participant Audit as AuditWriter

    Agent->>Edge: POST /mcp/{gatewayId}<br/>tools/call
    Edge->>Auth: agentId.secret
    Auth-->>Edge: CallerIdentity (tenant, scopes)

    Edge->>Registry: acquire(gatewayId)
    Registry->>Registry: cache hit or rebuild by spec hash
    Registry->>App: InvokeToolCommand

    App->>App: resolve tool, check scopes, validate arguments
    App->>Limiter: tryAcquire(gateway, agent)
    alt over quota
        Limiter-->>App: deny(retryAfter)
        App->>Audit: THROTTLED
        App-->>Agent: CallToolResult isError
    else admitted
        App->>Up: HTTP request with gateway-owned credential
        Up-->>App: status, headers, body
        App->>App: result shaping + truncation
        App->>Audit: fingerprint, outcome, latency
        App-->>Agent: CallToolResult
    end
```

### Import flow

```mermaid
flowchart TB
    URL["Spec URL"] --> SSRF["SSRF fetcher<br/>scheme + host allow-list<br/>resolve/validate + redirects"]
    DOC["Inline document"] --> PARSE
    SSRF --> PARSE["swagger-parser adapter"]
    PARSE --> NEUTRAL["ParsedApi<br/>operations + SchemaNode refs"]
    NEUTRAL --> NORM["OperationNormalizer<br/>refs, cycles, depth cap 8<br/>allOf/oneOf, nullable"]
    NORM --> NAME["ToolNamePolicy<br/>operationId / method+path<br/>deterministic collisions"]
    NAME --> SURFACE["ToolSurfaceBuilder<br/>parameters + request body"]
    SURFACE --> BUDGET{"Within token<br/>budget?"}
    BUDGET -->|yes| FLAT["FLAT tool surface"]
    BUDGET -->|no| GROUP["GROUPED composites<br/>+ search_operations"]
    FLAT --> STORE[("gateway + operation tables")]
    GROUP --> STORE
    STORE --> REGISTRY["GatewayServerRegistry<br/>per-gateway server"]
```

### Deployment topology

```mermaid
flowchart TB
    Browser["Operator browser<br/>React /admin"] -->|"JWT + X-Tenant-Id"| GW1["Gateway replica 1"]
    Browser --> GW2["Gateway replica 2"]
    Agent["MCP clients"] -->|"agent key"| GW1
    Agent --> GW2

    subgraph Shared["Shared state"]
      PG[("PostgreSQL 16<br/>gateways, operations, agents, audit")]
      Redis[("Redis 7<br/>token buckets")]
      Secret["Shared request-state secret"]
    end

    GW1 --> PG
    GW2 --> PG
    GW1 --> Redis
    GW2 --> Redis
    GW1 -. seals state .-> Secret
    GW2 -. seals state .-> Secret

    GW1 -->|"HTTP"| Up["Upstream REST APIs"]
    GW2 -->|"HTTP"| Up
    GW1 -.-> OTel["OTel collector"]
    GW2 -.-> OTel
```

---

## Setup

### Prerequisites

- **Java 17** for local backend development (the Maven build targets 17).
- **Docker + Docker Compose** for the supported one-command stack
  (PostgreSQL 16 and Redis 7).
- **Node 20+** only for frontend development; the Maven build downloads its own
  Node 22 through `frontend-maven-plugin`.
- No Kubernetes, message broker, or service mesh is required.

### 1. Configure secrets

```bash
cp .env.example .env
```

Edit `.env` and set both required secrets:

```dotenv
GATEWAY_JWT_SECRET=<at least 32 random characters>
GATEWAY_REQUEST_STATE_SECRET=<at least 32 random characters>
```

Generate values with:

```bash
openssl rand -base64 48
```

`GATEWAY_REQUEST_STATE_SECRET` seals Modern multi-round-trip state and must be
identical on every replica. The compose file fails fast if either secret is
missing.

Optional settings:

```dotenv
GATEWAY_SPEC_ALLOWED_HOSTS=petstore3.swagger.io,api.example.com
GATEWAY_ALLOWED_ORIGINS=http://localhost:3000
```

### 2. Start the stack

```bash
docker compose up -d --build
curl -s localhost:8080/actuator/health
# {"groups":["liveness","readiness"],"status":"UP"}
```

The gateway runs on **http://localhost:8080**. Flyway creates the PostgreSQL
schema on first boot.

### 3. Open the console

Visit **http://localhost:8080/**; it redirects to `/admin/` and then
`/admin/overview`.

In **Connection**, enter:

- **Admin JWT** generated below.
- **Tenant ID** — for the demo, `00000000-0000-0000-0000-000000000001`.

The console stores both in this browser's `localStorage` and sends them as
`Authorization: Bearer …` and `X-Tenant-Id: …`.

### 4. Mint an admin token

```bash
TOKEN=$(./scripts/dev-jwt.sh)
printf '%s' "$TOKEN" | pbcopy     # macOS; omit pbcopy elsewhere
```

The script works from any directory and resolves the secret in this order:

1. `GATEWAY_JWT_SECRET` in the environment.
2. The running Docker Compose `gateway` service.
3. `<repo>/.env.local`.
4. `<repo>/.env`.

It never sources the `.env` file; it reads only that key. If the token is
rejected, the gateway and the script are using different secrets — regenerate
from the machine/container running the gateway.

### 5. Register a gateway

**From a URL** (the host must be public; add it to the allow-list if configured):

```bash
TENANT=00000000-0000-0000-0000-000000000001

curl -s -X POST localhost:8080/api/v1/gateways \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H 'Content-Type: application/json' \
  -d '{"name":"petstore","specUrl":"https://petstore3.swagger.io/api/v3/openapi.json"}'
```

**From an inline document**:

```bash
curl -s -X POST localhost:8080/api/v1/gateways \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H 'Content-Type: application/json' \
  -d '{"name":"echo","specDocument":"{\"openapi\":\"3.0.3\",\"info\":{\"title\":\"Echo\",\"version\":\"1\"},\"servers\":[{\"url\":\"https://httpbin.org\"}],\"paths\":{\"/anything\":{\"get\":{\"operationId\":\"echo\",\"responses\":{\"200\":{\"description\":\"ok\"}}}}}}"}'
```

The response contains `gatewayId`, `toolCount`, and `status: READY`.

### 6. Provision an agent

```bash
curl -s -X POST localhost:8080/api/v1/agents \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H 'Content-Type: application/json' \
  -d '{"name":"assistant","scopes":["read:pets","write:pets"]}'
```

The response contains `agentId` and an `apiKey` in the form
`agentId.secret`. The key is shown **once**; only its hash is stored. Scopes
control which tools are visible and callable.

### 7. Connect an MCP client

The gateway speaks **Modern MCP (2026-07-28)** only. Use the MCP Java SDK or a
client that supports that revision. Legacy clients (2025-11-25) are not served
yet.

```java
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import io.modelcontextprotocol.modern.client.transport.McpHttpRequestCustomizer;

HttpClientMcpTransport transport =
    HttpClientMcpTransport.builder("http://localhost:8080/mcp/" + gatewayId)
        .requestCustomizer(
            McpHttpRequestCustomizer.fromSync(
                (request, headers, context) ->
                    headers.add("Authorization", "Bearer " + apiKey)))
        .build();

McpSyncClient client = McpClient.sync(transport).build();

client.discover();                                  // server/discover
client.listTools().list();                          // tools/list
client.tool("getPetById")
      .arguments(java.util.Map.of("petId", "1"))
      .call();                                      // tools/call
```

The SDK handles the Modern protocol metadata and mirrors tool parameters into
headers where required. Raw HTTP is possible for debugging, but Modern requests
need the SDK's `_meta` client information and capabilities, so the SDK is the
supported path.

### 8. Frontend development

```bash
cd frontend
npm install
npm run dev       # http://localhost:5173/admin/, proxies /api, /actuator, /mcp to :8080
npm run lint
npm test
npm run build     # writes gateway-bootstrap/target/classes/static/admin
```

The Maven build runs `npm ci`, `npm run build`, `npm test`, and
`npm run lint` through `frontend-maven-plugin`, so `./mvnw verify` produces
the packaged boot jar with the console inside it. See
[`frontend/README.md`](frontend/README.md).

### 9. Run tests without Docker

```bash
./mvnw verify
```

Persistence runs on H2 in PostgreSQL mode; the Redis contract is compiled but
skipped without Docker. The real composition root is also booted by
`ApplicationSmokeTest` with H2 and security disabled.

---

## Admin console

The console is a **React 19 + TypeScript + Vite** SPA served from the gateway at
`/admin/`. It uses TanStack Query for server state, React Router 7 for sections,
React Hook Form + Zod for typed validation, and lucide icons. There is no CDN,
no separate frontend server, and no external font dependency.

### Overview

![Admin overview](docs/screenshots/overview.png)

Gateway/tool/audit counts, platform health, recent gateways, and recent activity.

### Gateway management

| Gateway list | Register gateway |
|---|---|
| ![Gateway list](docs/screenshots/gateways.png) | ![Register gateway](docs/screenshots/create-gateway.png) |

Filter, refresh, delete with confirmation, inspect derived tools, and view input
schemas as JSON.

### Tool surface

![Tool drawer](docs/screenshots/tools.png)

Shows surface mode, token estimate, search status, groups, mutating tools, tags,
required scopes, and per-tool schemas.

### Agents and audit

| Agent provisioning | Audit |
|---|---|
| ![Agent provisioning](docs/screenshots/agents.png) | ![Audit](docs/screenshots/audit.png) |

Provision scoped keys with a one-time copy action. Filter audit by gateway,
agent, and time; inspect outcome, latency, and fingerprint.

### Connection, themes, and mobile

| Connection | Dark mode | Mobile |
|---|---|---|
| ![Connection](docs/screenshots/connection.png) | ![Dark mode](docs/screenshots/dark.png) | ![Mobile](docs/screenshots/mobile.png) |

The connection dialog probes the admin API before saving. The console supports a
dark theme, responsive navigation, keyboard escape handling, and native dialog
semantics.

---

## Admin API

Base path: `/api/v1`. Admin routes require:

```http
Authorization: Bearer <HS256 JWT>   # when gateway.security.enabled=true
X-Tenant-Id: <tenant UUID>          # always
```

The JWT is validated for signature and expiry; no issuer, audience, or role claim
is currently enforced. Treat tokens as short-lived operator credentials. Tenant
partitioning is driven by `X-Tenant-Id`; there is no tenant CRUD endpoint.

### Endpoints

| Method | Path | Purpose | Success |
|---|---|---|---|
| `POST` | `/gateways` | Import a spec from URL or inline document | `201` + `GatewayView` |
| `GET` | `/gateways?page=&size=` | Page gateways for the tenant | `200` + `Page<GatewayView>` |
| `GET` | `/gateways/{id}` | Read one gateway (tenant-scoped) | `200` + `GatewayView` |
| `POST` | `/gateways/{id}/refresh` | Re-import the stored spec and diff tools | `200` + `RefreshReport` |
| `GET` | `/gateways/{id}/tools` | Read the derived tool surface | `200` + `ToolListView` |
| `DELETE` | `/gateways/{id}` | Delete gateway and derived operations | `204` |
| `POST` | `/agents` | Provision an agent key | `201` + `AgentCredentials` |
| `GET` | `/audit` | Query audit events | `200` + `Page<AuditEntryView>` |

Pagination defaults: `page=0`, `size=20`, maximum `size=200`. Invalid
pagination returns `400`.

### Create gateway

```http
POST /api/v1/gateways
Content-Type: application/json
X-Tenant-Id: 00000000-0000-0000-0000-000000000001
Authorization: Bearer <jwt>

{
  "name": "petstore",
  "specUrl": "https://petstore3.swagger.io/api/v3/openapi.json"
}
```

Exactly one of `specUrl` or `specDocument` is required. Duplicate names within
a tenant return `409`. Invalid documents, unsupported constructs, or SSRF
rejections return `400` with a problem detail.

### Tools response

```json
{
  "mode": "FLAT",
  "tools": [
    {
      "name": "getPetById",
      "description": "Find pet by ID.",
      "inputSchema": { "type": "object", "properties": { "petId": { "type": "integer" } } },
      "mutating": false,
      "tags": ["pet"],
      "group": null,
      "requiredScopes": ["read:pets"]
    }
  ],
  "groups": [],
  "searchEnabled": false,
  "estimatedTokens": 1901
}
```

### Audit query

```http
GET /api/v1/audit?gatewayId=<uuid>&agentId=<uuid>&from=2026-12-01T00:00:00Z&to=2026-12-04T00:00:00Z&page=0&size=20
```

All filters are optional. Audit entries contain the tool, caller, tenant,
gateway, latency, outcome, and a SHA-256 `requestFingerprint` — never the raw
arguments.

### Error format

Errors use RFC 7807 `application/problem+json` with a stable `code`:

```json
{
  "type": "https://openapi-mcp-gateway.dev/problems/not_found",
  "title": "Not Found",
  "status": 404,
  "detail": "gateway not found: …",
  "code": "not_found"
}
```

Common statuses: `400` bad input/SSRF/spec, `401` missing/invalid JWT,
`403` forbidden, `404` not found, `409` duplicate gateway, `429` rate limited.
Invalid tool arguments and upstream failures are returned as MCP results with
`isError: true`, not as admin HTTP errors.

### Health

`GET /actuator/health` is public and returns liveness/readiness groups. It is
used by the console's platform indicator and can be used as a container health
check.

---

## MCP endpoint

```text
POST /mcp/{gatewayId}
Authorization: Bearer <agentId>.<secret>
Content-Type: application/json
Accept: application/json, text/event-stream
MCP-Protocol-Version: 2026-07-28
```

- **Stateless Modern transport** — no initialize handshake, no session; any
  replica can answer any request.
- **Agent identity** — the key is looked up, its SHA-256 hash compared in
  constant time, and only `CallerIdentity` (agent, tenant, scopes) moves inward.
- **Scope filtering** — a tool without the caller's scopes is absent from
  `tools/list` and is not resolvable for `tools/call`.
- **Tool errors are results** — upstream failures, denials, throttling, and
  argument errors return `CallToolResult` with `isError: true`; protocol-level
  errors remain JSON-RPC errors.
- **Origin validation** — a disallowed `Origin` returns `403`.
- **No token passthrough** — the inbound agent key is never forwarded; only the
  gateway-owned upstream credential (if configured) is injected.

The SDK handles Modern's request metadata (`Mcp-Method`, `Mcp-Name`, and the
required `_meta` client fields). Raw HTTP clients must construct the full Modern
request envelope; using the SDK is recommended.

---

## How OpenAPI becomes MCP tools

| OpenAPI construct | Becomes | Notes |
|---|---|---|
| `operationId` | tool name | Invalid characters become `_`; absent → method+path; collisions get deterministic suffixes |
| `summary` / `description` | tool description | The prompt used for tool selection |
| path/query/header/cookie parameters | `inputSchema` properties | Required flags preserved; credential-bearing parameters stripped |
| request body schema | merged into `inputSchema` | Object bodies merge; a non-object body becomes a `body` property |
| `allOf` | merged object | Object members are merged; non-object members are rejected |
| `oneOf` / `anyOf` | union schema | Rendered as `oneOf`, with a discriminator hint when present |
| `nullable` | union with `null` | JSON Schema 2020-12 shape |
| 2xx response schemas | output shape hint | Kept for result shaping |
| security requirement scopes | per-tool scopes | Checked in the core before an upstream call |

References are resolved with a **depth cap of 8** and cycle detection. An
overflow becomes an object placeholder plus a warning — the surface never
contains a dangling reference. The core's sealed `SchemaNode` keeps Jackson and
swagger-parser at the edge.

Tool names are stable across imports: operations are sorted by path then method,
so the same document produces byte-identical names. Key collisions receive
deterministic suffixes.

---

## Technical details

### Stack

| Concern | Choice |
|---|---|
| Language | Java 17 (no 21-only syntax) |
| Framework | Spring Boot 4.2 |
| MCP | MCP Java SDK 2.2.0; Spring AI 2.1 WebMvc transport |
| Build | Maven multi-module + Maven Enforcer + Spotless + Checkstyle |
| Architecture tests | ArchUnit 1.5.1 |
| Persistence | PostgreSQL 16, JPA/Hibernate, Flyway |
| Cache / quotas | Redis 7, Lua token bucket |
| Upstream HTTP | WebFlux `WebClient` at the adapter edge |
| Spec parsing | swagger-parser 2.1.49 at the spec edge |
| Admin UI | React 19, TypeScript, Vite 6, React Router 7, TanStack Query 5, React Hook Form + Zod |
| Tests | JUnit 5, jqwik, MockMvc, MCP SDK client, Vitest, Testcontainers (Docker-gated) |

### Tool-surface budget

Token estimate = `ceil((name length + description length + schema length) / 4)`
per tool. Under `gateway.tools.max-surface-tokens` (default 6,000), the surface
is flat. Over it, operations are grouped by first tag into composite tools with
an `operation` enum, and `search_operations` is added.

Measured by `RealSpecBudgetTest`:

| Spec | Operations | Mode | Tools exposed | Estimated tokens |
|---|---|---|---|---|
| Swagger Petstore 3.0.4 | 19 | flat | 19 | **1,901** |
| Synthetic tag-diverse spec | 400 | grouped | 5 | **1,308** |

Re-run:

```bash
./mvnw -pl gateway-bootstrap test -Dtest=RealSpecBudgetTest
```

### Per-gateway MCP servers

One Spring MVC router receives `POST /mcp/{gatewayId}`. A
`GatewayServerRegistry` holds one Modern `McpServer` + WebMvc transport per
gateway:

- bounded LRU, default 64 servers;
- rebuilt when the gateway's spec hash/timestamp changes;
- evicted on delete;
- revalidated from the gateway row on every acquire, so a deleted gateway cannot
  keep serving stale tools;
- close-on-evict to release subscriptions/streams.

### Persistence and transactions

- Flyway owns the schema; Hibernate runs with `ddl-auto=none`.
- Operation schemas are stored as JSONB via a Jackson 2 codec at the persistence
  edge; PostgreSQL URL uses `stringtype=unspecified` so JSONB accepts text binds.
- `OperationRepository.replace` is transactional: old operations are deleted and
  the new surface is inserted atomically.
- H2 in PostgreSQL mode covers repository tests without Docker.

### Result shaping

- Success bodies are capped by `gateway.tools.max-result-bytes`.
- Error bodies use a separate cap (`max-error-bytes`).
- Truncation respects UTF-8 code-point boundaries; binary content is Base64.
- Error status maps to `isError` on the MCP result; truncation is reported in
  metadata/hint rather than silently changing the body.

### Quotas

- Redis Lua token bucket, one round trip, no read-modify-write races.
- Per `(gatewayId, agentId)` key.
- Configurable capacity, refill rate, TTL, and explicit fail-open/fail-closed
  behaviour. Default is fail-closed.
- The same contract suite runs against an in-memory test implementation and the
  Redis implementation.

### Observability

- Actuator health/info/metrics endpoints and Micrometer/OTel dependencies are
  present.
- Audit is persisted in PostgreSQL and exposed through the admin API/UI.
- Explicit `mcp.request`, `tool.execute`, and `upstream.http` spans and k6
  measurements are **roadmap**, not claimed here.

---

## Data model

```mermaid
erDiagram
    TENANT ||--o{ GATEWAY : owns
    TENANT ||--o{ AGENT_CLIENT : provisions
    GATEWAY ||--o{ OPERATION : derives
    GATEWAY ||--o{ SPEC_IMPORT : records
    GATEWAY ||--o{ AUDIT_EVENT : emits
    GATEWAY ||--o| UPSTREAM_CREDENTIAL : configures

    GATEWAY {
      uuid id PK
      uuid tenant_id
      text name
      text spec_url
      text spec_document
      text spec_hash
      text base_url
      text status
      timestamptz created_at
      timestamptz updated_at
    }
    OPERATION {
      bigint id PK
      uuid gateway_id FK
      text operation_key
      text method
      text path
      jsonb parameters_json
      jsonb request_body_json
      jsonb responses_json
      jsonb scopes_json
    }
    AGENT_CLIENT {
      uuid id PK
      uuid tenant_id
      text name
      jsonb scopes_json
      text api_key_hash
    }
    AUDIT_EVENT {
      uuid id PK
      uuid tenant_id
      uuid agent_id
      uuid gateway_id
      text tool_name
      timestamptz occurred_at
      bigint latency_millis
      text outcome
      text request_fingerprint
    }
```

The migration also creates `tenant`, `tool_group`, `upstream_credential`, and
`spec_import`. Some are prepared for the next step: tool groups are currently
derived at runtime, and upstream credentials are resolved from configuration,
not from the unused credential table. Audit rows carry a tenant id; the audit
query is currently filtered by gateway/agent/time, so tenant-level enforcement
for audit exports is a documented follow-up.

---

## Security model

| Control | Implementation |
|---|---|
| Admin authentication | HS256 JWT; signature + expiry validated |
| MCP authentication | Opaque `agentId.secret`; SHA-256 hash lookup with constant-time comparison |
| Tenant isolation | Tenant id on every admin request; gateway read/refresh/tools/delete are tenant-checked |
| Scope enforcement | Tool visibility and invocation both check the agent's scopes |
| Token passthrough | Impossible by construction: `InvokeToolCommand` has no token field |
| Upstream credentials | Gateway-owned, injected by a credential-injector registry |
| SSRF | Scheme allow-list, host allow-list, resolve/validate, per-hop redirects, size/time caps |
| Origin | MCP `Origin` validation |
| Web writes | Optional `allow-mutating` deployment gate |
| Audit privacy | Argument fingerprint (SHA-256), not bodies |
| At-rest crypto | AES-256-GCM cipher adapter with random IV, wrong-key/tamper tests; current v1 credentials come from config |

**Residual risk:** SSRF validation happens before connecting, not pinned into the
socket. A hostile DNS server could rebind in that window; ADR-0007 records the
follow-up. Full JSON Schema 2020-12 meta-validation is structural today (ADR-0006).

---

## Configuration

| Property / env | Default | Purpose |
|---|---|---|
| `GATEWAY_SECURITY_ENABLED` | `true` | JWT for admin, agent keys for MCP |
| `GATEWAY_JWT_SECRET` | required when security on | HS256 admin JWT secret, 32+ chars |
| `GATEWAY_REQUEST_STATE_SECRET` | required for compose | Seals Modern multi-round-trip state; same on all replicas |
| `GATEWAY_SPEC_ALLOWED_HOSTS` | empty | Comma-separated host suffixes allowed for import |
| `GATEWAY_ALLOWED_ORIGINS` | `http://localhost:3000` | CORS + MCP Origin allow-list |
| `GATEWAY_DEV_TENANT_ID`, `GATEWAY_DEV_AGENT_ID`, `GATEWAY_DEV_SCOPES` | empty | Dev caller when security is off |
| `GATEWAY_MAX_SURFACE_TOKENS` | 6000 | Flat vs grouped surface |
| `GATEWAY_MAX_RESULT_BYTES` | 65536 | Success body cap |
| `GATEWAY_MAX_ERROR_BYTES` | 8192 | Error body cap |
| `GATEWAY_UPSTREAM_TIMEOUT` | 5s | Per upstream call |
| `GATEWAY_ALLOW_MUTATING` | true | Deployment write-operation gate |
| `GATEWAY_MCP_MAX_SERVERS` | 64 | LRU cap on per-gateway servers |
| `GATEWAY_RATE_CAPACITY` | 20 | Token bucket size |
| `GATEWAY_RATE_REFILL` | 20 | Refill per second |
| `GATEWAY_RATE_FAIL_OPEN` | false | Redis outage policy |
| `gateway.credentials.<gatewayId>.secret` | — | Gateway-owned upstream credential (env only) |
| `JDBC_URL`, `JDBC_USER`, `JDBC_PASSWORD` | compose values | PostgreSQL |
| `REDIS_HOST`, `REDIS_PORT` | localhost:6379 | Quotas |
| `SERVER_PORT` | 8080 | HTTP port |

Full property names are also in
`gateway-bootstrap/src/main/resources/application.yml`.

### Troubleshooting

| Symptom | Cause / fix |
|---|---|
| `docker compose` complains `GATEWAY_REQUEST_STATE_SECRET` missing | Add both secrets to `.env` and recreate |
| Admin `401` | JWT missing/expired or signed with a different secret than the running gateway |
| MCP `401` | Missing agent key, or the key is not `agentId.secret` |
| Admin `404` on a gateway | Wrong tenant header or deleted gateway |
| MCP `403` | Disallowed `Origin` |
| Mutation rejected as an error result | The `allow-mutating` gate returns `isError: true` |
| Tool missing | Agent lacks the operation's required scope |
| Spec import `400` | Scheme/host denied, private/metadata address, or redirect into one |
| `429`/rate-limit result | Token bucket exhausted; inspect the retry hint |
| Redis outage | Default fail-closed; configure `GATEWAY_RATE_FAIL_OPEN` for a deliberate alternative |

The JWT helper reads the running Compose gateway's secret automatically:

```bash
cd /path/to/openapi-mcp-gateway
TOKEN=$(./scripts/dev-jwt.sh)
```

---

## Testing

```bash
./mvnw verify
```

The Maven build runs Spotless, Checkstyle, Maven Enforcer, backend tests,
ArchUnit, the React build, Vitest, and ESLint.

| Level | What it proves | Tooling | Status |
|---|---|---|---|
| Domain | Naming, shaping table, schema invariants, fingerprinting | JUnit 5, jqwik | green |
| Application | Create/invoke in memory, normalisation property, budget, ports | JUnit 5, hand-written fakes | green |
| Adapters-in | REST lifecycle + MCP discover/list/call against two gateways | MockMvc, MCP SDK client | green |
| Adapters-out | Persistence round trip, SSRF matrix, AES-GCM, WebClient | H2, JDK HttpServer | green |
| Quotas | One contract suite against InMemory and Redis | JUnit 5, Testcontainers | InMemory green; Redis skipped without Docker |
| Console | React shell, deep links, assets, typed forms, routes | Vitest, MockMvc, Chromium | green |

**126 backend tests + 2 frontend tests**, 0 failures, 3 backend tests skipped
(Docker-gated Redis contract).

The real composition root is booted by `ApplicationSmokeTest` with H2 and
security disabled: it creates the Petstore gateway through the real parser and
persistence adapters, serves the admin REST list, and a real MCP client lists all
19 tools.

No mocking framework is used in domain/application tests. Fakes implement the
port and record calls, which is where the port contract is defined. See
[`docs/PHASE-EVIDENCE.md`](docs/PHASE-EVIDENCE.md) for gate-by-gate commands and
captured results.

---

## Deployment

### Docker Compose

```bash
docker compose up -d --build
```

Services: `postgres` (16), `redis` (7), `otel-collector`, `gateway`. The
gateway image is a multi-stage build; the boot jar contains the compiled React
assets.

### Replicas

- Modern MCP is stateless; any replica can serve any request.
- Gateways, operations, agents, and audit are in PostgreSQL.
- Quotas are in Redis.
- `GATEWAY_REQUEST_STATE_SECRET` must be shared across replicas.
- Each replica keeps its own LRU of per-gateway MCP servers; a cache miss
  rebuilds from PostgreSQL. Size the pool with `GATEWAY_MCP_MAX_SERVERS`.

### Operability

- `/actuator/health` for liveness/readiness.
- Flyway migrations run at startup.
- The admin console is at `/admin/`; no separate static host is required.
- The k6 script in [`k6/load-test.js`](k6/load-test.js) is ready for measured
  load tests; published numbers are still roadmap.

---

## Status and known gaps

Phases 0–8 of [`docs/PLAN.md`](docs/PLAN.md) are implemented and verified.
Phase 9 (Legacy) is deferred; Phase 10 is partial. Honest gaps:

- **Legacy MCP (2025-11-25)** is not implemented. Modern is the only protocol;
  the adapter boundary is designed so Legacy is additive.
- **springdoc** is removed: springdoc 3 (Swagger Core 3) and swagger-parser 2.1
  (Swagger Core 2) cannot share a runtime classpath. No `/v3/api-docs` in v1
  (ADR-0008).
- **Full JSON Schema 2020-12 meta-validation** is structural, not a conformance
  suite (ADR-0006).
- **SSRF DNS pinning** is not implemented (ADR-0007).
- **Redis/Testcontainers** suites are compiled but skipped without Docker;
  persistence is exercised on H2 in PostgreSQL mode. The Postgres/Flyway path is
  provided and used by compose.
- **Observability spans and k6 numbers** are not measured; dependencies and
  scripts are present.
- **Upstream credentials** are configured per gateway and injected at call time;
  the AES-GCM cipher adapter is tested but not yet wired to a credential CRUD
  flow.
- **Audit tenant filtering** at the query layer is a follow-up; audit rows carry
  the tenant id and gateway/agent filters already work.
- **Screenshots** come from a seeded local demo; data is illustrative, not
  production telemetry.

---

## Repository layout

```text
openapi-mcp-gateway/
├── frontend/                       React admin console (Vite)
├── gateway-domain/                 pure domain
├── gateway-application/            use cases + ports
├── gateway-adapter-in-rest/        admin REST + dashboard entry
├── gateway-adapter-in-mcp/         Modern MCP servers + router
├── gateway-adapter-out-persistence/ JPA + Flyway
├── gateway-adapter-out-external/   WebClient, Redis, crypto
├── gateway-adapter-out-spec/       SSRF fetcher + swagger-parser
├── gateway-bootstrap/              composition root + tests
├── docs/                           ADRs, spike, usage, evidence, screenshots
├── scripts/dev-jwt.sh              local admin token helper
├── k6/                             load-test script
├── docker-compose.yml
└── Dockerfile
```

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

## License

Apache 2.0 — see [LICENSE](LICENSE).
