# 08. Infrastructure and Ops

The applications run locally. GitHub Actions builds and tests both backend applications on every push. Docker Compose and cloud deployment are planned in [Target setup](#target-setup).

## Services

| Service | Address | Start order |
|---|---|:-:|
| MySQL | `localhost:3306` | 1 |
| Dashboard | `https://localhost:8080` | 2 |
| Gateway | `http://localhost:8081` | 3 |

## Run it locally

You need Java 21, Maven and MySQL.

First, create the table and demo data with the SQL in [Data model](05-data-model.md#create-the-table). Then, from the repository root:

```bash
# Dashboard, in one terminal
cd backend/dashboard && mvn spring-boot:run

# Gateway, in a second terminal
cd backend/api-gateway && mvn spring-boot:run
```

Check that all three work together. This should print a JSON list of transactions:

```bash
TOKEN=$(curl -s "http://localhost:8081/api/token?role=SUPERVISOR")
curl -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/transactions
```

## Configuration

Dashboard settings are in `backend/dashboard/src/main/resources/application.properties`. Environment variables override them:

| Environment variable | Default |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/paymentbackend_dashboard` |
| `SPRING_DATASOURCE_USERNAME` | `root` |
| `SPRING_DATASOURCE_PASSWORD` | `root` |
| `SERVER_PORT` | `8080` |

- If you change the dashboard's port, also change the route in `backend/api-gateway/src/main/resources/application.yml`.
- The JWT secret is written in the Java code, so it cannot be changed this way yet ([A3](known-gaps.md#a3-secrets-are-in-the-repository)).
- The dashboard's certificate is in `keystore.p12` and is valid until January 2036.

## Build

Run in `backend/dashboard/` or `backend/api-gateway/`:

```bash
mvn clean package      # creates target/<name>-0.0.1-SNAPSHOT.jar
java -jar target/dashboard-0.0.1-SNAPSHOT.jar
```

Keep Docker running for the dashboard tests. Testcontainers starts a temporary MySQL 8.4 database. The dashboard still uses local MySQL when you run the app.

## Logs

Both services log to the console only. The dashboard also prints:

- every SQL statement, because `spring.jpa.show-sql=true`
- audit lines, such as `AUDIT LOG -> Action: VIEW_CHARGEBACKS, User: supervisor`

There are no health checks or metrics.

## Troubleshooting

| Symptom | Likely cause |
|---|---|
| Dashboard fails with a database connection error | MySQL is stopped, or the login is wrong |
| `Table 'paymentbackend_dashboard.transactions' doesn't exist` | The [table SQL](05-data-model.md#create-the-table) has not been run |
| `Port 8080 was already in use` | Another process has the port |
| 401 on every call | The token is missing or older than one hour |
| 404 from port 8081 | The path is missing `/api` |
| 500 from port 8081 while 8080 does not respond | The dashboard is not running |
| Certificate error on port 8080 | The certificate is self-signed; use `curl -k` |
| Empty transaction list | The [demo data SQL](05-data-model.md#demo-data) has not been run |

## Target setup

This is planned. Track numbers refer to the [build order](01-architecture.md#build-order).

### On your computer

| Service | Port |
|---|---|
| `transaction-service` | 8080 |
| Gateway | 8081 |
| `auth-service` | 8082 |
| `resolution-service` | 8083 |
| Frontend | 5173 |

- Services use plain HTTP between themselves locally, so the self-signed certificates are no longer needed.
- The frontend needs Node.js 22.13 or later in the 22.x line.
- The database is the Supabase development project, so you need an internet connection.
- From Track 10, `docker compose up` starts all the applications.

### Supabase projects

| Project | Used for |
|---|---|
| `paysolve-dev` | Development; safe to break |
| `paysolve-live` | The public link; demo data only |

The free plan allows two active projects. Automated tests use neither: Testcontainers starts a temporary PostgreSQL.

### Configuration

Addresses, ports and secrets come from environment variables:

| Setting | Used by |
|---|---|
| Port | All four applications |
| Database address, user and password | The three services |
| Private signing key | `auth-service` only |
| Public key (JWKS) address | The three services |
| Addresses of the three services | Gateway |
| Address of `transaction-service` | `resolution-service` |

### Health, logs and failures

- Each application has a health check (Spring Boot Actuator).
- The gateway gives each request an ID, and every service includes it in its logs.
- Calls between services have a timeout. If `transaction-service` is down, a refund returns 503 and saves nothing.

### Online

```mermaid
flowchart LR
    U[Browser] -->|HTTPS| V["Vercel<br/>frontend"]
    V -->|"/api rewrite"| G["Render<br/>gateway"]
    G --> S["Render<br/>3 services"]
    S --> DB[("Supabase<br/>PostgreSQL")]
```

GitHub Actions builds and tests every push, and only passing versions are deployed.

**Free plan limits**, checked on 24 December 2026. Check them again before deploying: [Render](https://render.com/docs/free), [Supabase](https://supabase.com/pricing).

| Limit | What it means |
|---|---|
| Render services sleep after 15 minutes without traffic and take about a minute to wake | The first request may be slow or fail |
| 750 free hours a month, shared by all Render services | Four services cannot stay awake all month |
| 512 MB of memory and 0.1 CPU per Render service | Java starts slowly; limit its memory |
| Free Render services cannot receive private traffic | Each service has a public address and must check tokens |
| Supabase pauses a project after a week without activity | Open the site a day before a demo |
| 500 MB per Supabase database | Keep large test data in the development project, and check its size |
| Supabase's free direct connection is IPv6 only | Use the shared pooler in session mode |

Also make sure the tables are not exposed through Supabase's automatic data API.
