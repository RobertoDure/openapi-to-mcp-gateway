# Spike 0001 — MCP integration

**Date:** 2026-12-03 · **Status:** complete

## Question

Can Spring AI 2.1.0 + MCP Java SDK 2.2.0 host N Modern servers at N paths in one
Spring Boot 4.2.0 context, with a real client completing discover/list/call?

## Versions verified on Maven Central

| Artifact | Version |
|---|---|
| spring-boot-starter-parent | 4.2.0 |
| spring-ai-bom / mcp-spring-webmvc | 2.1.0 |
| io.modelcontextprotocol.sdk:mcp | 2.2.0 |
| Java | 17.0.21 (Temurin) |

## Findings

1. The Modern server (`io.modelcontextprotocol.modern.server.McpServer`) is
   stateless and implements `McpRequestManager`, so one instance per gateway is
   cheap.
2. Spring AI's `WebMvcModernServerTransport` takes a `McpRequestManager` and
   exposes a `RouterFunction`. Its endpoint path is fixed, so a custom router
   selects the transport by gateway id and delegates.
3. Building the server requires only `serverInfo`, a JSON mapper, and a
   `ToolsFeature` over a `McpSyncToolRepository`.
4. A real `HttpClientMcpTransport` client completed `server/discover`,
   `tools/list`, and `tools/call` against `/mcp/gw1` in the spike.
5. The SDK's default `HmacRequestStateCodec` warns without a shared secret;
   the registry accepts one from configuration.

## Decision

Option A (ADR-0005). Option B (one server with credential-based gateway
selection) was rejected: it mixes gateway identity with authentication and
defeats per-gateway eviction.
