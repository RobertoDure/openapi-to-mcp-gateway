# ADR-0003: WebClient/WebFlux for upstream fan-out

**Status:** accepted · **Date:** 2026-12-03

## Context

A tool call may wait on a slow upstream. Blocking a Tomcat request thread is
acceptable at low concurrency but becomes the first bottleneck under agent bursts.

## Decision

Use WebFlux `WebClient` inside `WebMvcUpstreamInvoker` at the external adapter.
The core returns plain `UpstreamResponse` values, so it stays framework-free.
Per-call timeouts are carried on the request.

## Consequences

- Upstream calls are non-blocking at the client; the adapter blocks only at its
  own boundary (`invoke` is a blocking port by design).
- The core remains testable without Reactor.
