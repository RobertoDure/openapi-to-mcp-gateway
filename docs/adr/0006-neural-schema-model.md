# ADR-0006: A neutral SchemaNode, with structural meta-schema validation

**Status:** accepted · **Date:** 2026-12-03

## Context

The core must reason about JSON Schema without depending on Jackson or
swagger-parser. The plan's escape hatch (JsonNode in the application layer) was
available if this cost more than ~1.5 days.

## Decision

Keep the sealed `SchemaNode` hierarchy (object, array, scalar, ref, union).
Parsing lives in the spec adapter, normalisation in the application, and
serialisation is a hand-written writer. Validate the serialised schema at the
edge through the `SchemaValidator` port.

## Consequences

- The escape hatch was not needed.
- `JsonSchemaMetaValidator` currently checks structural invariants (object, type,
  properties/oneOf). A full JSON Schema 2020-12 meta-schema validation is a
  documented follow-up; it is not claimed as done.
