# ADR-0008: Admin OpenAPI docs deferred (Swagger Core conflict)

**Status:** accepted · **Date:** 2026-12-03

## Context

The stack pins springdoc-openapi 3.2.1 for the admin API. springdoc 3 depends on
Swagger Core 3.0.0. swagger-parser 2.1.49 (spec import) is compiled against
Swagger Core 2.2.x and calls `Yaml.mapper()`, which Core 3 no longer has. Both
live in the same Spring Boot process, so the runtime classpath has one version.

## Decision

Do not ship a context that fails at runtime. Remove springdoc from the runtime
for v1. The admin surface is documented in the README and the controllers are
plain DTO-only MVC. Revisit when swagger-parser supports Core 3 or a parser with
Core 3 compatibility is adopted.

## Consequences

- No `/v3/api-docs` or Swagger UI in v1; this is an honest gap, not an accident.
- Spec import works, which is the product's core.
