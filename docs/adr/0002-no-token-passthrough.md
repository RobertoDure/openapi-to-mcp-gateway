# ADR-0002: No token passthrough

**Status:** accepted · **Date:** 2026-12-03

## Context

The MCP authorization specification forbids forwarding the client's bearer token
to an upstream API. A gateway that forwards it turns every upstream into a
confused deputy and leaks the caller's credential.

## Decision

The edge authenticates the caller and passes a `CallerIdentity` (agent, tenant,
scopes) inward. It never passes the token. Upstream credentials are configured
per gateway and injected by `CredentialInjector` implementations after the
`UpstreamRequest` is built.

## Consequences

- `InvokeToolCommand` has no token field, so the core cannot forward one.
- The only `Authorization` header on an upstream request is the gateway-owned one.
- Test `theGatewayOwnCredentialIsInjectedNeverTheCallerToken` pins the behaviour.
