# 02. Tech Stack

The first three tables show what is used **today**. The rest is planned; see the [build order](01-architecture.md#build-order).

## Dashboard service (`backend/dashboard/pom.xml`)

| Technology | Version | Used for in this project |
|---|---|---|
| Java | 21 | Language |
| Spring Boot | 4.0.1 | Application framework and dependency versions |
| Spring MVC | 7.0.2 * | REST controllers |
| Spring WebFlux (Reactor `Flux`) | 7.0.2 * | One streaming endpoint; the app itself runs on Spring MVC |
| Spring Security + OAuth2 Resource Server | 7.0.2 * | Validating JWTs on every request |
| JJWT | 0.11.5 | Creating JWTs in `JwtUtil` |
| Spring Data JPA / Hibernate | 7.2.0 (Hibernate) * | Reading transactions |
| MySQL Connector/J | 9.5.0 * | Database driver |
| springdoc-openapi | 2.5.0 | OpenAPI spec and Swagger UI |
| Tomcat | 11.0.15 * | Embedded web server |

\* Set by Spring Boot 4.0.1, not written in `pom.xml`.

## API gateway (`backend/api-gateway/pom.xml`)

| Technology | Version | Used for in this project |
|---|---|---|
| Java | 21 | Language |
| Spring Boot | 3.2.5 | Application framework |
| Spring Cloud | 2023.0.2 | Provides Spring Cloud Gateway |
| Spring Cloud Gateway | 4.1.4, set by Spring Cloud | Routing `/api/**` to the dashboard |
| Spring WebFlux | Set by Spring Boot | Non-blocking runtime for the gateway |

The two services are separate Maven projects, so they can use different Spring Boot versions. See [E5](known-gaps.md#e5-gateway-uses-an-old-spring-boot-version) for the gateway upgrade.

## Data and tools

| Technology | Version | Used for in this project |
|---|---|---|
| MySQL | Not pinned | Stores transactions |
| Maven | Not pinned; the dashboard also has a wrapper, `mvnw` | Building and running both services |
| GitHub Actions | | Runs Maven verify for the gateway and dashboard on every push |
| JUnit, MockMvc, Testcontainers | Managed by Spring Boot | Check role rules and start the dashboard against temporary MySQL |

## Planned backend changes

Versions are chosen when each track starts.

| Today | Target | Why | Track |
|---|---|---|:-:|
| MySQL | PostgreSQL on Supabase | Free, and the same database type in development and online | 3 |
| Tables created by hand | Flyway | Each service creates its own tables | 3 |
| `Double` for money | `BigDecimal` | Exact amounts | 3 |
| Demo tokens | BCrypt passwords in `auth-service` | Real login | 4 |
| HS256, shared secret | RS256, public key served as JWKS | Only one service can create tokens | 4 |
| One business service | `RestClient` between services | `resolution-service` checks payments | 6 |
| No health checks | Spring Boot Actuator | Know when a service is ready | 7 |
| Gateway on Spring Boot 3.2.5 | A supported version | Security updates | 7 |

## Planned hosting

| Technology | Used for | Track |
|---|---|:-:|
| Docker and Docker Compose | Starting everything with one command | 10 |
| Vercel | Frontend | 11 |
| Render | Gateway and three services | 11 |
| Supabase | PostgreSQL: one project for development, one for the live site | 3, live in 11 |

## Frontend (`frontend/package.json`), planned

This is the chosen stack. The folder does not exist yet.

| Technology | Version | Will be used for |
|---|---|---|
| React / React DOM | ^19.2 | UI library |
| TypeScript | ~6.0 | Static typing |
| Vite | ^8.2 | Dev server (port 5173) and production bundler |
| @vitejs/plugin-react | ^6.0 | React support (JSX, fast refresh) in Vite |
| Tailwind CSS + @tailwindcss/vite | ^4.3 | Utility-first styling |
| react-router-dom | ^7.18 | Client-side routing, protected routes |
| axios | ^1.19 | HTTP client with a request interceptor that attaches the JWT |
| recharts | ^3.10 | Payment status chart on the summary page |
| ESLint (+ typescript-eslint, react-hooks, react-refresh plugins) | ^10 | Linting (`npm run lint`) |

[Frontend](04-frontend.md) explains how these fit together.
