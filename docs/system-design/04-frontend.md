# 04. Frontend

> **Status: planned.** There is no `frontend/` folder yet. It is built in Tracks 8 and 9, after the backend, so this design uses the [target API](06-api-reference.md#planned-api) rather than today's. Versions are in [Tech stack](02-tech-stack.md#frontend-frontendpackagejson-planned).

## Pages

| Route | Page | Roles | API calls | Track |
|---|---|---|---|:-:|
| `/login` | Username and password | Public | `POST /auth/login` | 8 |
| `/transactions` | Table with filters and pagination | All | `GET /transactions` | 8 |
| `/transactions/:id` | Details, with a refund button for supervisors and admins | All | `GET /transactions/{id}`, `POST /refunds/{id}` | 8, refund in 9 |
| `/chargebacks` | Chargeback table, with status changes | SUPERVISOR, ADMIN | `GET /chargebacks`, `PATCH /chargebacks/{id}` | 9 |
| `/summary` | Count cards and a payment status chart | SUPERVISOR, ADMIN | `GET /analytics/summary`, `GET /refunds/summary`, `GET /chargebacks/summary` | 9 |
| `/reports` | Daily, weekly and monthly downloads | SUPERVISOR, ADMIN | `GET /reports/...` | 9 |
| `/stream` | Transactions appearing one per second | All | `GET /reactive/transactions/stream` | 9 |

`/` redirects to `/transactions`.

## Folder structure

```
frontend/
├── index.html
├── package.json
├── vite.config.ts
└── src/
    ├── main.tsx            entry point
    ├── App.tsx             routes
    ├── index.css           @import "tailwindcss";
    ├── api/                axios client and one file per API area
    ├── auth/               AuthContext, ProtectedRoute
    ├── components/         layout, table, status badge, chart
    ├── pages/              one file per route
    └── types/              Transaction, Refund, Chargeback, Summary
```

## Connecting to the backend

The browser calls `/api/...` on its own address, and Vite forwards those requests to the gateway. The browser sees a single origin, so the backend needs no CORS setup in development.

```ts
// vite.config.ts
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    proxy: { '/api': 'http://localhost:8081' },
  },
})
```

```ts
// src/api/client.ts
import axios from 'axios'

export const api = axios.create({ baseURL: '/api' })

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('token')
  if (token && config.url !== '/auth/login') {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})
```

The interceptor skips the login path because Spring Security rejects an expired token on every path, including public ones. Sending an old token would block logging in again.

## Login and roles

```mermaid
flowchart LR
    L["/login"] -->|"POST /auth/login"| S["Save JWT in<br/>sessionStorage"] --> P{"ProtectedRoute"}
    P -->|"No token"| L
    P -->|"Role not allowed"| N["No access page"]
    P -->|"Allowed"| R["Page"]
```

- A wrong password returns 401. Show the message on the login page.
- The role is in the token's `roles` claim, for example `["ROLE_AGENT"]`.
- On a 401 from any other request, clear the token and go to `/login`. On a 403, show the "no access" page.
- `sessionStorage` is cleared when the tab closes, but scripts on the page can read it, so avoid inserting raw HTML.
- Hiding a page or button is for convenience only. The backend must enforce roles, which Track 1 fixes ([A1](known-gaps.md#a1-roles-are-not-enforced)).

## API details that affect the UI

| API behaviour | What the frontend should do |
|---|---|
| Transactions arrive in pages | Keep the page and filters in the URL, so a refresh keeps them |
| A second refund returns 409 | Show "This payment was already refunded" |
| A service that is down returns 503 | Show "Try again shortly", and keep the rest of the page working |
| Summary counts come from two services | Load them separately, so one failure does not hide the other |
| Dates have no time zone, e.g. `2026-12-21T16:32:28` | Send dates in the same format. Avoid `toISOString()`, which converts to UTC |
| Reports need a token | Download with axios (`responseType: 'blob'`), not a plain link |
| The stream needs a token | Read it with `fetch`; the browser's `EventSource` cannot send an `Authorization` header |
| Free hosting sleeps when unused | Show "Waking up the server" when the first request is slow |

Every page needs loading, empty and error states.

## Chart

The summary page uses a recharts bar chart of successful, failed and pending payments, from `successCount`, `failureCount` and `pendingCount`. A monthly chart would need a new backend endpoint, because the API returns only overall totals.

## Online

Vercel serves the built files and forwards `/api` to the gateway with a rewrite. The browser still sees one origin, so CORS is not needed. Test the stream page online, because hosting proxies can delay or cut streams.
