# ADR-0009: Jackson 2 in the persistence adapter

**Status:** accepted · **Date:** 2026-12-03

## Context

The spec adapter already brings Jackson 2 through swagger-parser. The
persistence adapter must round-trip `SchemaNode` trees through jsonb columns.

## Decision

Use Jackson 2 in `gateway-adapter-out-persistence` for the schema/operation
codec. The core still has no Jackson dependency; the ArchUnit rules prove it.

## Consequences

- One extra declared dependency at an edge, version-pinned in the parent.
- A future parser migration to Jackson 3 can collapse this.
