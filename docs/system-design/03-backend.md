# 03. Backend

The backend today is a gateway and one service, the dashboard. [Target services](#target-services) shows how it will be split.

## API gateway

The gateway has no custom code beyond its main class. One route in `backend/api-gateway/src/main/resources/application.yml` does all the work:

| Setting | Value | Effect |
|---|---|---|
| Predicate | `Path=/api/**` | Only paths starting with `/api` are forwarded; others get 404 |
| Filter | `StripPrefix=1` | `/api/transactions` becomes `/transactions` |
| Target | `https://localhost:8080` | The dashboard service |

## Dashboard service

The gateway uses `com.paysolve.gateway`. Dashboard code is in `backend/dashboard/src/main/java/com/paysolve/dashboard/`:

| Package | Contents |
|---|---|
| `config` | `SecurityConfig` (JWT validation), `OpenApiConfig` (API title and bearer scheme) |
| `controller` | REST endpoints |
| `service` | Business logic |
| `repository` | `TransactionRepository`, the only repository |
| `entity` | `Transaction` (stored in MySQL) and four plain Java classes |
| `util` | `JwtUtil`, which creates tokens |

### How a request moves through the code

```mermaid
flowchart LR
    F["Security filter chain"] --> CT[Controller] --> SV[Service] --> RP[Repository] --> DB[(MySQL)]
    CT --> A["AuditService<br/>(console)"]
```

| Controller | Endpoints | Service | Data |
|---|---|---|---|
| `AuthController` | `/token` | None, uses `JwtUtil` | None |
| `TransactionController` | `/transactions`, `/transactions/{id}` | `TransactionService` | MySQL |
| `ReactiveTransactionController` | `/reactive/transactions/stream` | None, uses the repository directly | MySQL |
| `ReportController` | `/reports/daily`, `/weekly`, `/monthly` | `ReportService` → `TransactionService` | MySQL |
| `AnalyticsController` | `/analytics/summary` | `AnalyticsService` → transaction, refund and chargeback services | MySQL + mock |
| `RefundController` | `/refunds/{transactionId}` | `RefundService` | Mock |
| `ChargebackController` | `/chargebacks` | `ChargebackService` | Mock |

### Behaviour worth knowing

- **Filters:** `TransactionController` checks date range, payment method, email, status, then merchant, and uses only the first one it finds.
- **Where filtering happens:** email and status are filtered in SQL. Date, payment method and merchant are filtered in Java after loading the whole table.
- **Reports:** `ReportService` picks the date range; `ReportController` builds the CSV text.
- **Streaming:** the transactions are loaded once and sent one per second as Server-Sent Events, then the stream closes. New rows are not included.
- **Audit:** every controller except the auth and streaming ones calls `AuditService`, which prints a line to the console.

## Target services

This is planned, not built. The [architecture](01-architecture.md#target) explains why the services are split this way.

| Today | Moves to | Track |
|---|---|:-:|
| `AuthController`, `JwtUtil`, `User` | `auth-service`, rewritten with a real login | 4 |
| Transaction, stream, report and analytics classes | Stay; `dashboard` is renamed `transaction-service` | 5 |
| Refund and chargeback classes | `resolution-service` | 6 |
| `AuditService`, `AuditLog` | A copy in each service, saved to its own table | 7 |
| `SecurityConfig` | A version in each service that checks tokens with the public key | 4, 6 |

The target folders:

```
PaySolve/
├── .github/workflows/        Track 2
├── backend/
│   ├── api-gateway/          exists
│   ├── auth-service/         Track 4
│   ├── transaction-service/  today's dashboard, renamed in Track 5
│   └── resolution-service/   Track 6
├── frontend/                 Track 8
├── docs/                     exists
├── docker-compose.yml        Track 10
├── .env.example              Track 3, setting names only
├── .gitignore                exists
└── README.md                 exists
```

Create each folder when its track starts, not before.

Each service keeps today's package layout: `config`, `controller`, `service`, `repository`, `entity`. Three packages are added:

| Package | Contents |
|---|---|
| `dto` | Request and response objects, so database classes are never returned directly |
| `error` | One `@RestControllerAdvice` class that gives every error the same JSON format |
| `client` | Only in `resolution-service`: calls to `transaction-service`, with a timeout |

## Adding a feature

1. Decide which service owns the data. Only that service may read or change it.
2. Add a Flyway migration for any table change. Until Track 3, update the SQL in [Data model](05-data-model.md#create-the-table).
3. Put the rules in a service class, and keep the controller thin.
4. Add a role rule and tests, including one for a role that is not allowed.
5. Add the route to the gateway if the path is new.
6. Update the [API reference](06-api-reference.md) and [data model](05-data-model.md).

## Tests

`RoleAccessTest` checks ten requests with no token and with each of the three roles. `DashboardApplicationTests` starts MySQL 8.4 in Docker and checks that the dashboard connects to the temporary database.

The [backend workflow](../../.github/workflows/backend.yml) runs Maven verify for each backend application on every push.
