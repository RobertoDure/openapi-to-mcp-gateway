# ADR-0004: Grouping and search over ever-longer tool lists

**Status:** accepted · **Date:** 2026-12-03

## Context

Tool-selection quality degrades as the tool list grows. A 400-operation spec
produces 400 tools, far beyond a sensible context budget.

## Decision

Estimate the surface at `ceil((name + description + schema) / 4)` tokens. Under
`gateway.tools.max-surface-tokens`, expose one tool per operation. Over it, group
by first tag into composite tools with an `operation` enum and an `arguments`
object, and add `search_operations`.

## Consequences

- Measured: Petstore 19 ops → 19 tools, 1,901 tokens (flat).
- A synthetic 400-op spec → 5 tools, 1,308 tokens (grouped).
- Invocation resolves either shape in `SurfacePlan.resolve`; the core sees only
  an `Operation`.
