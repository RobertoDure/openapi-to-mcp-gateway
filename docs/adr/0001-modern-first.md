# ADR-0001: Modern protocol first, Legacy deferred

**Status:** accepted · **Date:** 2026-12-03

## Context

The MCP revisions 2025-11-25 (Legacy) and 2026-07-28 (Modern) are not
interoperable. The gateway must eventually serve both, but the interesting work —
spec import, tool derivation, execution, quotas — is identical.

## Decision

Implement Modern first. The transport adapter is isolated behind
`McpEndpoint` and `GatewayServerRegistry`; the application core has no MCP types.
Legacy is a second adapter, not a fork.

## Consequences

- One protocol is production-ready now; Legacy remains on the roadmap.
- The Open/Closed claim is testable: a Legacy adapter must not require core edits.
- The README states Modern-only rather than overclaiming.

## Alternatives

Serve Legacy behind a separate deployment: rejected because it doubles the
operational surface for no protocol benefit.
