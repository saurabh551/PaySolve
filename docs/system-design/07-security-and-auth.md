# 07. Security and Auth

The sections up to [Target design](#target-design) describe the code **today**.

> This is a demo. Do not deploy it publicly before fixing at least [A1](known-gaps.md#a1-roles-are-not-enforced), [A2](known-gaps.md#a2-anyone-can-get-an-admin-token) and [A3](known-gaps.md#a3-secrets-are-in-the-repository).

## Current state

| Control | Status |
|---|---|
| A valid token is required except for `/token`, Swagger UI and the OpenAPI definition | Working |
| Tokens expire after one hour | Working |
| Role checks | **Not enforced** ([A1](known-gaps.md#a1-roles-are-not-enforced)) |
| Real login | **Missing** ([A2](known-gaps.md#a2-anyone-can-get-an-admin-token)) |
| Secrets kept out of Git | **No** ([A3](known-gaps.md#a3-secrets-are-in-the-repository)) |
| HTTPS from gateway to dashboard | Working, but any certificate is accepted ([A6](known-gaps.md#a6-gateway-trusts-any-certificate)) |
| HTTPS from client to gateway | Missing ([A5](known-gaps.md#a5-gateway-uses-plain-http)) |

## Tokens

`JwtUtil` creates the token and signs it with HS256. The user is always `agent1`.

```json
{"sub": "agent1", "roles": ["ROLE_AGENT"], "iat": 1798043568, "exp": 1798047168}
```

For each request, `SecurityConfig` checks the signature and expiry. The gateway only passes the `Authorization` header along.

| Situation | Result |
|---|---|
| No token | 401 |
| Wrong signature or expired | 401, even on `/token` |
| Valid token | Allowed, whatever the role |

There is no logout or refresh token. Once issued, a token works until it expires.

## Roles

This is the intended design:

| Action | AGENT | SUPERVISOR | ADMIN |
|---|:-:|:-:|:-:|
| View transactions and the stream | Yes | Yes | Yes |
| View reports, analytics and chargebacks | No | Yes | Yes |
| Start refunds | No | Yes | Yes |

The rules have no effect today for three reasons:

1. `@EnableMethodSecurity` is missing, so Spring ignores `@PreAuthorize`.
2. The token already contains `ROLE_AGENT`, and `SecurityConfig` adds `ROLE_` again, giving `ROLE_ROLE_AGENT`.
3. `RefundController` has no `@PreAuthorize` rule.

All three must be fixed together. The code is in [A1](known-gaps.md#a1-roles-are-not-enforced).

## Other settings

- **CSRF protection is off.** This suits an API that uses bearer tokens, because browsers do not attach those automatically. Reconsider it if tokens move into cookies.
- **CORS is not configured.** The planned frontend avoids needing it by using one origin; see [Frontend](04-frontend.md#connecting-to-the-backend).
- **Certificates are self-signed**, so direct calls to the dashboard need `curl -k`.

## Target design

This is planned for Tracks 1, 4 and 7.

| Topic | Today | Target |
|---|---|---|
| Login | `/token` gives any role to anyone | Username and password, with BCrypt hashes |
| Who creates tokens | Dashboard | `auth-service` only |
| Who checks tokens | Dashboard | All three services; not the gateway |
| Signing | HS256, one shared secret | RS256, private and public key |
| Role comes from | The request | The `users` table |
| Secrets | In Git | Environment variables, with new values |

### Login

```mermaid
sequenceDiagram
    participant U as User
    participant A as auth-service
    participant DB as PostgreSQL
    participant S as Other services
    S->>A: GET /auth/jwks (public key)
    U->>A: POST /auth/login (username, password)
    A->>DB: Find the user
    A->>A: Check the BCrypt hash
    alt Correct
        A-->>U: JWT signed with the private key
    else Wrong
        A-->>U: 401
    end
    U->>S: Request + JWT
    S->>S: Check with the public key
```

Services keep a copy of the public key, so they don't call `auth-service` on every request.

### Rules for services

- **Every service checks tokens and roles itself.** On free hosting each one has a public address, so a request can bypass the gateway.
- **`resolution-service` passes on the user's token** when it calls `transaction-service`. The same role rules then apply.
- **Demo users are created only in development.** Online demo accounts get new passwords.
- **The login error is the same** for a wrong username and a wrong password, so it does not reveal which users exist.

### Still not covered

Tokens cannot be cancelled before they expire, and there are no refresh tokens or login attempt limits. These are accepted limits for a demo.
