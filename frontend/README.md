# Admin console (React)

The gateway's admin UI. It is a React 19 + TypeScript single-page app built with
Vite and served by Spring Boot at `/admin/`.

## Stack

- **React 19** and **React Router 7** (`/overview`, `/gateways`, `/agents`, `/audit`).
- **TanStack Query 5** for server state, caching, invalidation, and retries.
- **React Hook Form + Zod** for typed, validated forms.
- **lucide-react** icons, no icon font or CDN.
- Plain CSS with design tokens and a dark theme; no external fonts.
- **Vitest + Testing Library** for unit tests.

## Development

```bash
cd frontend
npm install
npm run dev
```

Vite serves at http://localhost:5173/admin/ and proxies `/api`, `/actuator` and
`/mcp` to http://localhost:8080. The Spring app must be running for data; the
console will show the Connection dialog until a tenant is configured.

The **Connection** dialog needs an admin JWT (when security is enabled) and a
tenant id. Both are stored in `localStorage`; use a short-lived token on shared
machines.

## Build and integration

```bash
npm run build     # tsc + vite build into gateway-bootstrap/target/classes/static/admin
npm run lint
npm test
```

The Maven build runs the same steps through `frontend-maven-plugin` (Node
v22.14.0) before resources are processed, so `./mvnw verify` from the repository
root builds the console and packages it inside the boot jar. Vite's `base` is
`/admin/`, and `WebMvcConfig` falls back to `index.html` for deep links without
shadowing hashed asset requests.

## Structure

```
src/
  App.tsx                 router, providers, query client
  components/             layout, UI primitives, feature components
  context/                Connection, Theme, Toast providers
  hooks/                  queries and mutations
  lib/                    typed API client, types, formatting, storage
  pages/                  Overview, Gateways, Agents, Audit
  styles/global.css       tokens, layout, components, dark theme
  test/                   Vitest setup and unit tests
```
