# ADR-0005: Per-gateway Modern servers behind one router (Option A)

**Status:** accepted · **Date:** 2026-12-03

## Context

One gateway hosts many tenant gateways, each at `/mcp/{gatewayId}`. The MCP SDK
2.2.0 Modern server is stateless and request-manager shaped; Spring AI 2.1.0
provides a WebMvc transport per server.

## Decision

Option A: build one `io.modelcontextprotocol.modern.server.McpServer` and one
`WebMvcModernServerTransport` per gateway, keep them in a bounded LRU
`GatewayServerRegistry`, and dispatch a single Spring MVC router to the right
transport. The registry rebuilds when the gateway's spec hash or timestamp
changes and evicts on delete.

## Evidence

The Phase 0 spike and `McpRoundTripTest` use a real SDK client to complete
`server/discover`, `tools/list`, and `tools/call` against two gateways. A
50-cycle create/acquire/delete loop keeps the registry at its cap.

## Consequences

- No forking of Spring AI; the SDK owns protocol semantics.
- SDK types are confined to `gateway-adapter-in-mcp` (an ArchUnit rule).
- Multiple gateways share one Tomcat; a slow gateway cannot be isolated by
  process, only by the upstream timeout.
