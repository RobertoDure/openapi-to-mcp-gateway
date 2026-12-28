# Using the gateway

This is the shortest path from zero to a working MCP tool call. It assumes the
Docker quickstart in the README.

## 1. Start it

```bash
cp .env.example .env
# edit the two 32+ character secrets in .env
docker compose up -d --build
curl -s localhost:8080/actuator/health
```

Compose starts Postgres 16, Redis 7, an OTel collector, and the gateway. Flyway
creates the schema on first boot.

## 2. Open the admin console

Browse to [http://localhost:8080/](http://localhost:8080/) (it redirects to
`/admin/`). The console is served by the gateway itself.

In **Connection**, paste the admin JWT and tenant ID. They are stored in this
browser's `localStorage` and sent as `Authorization` / `X-Tenant-Id`. Prefer a
short-lived JWT and clear the connection when you are done on a shared machine.

![Admin overview](screenshots/overview.png)

## 3. Mint an admin token

Admin routes require an HS256 JWT signed with `GATEWAY_JWT_SECRET`:

```bash
TOKEN=$(./scripts/dev-jwt.sh)
TENANT=00000000-0000-0000-0000-000000000001
```

`dev-jwt.sh` reads `GATEWAY_JWT_SECRET` from the environment, then the
running Docker Compose `gateway` container, then `<repo>/.env.local`, then
`<repo>/.env`. It works from any directory. If the UI says the JWT was rejected,
generate the token with this script on the machine running the gateway — it must
use the same secret. Every admin request also carries `X-Tenant-Id`. The dev script puts the tenant in
the JWT, but the controllers read the header; pass both.

## 4. Register a gateway

From a public URL (the host must be public; add it to
`GATEWAY_SPEC_ALLOWED_HOSTS` if you set an allow-list):

```bash
curl -s -X POST localhost:8080/api/v1/gateways \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H 'Content-Type: application/json' \
  -d '{"name":"petstore","specUrl":"https://petstore3.swagger.io/api/v3/openapi.json"}'
```

Or from an inline document, which bypasses the fetch entirely:

```bash
curl -s -X POST localhost:8080/api/v1/gateways \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H 'Content-Type: application/json' \
  -d "$(python3 - <<'PY'
import json
spec = {
  "openapi": "3.0.3",
  "info": {"title": "Echo", "version": "1.0.0"},
  "servers": [{"url": "https://httpbin.org"}],
  "paths": {"/anything": {"get": {"operationId": "echo", "responses": {"200": {"description": "ok"}}}}}
}
print(json.dumps({"name": "echo", "specDocument": json.dumps(spec)}))
PY
)"
```

The response contains `gatewayId`, `toolCount`, and `status: READY`. The
same flow is available in the console under **Gateways → Register gateway**.

Inspect the surface:

```bash
curl -s localhost:8080/api/v1/gateways/$GATEWAY_ID/tools \
  -H "Authorization: Bearer $TOKEN" -H "X-Tenant-Id: $TENANT" | jq
```

## 5. Provision an agent

MCP callers use an opaque agent key, not the admin JWT:

```bash
curl -s -X POST localhost:8080/api/v1/agents \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H 'Content-Type: application/json' \
  -d '{"name":"assistant","scopes":["read:pets","write:pets","pets:read"]}'
# => {"agentId":"…","apiKey":"<agentId>.<secret>","scopes":[…]}
```

The key is shown **once**. Scopes are what makes a tool visible: an operation
whose security requirement needs a scope the agent lacks does not appear in
`tools/list`, and a call for it is rejected.

## 6. Connect an MCP client

The gateway speaks **Modern (2026-07-28)** only. Common desktop clients that still
speak Legacy (2025-11-25) cannot talk to it; use the MCP Java SDK, or a client
that supports the Modern revision.

### Java SDK client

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

McpSchema.DiscoverResult discover = client.discover();          // server/discover
McpSchema.ListToolsResult tools = client.listTools().list();    // tools/list
McpSchema.CallToolResult pet =
    client.tool("getPet").arguments(java.util.Map.of("petId", "1")).call(); // tools/call
```

### Raw HTTP

Modern is stateless JSON-RPC over one POST. For example:

```bash
curl -s -X POST localhost:8080/mcp/$GATEWAY_ID \
  -H "Authorization: Bearer $API_KEY" \
  -H 'Content-Type: application/json' \
  -H 'Accept: application/json, text/event-stream' \
  -H 'MCP-Protocol-Version: 2026-07-28' \
  -H 'Mcp-Method: tools/list' \
  -d '{"jsonrpc":"2.0","id":1,"method":"tools/list","params":{}}'
```

For a call, set `Mcp-Method: tools/call` and `Mcp-Name: <tool>`, and send
`params: {name: "...", arguments: {...}}`. The SDK client is the supported path;
the raw form is useful for debugging.

## 7. Inspect the result and the audit

```bash
curl -s "localhost:8080/api/v1/audit?gatewayId=$GATEWAY_ID" \
  -H "Authorization: Bearer $TOKEN" -H "X-Tenant-Id: $TENANT" | jq
```

Each row has the tool, caller, tenant, latency, outcome, and a SHA-256
`requestFingerprint` — never the arguments themselves.

## 8. Upstream credentials (optional)

By default, no credential is sent upstream. To inject a gateway-owned credential,
configure it in a properties file (or `SPRING_APPLICATION_JSON`), keyed by the
gateway id:

```yaml
gateway:
  credentials:
    "00000000-0000-0000-0000-00000000abcd":
      kind: BEARER          # BEARER, API_KEY_HEADER, API_KEY_QUERY, BASIC
      parameter-name: Authorization
      secret: ${UPSTREAM_TOKEN}
```

The calling agent's bearer token is never forwarded; only this configured
credential is injected.

## Troubleshooting

| Symptom | Likely cause |
|---|---|
| `401` on admin | Missing/expired JWT, or wrong `GATEWAY_JWT_SECRET` |
| `401` on MCP | Missing agent key, or the key is not `agentId.secret` |
| `404` on MCP | Gateway id does not exist, or belongs to another tenant |
| `403` | Disallowed `Origin`, or a mutated operation when `allow-mutating=false` |
| `429` / error result | Token bucket exhausted; check `gateway.rate-limit` and the retry hint |
| Tool missing from the list | The agent lacks the operation's required scope |
| Spec import rejected | Scheme/host not allowed, private/metadata address, or redirect into one |
| `503` style failure | Redis is down and the limiter fails closed by default |

## Running without Docker

The application's production profile expects PostgreSQL and Redis. In-repo tests
replace them with H2 and an in-memory limiter; `ApplicationSmokeTest` is the
executable reference for that wiring. For a real local run, use compose.
