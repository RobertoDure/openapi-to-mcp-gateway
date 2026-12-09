# ADR-0007: SSRF guard by resolve-then-validate, per hop

**Status:** accepted · **Date:** 2026-12-03

## Context

Spec import fetches a user-supplied URL server-side. The attack surface is
loopback, private networks, the cloud metadata service, non-HTTP schemes, and
redirects into any of those.

## Decision

- Allow only http/https.
- Enforce an optional host-suffix allow-list.
- Resolve the host and reject any address that is any-local, loopback,
  link-local (including 169.254.169.254), multicast, site-local, CGNAT, or
  unique-local IPv6.
- Do not follow redirects automatically; validate every hop and cap redirects.
- Cap document size and timeout.

## Consequences

- The security matrix passes: metadata, loopback, redirect-to-metadata, file and
  gopher schemes are rejected.
- **Residual risk:** validation happens before the connection, not pinned into
  the connect call. A hostile DNS server could rebind in that window. Pinning
  through a filtered Reactor Netty resolver is the follow-up.
