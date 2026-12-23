# PaySolve

**Track, resolve and report on payments.**

A Java backend that lets a payment company's support team look up transactions, start refunds, review chargebacks, and download reports. It has two Spring Boot services: an **API gateway** that routes requests, and a **dashboard service** that checks JWTs and holds the business logic.

This is a demonstration project. Transactions come from MySQL; refunds and chargebacks are mock data.

## What it does

| Feature | Endpoint | Data |
|---|---|---|
| Issue a demo JWT | `GET /token` | Generated |
| List, filter and view transactions | `GET /transactions`, `GET /transactions/{id}` | MySQL |
| Stream transactions, one per second | `GET /reactive/transactions/stream` | MySQL |
| Daily, weekly and monthly CSV reports | `GET /reports/{daily,weekly,monthly}` | MySQL |
| Status counts | `GET /analytics/summary` | MySQL + mock |
| Start a refund | `POST /refunds/{transactionId}` | Mock |
| List chargebacks | `GET /chargebacks` | Mock |

## Architecture

```mermaid
flowchart LR
    C[Client] -->|"HTTP :8081, /api/**"| G["API Gateway<br/>Spring Cloud Gateway"]
    G -->|"HTTPS :8080, /api removed"| D["Dashboard Service<br/>Spring MVC + Security"]
    C -.->|"HTTPS :8080, direct"| D
    D -->|JPA| M[(MySQL)]
```

The gateway passes the `Authorization` header through unchanged. Only the dashboard validates tokens.

**Next:** the dashboard will be split into three services (`auth-service`, `transaction-service` and `resolution-service`) on PostgreSQL (Supabase), with a React frontend and a public link. See the [target architecture](docs/system-design/01-architecture.md#target) and [build order](docs/system-design/01-architecture.md#build-order).

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Dashboard | Spring Boot 4.0.1, Spring MVC, Reactor `Flux` for streaming |
| Gateway | Spring Boot 3.2.5, Spring Cloud Gateway (2023.0.2) |
| Security | Spring Security OAuth2 Resource Server, JJWT, HS256 |
| Data | MySQL, Spring Data JPA |
| API docs | springdoc-openapi (Swagger UI) |
| Build | Maven |
| Frontend (planned) | React 19, TypeScript, Vite, Tailwind CSS |

## Project structure

```
PaySolve/
├── backend/
│   ├── api-gateway/    routes requests
│   └── dashboard/      tokens and business logic
├── docs/               user stories and system design
└── README.md
```

## Run it locally

You need Java 21, Maven, MySQL, and ports 8080 and 8081 free. Run these commands from the repository root.

**1. Create the database and add demo data**

Open MySQL with `mysql -u root -p`, then paste the SQL from [Data model](docs/system-design/05-data-model.md#create-the-table).

The app connects as `root` / `root`. To use another login, set these before starting the dashboard:

```bash
export SPRING_DATASOURCE_USERNAME=your_user
export SPRING_DATASOURCE_PASSWORD=your_password
```

**2. Start the dashboard** at `https://localhost:8080`

```bash
cd backend/dashboard && mvn spring-boot:run
```

**3. Start the gateway** in a second terminal, at `http://localhost:8081`

```bash
cd backend/api-gateway && mvn spring-boot:run
```

**4. Get a token and call the API**

```bash
TOKEN=$(curl -s "http://localhost:8081/api/token?role=SUPERVISOR")

curl -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/transactions
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8081/api/transactions?paymentMethod=UPI"
curl -X POST -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/refunds/1
```

When calling the dashboard directly, use `https`, drop `/api`, and add `-k` because the certificate is self-signed.

## Roles

| Endpoint | AGENT | SUPERVISOR | ADMIN |
|---|:-:|:-:|:-:|
| Transactions and stream | Yes | Yes | Yes |
| Reports, analytics, chargebacks | No | Yes | Yes |
| Refunds | No | Yes | Yes |

> **This is the intended design, not the current behaviour.** Any valid token can currently call every endpoint. The cause and a tested fix are in [Known Gaps](docs/system-design/known-gaps.md#a1-roles-are-not-enforced).

## Documentation

| Document | What it answers |
|---|---|
| [User stories](docs/USER_STORIES.md) | Who uses it, and what do they need? |
| [01 Architecture](docs/system-design/01-architecture.md) | What are the parts today, and what is the target? |
| [02 Tech stack](docs/system-design/02-tech-stack.md) | Which technologies and versions are used, and for what? |
| [03 Backend](docs/system-design/03-backend.md) | How is the Java code organised? |
| [04 Frontend](docs/system-design/04-frontend.md) (planned) | How will the React app be built? |
| [05 Data model](docs/system-design/05-data-model.md) | What is stored, and what is mocked? |
| [06 API reference](docs/system-design/06-api-reference.md) | How do I call each endpoint? |
| [07 Security and auth](docs/system-design/07-security-and-auth.md) | How do tokens and roles work? |
| [08 Infrastructure and ops](docs/system-design/08-infrastructure-and-ops.md) | How do I run, configure and troubleshoot it? |
| [Known gaps](docs/system-design/known-gaps.md) | What is unfinished, and how do I fix it? |

## Author

Saurabh Soni, CSE, NIT Durgapur
