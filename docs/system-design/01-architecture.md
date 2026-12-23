# 01. Architecture

This document shows two designs:

- **Today:** what the code does now, a gateway and one service.
- **Target:** the microservices design the project is moving to. It is not built yet.

## Purpose and scope

Support staff need one place to find a customer's payment, see its status, act on refunds and chargebacks, and export reports.

| Feature | Today | Target |
|---|---|---|
| Transaction search, stream, reports | Real data | Real data, with combined filters and pagination |
| Refunds and chargebacks | Mock data | Saved, with rules |
| Login | Demo token for any role | Username and password |
| User interface | None | React frontend |
| Hosting | One computer | Public link |

**Not included:** moving real money, or creating transactions through the API.

## Today

```mermaid
flowchart LR
    C["curl, Postman"] -->|"HTTP, /api/**"| G["API Gateway<br/>:8081"]
    G -->|"HTTPS, /api removed"| D["Dashboard Service<br/>:8080"]
    D -->|JPA| M[("MySQL<br/>:3306")]
```

The dashboard creates tokens, checks them, and holds all the business logic. The gateway only forwards requests.

## Target

```mermaid
flowchart TB
    B["React frontend"] -->|"/api/**"| G["API Gateway<br/>:8081"]
    G --> A["auth-service<br/>:8082"]
    G --> T["transaction-service<br/>:8080"]
    G --> R["resolution-service<br/>:8083"]
    R -->|"Is this payment refundable?"| T
    A --> DB[("Supabase PostgreSQL<br/>one schema per service")]
    T --> DB
    R --> DB
```

| Component | Responsibility | Gateway paths |
|---|---|---|
| Frontend | Screens for agents and supervisors | |
| API Gateway | One entry point; forwards requests and gives each one an ID | `/api/**` |
| `auth-service` | Users, login, creating tokens | `/api/auth` |
| `transaction-service` | Search, stream, reports, payment counts | `/api/transactions`, `/api/reactive`, `/api/reports`, `/api/analytics` |
| `resolution-service` | Refunds and chargebacks | `/api/refunds`, `/api/chargebacks` |

`transaction-service` is today's `dashboard`, renamed.

### Rules

1. A service never reads another service's tables. It asks over HTTP.
2. Only `auth-service` can create tokens. Every service checks them.
3. Each service has its own tables, migrations, tests and Dockerfile.
4. All services stay in one Git repository.

### Example: starting a refund

```mermaid
sequenceDiagram
    participant U as Supervisor
    participant G as Gateway
    participant R as resolution-service
    participant T as transaction-service
    participant DB as PostgreSQL
    U->>G: POST /api/refunds/1 + JWT
    G->>R: POST /refunds/1 + JWT
    R->>R: Check token and role
    R->>T: GET /transactions/1 + same JWT
    alt No answer in time
        R-->>U: 503, nothing saved
    else Unknown transaction
        R-->>U: 404
    else Payment did not succeed
        R-->>U: 409
    else Payment succeeded
        R->>DB: INSERT refund (transaction_id is unique)
        alt Already refunded
            R-->>U: 409
        else Saved
            R-->>U: 201
        end
    end
```

The unique rule in the database blocks a double refund even when two requests arrive together.

## Design decisions

| Decision | Benefit | Cost |
|---|---|---|
| Three services, not more | Real microservices that one person can manage | Reports and transactions still share a service |
| Refunds and chargebacks together | Both resolve payment problems, and both are mock data today, so nothing needs migrating | They cannot be scaled separately |
| One database server, one schema per service | Clear ownership on a free plan | If the server stops, every service is affected |
| Every service checks tokens | A service is safe even if called directly | The same security setup in three places |
| RS256 tokens | Services check tokens without being able to create them | Keys must be managed |
| Direct HTTP calls between services | Simple to build and follow | A refund fails while `transaction-service` is down |
| No service registry, config server or message broker | Less to run and host | Addresses are set by hand in environment variables |

## Build order

"Track" numbers in these documents refer to this list.

| Part | Track | Result |
|---|:-:|---|
| Backend | 1 | Clean repository, roles work |
| | 2 | Tests and GitHub Actions |
| | 3 | PostgreSQL on Supabase, with Flyway |
| | 4 | `auth-service` with a real login |
| | 5 | `transaction-service`: clear errors, fast queries |
| | 6 | `resolution-service`: real refunds and chargebacks |
| | 7 | Timeouts, health checks, audit logs, gateway upgrade |
| Frontend | 8 | Login and transaction pages |
| | 9 | All other pages |
| Deployment | 10 | Docker |
| | 11 | Public link |
| | 12 | Demo video and final documents |
