# Known Gaps

Each issue has an ID, so you can use it in a commit message, for example `Fix A1: enforce roles`.

A1 to E4 were found by reading the code and calling every endpoint on 23 December 2026, at commit `894da06`. E5 and F1 were added on 24 December 2026.

| Category | Topic |
|---|---|
| [A](#a-security) | Security |
| [B](#b-api-behaviour) | API behaviour |
| [C](#c-data-and-storage) | Data and storage |
| [D](#d-performance) | Performance |
| [E](#e-tests-and-cleanup) | Tests and cleanup |
| [F](#f-frontend) | Frontend |
| [G](#g-showcase-material) | Showcase material |

## All issues

**Priority:** High = fix before showing the project, Medium = should fix, Low = nice to fix.
**Size:** S = a few lines, M = several files, L = a new feature.
**Track:** when it is fixed, from the [build order](01-architecture.md#build-order).

| ID | Issue | Priority | Size | Track | Done |
|---|---|---|---|:-:|:-:|
| [A1](#a1-roles-are-not-enforced) | Roles are not enforced | High | S | 1 | [ ] |
| [A2](#a2-anyone-can-get-an-admin-token) | Anyone can get an ADMIN token | High | L | 4 | [ ] |
| [A3](#a3-secrets-are-in-the-repository) | Secrets are in the repository | High | M | 4 | [ ] |
| [A4](#a4-swagger-ui-returns-401-in-a-browser) | Swagger UI returns 401 in a browser | High | S | 1 | [ ] |
| [A5](#a5-gateway-uses-plain-http) | Gateway uses plain HTTP | Low | S | 11 | [ ] |
| [A6](#a6-gateway-trusts-any-certificate) | Gateway trusts any certificate | Medium | M | 7 | [ ] |
| [A7](#a7-server-creates-session-cookies) | Server creates session cookies | Low | S | 1 | [ ] |
| [B1](#b1-unknown-transaction-returns-200) | Unknown transaction returns 200 | Medium | S | 5 | [ ] |
| [B2](#b2-invalid-role-returns-401-or-500) | Invalid role returns 401 or 500 | Low | S | 4 | [ ] |
| [B3](#b3-filters-do-not-combine) | Filters do not combine | Medium | M | 5 | [ ] |
| [B4](#b4-half-a-date-range-is-ignored) | Half a date range is ignored | Low | S | 5 | [ ] |
| [B5](#b5-stream-does-not-show-new-transactions) | Stream does not show new transactions | Low | L | Not planned | [ ] |
| [B6](#b6-csv-values-are-not-escaped) | CSV values are not escaped | Medium | S | 5 | [ ] |
| [C1](#c1-refunds-are-not-saved-or-checked) | Refunds are not saved or checked | High | L | 6 | [ ] |
| [C2](#c2-chargebacks-are-fake) | Chargebacks are fake | Medium | L | 6 | [ ] |
| [C3](#c3-audit-log-is-not-useful) | Audit log is not useful | Medium | M | 7 | [ ] |
| [C4](#c4-money-is-stored-as-double) | Money is stored as Double | Medium | S | 3 | [ ] |
| [C5](#c5-tables-are-created-by-hand) | Tables are created by hand | Medium | M | 3 | [ ] |
| [C6](#c6-a-missing-date-breaks-reports) | A missing date breaks reports | Low | S | 3 | [ ] |
| [D1](#d1-whole-table-is-loaded-into-memory) | Whole table is loaded into memory | Medium | M | 5 | [ ] |
| [D2](#d2-no-pagination) | No pagination | Medium | M | 5 | [ ] |
| [E1](#e1-almost-no-tests) | Almost no tests | High | M | 2 | [ ] |
| [E2](#e2-build-output-is-in-git) | Build output is in Git | Medium | S | 1 | [x] |
| [E3](#e3-test-is-in-the-wrong-folder) | Test is in the wrong folder | Low | S | 1 | [ ] |
| [E4](#e4-leftover-settings) | Leftover settings | Low | S | 1 | [ ] |
| [E5](#e5-gateway-uses-an-old-spring-boot-version) | Gateway uses an old Spring Boot version | Medium | M | 7 | [ ] |
| [F1](#f1-there-is-no-frontend) | There is no frontend | Medium | L | 8 | [ ] |

When you fix one, change its `[ ]` to `[x]`.

**Order:** follow the track numbers. In Track 1, do A1 first, because it is the biggest problem and the smallest fix.

---

## A. Security

### A1. Roles are not enforced

- **Problem:** an AGENT token can create refunds, download reports, and view analytics and chargebacks.
- **Cause:** `@EnableMethodSecurity` is missing, so `@PreAuthorize` does nothing. The `ROLE_` prefix is also added twice (`ROLE_ROLE_AGENT`), and `RefundController` has no role rule.
- **Where:** `SecurityConfig.java`, `RefundController.java`
- **Fix** (tested on a copy of the project). Make all three changes together; the first one alone locks everyone out:

  ```java
  // SecurityConfig.java
  @EnableWebSecurity
  @EnableMethodSecurity                      // add
  ...
  rolesConverter.setAuthorityPrefix("");     // was "ROLE_"

  // RefundController.java
  @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")   // add
  @PostMapping("/refunds/{transactionId}")
  ```

- **Fixed when:** AGENT gets 403 on refunds, reports, analytics and chargebacks, while SUPERVISOR and ADMIN get 200.

### A2. Anyone can get an ADMIN token

- **Problem:** `/token?role=ADMIN` works without a username or password.
- **Where:** `AuthController.java`, `JwtUtil.java`
- **Fix:** create `auth-service` with a `users` table, BCrypt-hashed passwords and `POST /auth/login`. Take the role from the database, then remove `/token`. See [Security and auth](07-security-and-auth.md#target-design).
- **Fixed when:** a wrong password gets 401, and users cannot choose their own role.

### A3. Secrets are in the repository

- **Problem:** the JWT secret, database password, keystore password and private keys are in Git. Anyone who can read the repository can forge tokens.
- **Where:** `SecurityConfig.java`, `JwtUtil.java`, `application.properties`, both `keystore.p12` files
- **Fix:** read secrets from environment variables and stop tracking the keystores. Replace the shared JWT secret with a key pair whose private key only `auth-service` has. Replace every current value, because the old ones remain in Git history.
- **Fixed when:** no secret is in the current code, and tokens signed with the old secret get 401.

### A4. Swagger UI returns 401 in a browser

- **Problem:** the documentation page needs a token, which a browser cannot send when opening it.
- **Where:** `SecurityConfig.java`
- **Fix** (not yet tested):

  ```java
  .requestMatchers("/token", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
  ```

- **Also check:** springdoc 2.5.0 was made for Spring Boot 3, and the dashboard uses Boot 4. If the page still fails, move to springdoc 3.x.
- **Fixed when:** `https://localhost:8080/swagger-ui/index.html` opens in a browser and lists the endpoints.

### A5. Gateway uses plain HTTP

- **Problem:** tokens travel unencrypted between the client and the gateway. A `keystore.p12` exists but is not configured.
- **Where:** `backend/api-gateway/src/main/resources/application.yml`
- **Fix:** none needed locally. Online, Render and Vercel provide HTTPS.
- **Fixed when:** the public link uses HTTPS from the browser to the gateway.

### A6. Gateway trusts any certificate

- **Problem:** `useInsecureTrustManager: true` means the gateway would accept a fake dashboard server.
- **Where:** `backend/api-gateway/src/main/resources/application.yml`
- **Fix:** use plain HTTP between services on one computer, and remove the setting. Online, the gateway calls each service's public HTTPS address, which has a trusted certificate.
- **Fixed when:** requests work with the setting removed.

### A7. Server creates session cookies

- **Problem:** the API is meant to be stateless, but a request without a token gets a `JSESSIONID` cookie.
- **Where:** `SecurityConfig.java`
- **Fix:** set the session policy to `SessionCreationPolicy.STATELESS`.
- **Fixed when:** a 401 response has no `Set-Cookie` header.

---

## B. API behaviour

### B1. Unknown transaction returns 200

- **Problem:** `/transactions/9999` returns 200 with an empty body.
- **Where:** `TransactionService.getById`
- **Fix:** throw a "not found" exception and turn it into a 404 in a `@RestControllerAdvice` class.
- **Fixed when:** an unknown ID returns 404 with a clear message.

### B2. Invalid role returns 401 or 500

- **Problem:** `/token?role=BOSS` returns 401 without a token and 500 with one. It should return 400.
- **Where:** `AuthController.java`
- **Fix:** handle `IllegalArgumentException` as a 400. Skip this if you do A2 first, because `/token` goes away.
- **Fixed when:** `/token?role=BOSS` returns 400.

### B3. Filters do not combine

- **Problem:** `?status=SUCCESS&paymentMethod=UPI` ignores the status. Only the first matching filter is used.
- **Where:** `TransactionController.getTransactions`
- **Fix:** build one database query from all the filters, for example with JPA Specifications. This also covers part of D1.
- **Fixed when:** that request returns only successful UPI payments.

### B4. Half a date range is ignored

- **Problem:** sending only `from` or only `to` has no effect and gives no warning.
- **Where:** `TransactionController.getTransactions`
- **Fix:** support each one alone, or return 400. Easiest to do with B3.
- **Fixed when:** `?from=2099-01-01T00:00:00` returns an empty list or a 400.

### B5. Stream does not show new transactions

- **Problem:** the stream loads existing transactions once, sends them, and closes.
- **Where:** `ReactiveTransactionController.java`
- **Fix:** keep the connection open and check for new rows regularly. This is not in the build order.
- **Fixed when:** a row added to the database appears in an open stream.

### B6. CSV values are not escaped

- **Problem:** a comma in a merchant name shifts the columns. A value starting with `=` could run as a formula in Excel.
- **Where:** `ReportController.buildCsv`
- **Fix:** use a CSV library such as Apache Commons CSV, and neutralise values that start with `=`, `+`, `-` or `@`.
- **Fixed when:** a merchant named `Shop, Ltd` stays in one column.

---

## C. Data and storage

### C1. Refunds are not saved or checked

- **Problem:** every refund gets ID 1, nothing is saved, and transaction 9999 can be "refunded".
- **Where:** `RefundService.java`, `Refund.java`, which move to `resolution-service`
- **Fix:** save refunds in a `refunds` table. Ask `transaction-service` whether the payment exists and succeeded, and make `transaction_id` unique so it can be refunded only once.
- **Fixed when:** refunds survive a restart, each broken rule returns a clear error, and two simultaneous requests create only one refund.

### C2. Chargebacks are fake

- **Problem:** the same two chargebacks are always returned.
- **Where:** `ChargebackService.java`, `Chargeback.java`, which move to `resolution-service`
- **Fix:** add a `chargebacks` table and an endpoint for changing the status.
- **Fixed when:** the list comes from the database.

### C3. Audit log is not useful

- **Problem:** it records "agent" or "supervisor" instead of the real user, and only prints to the console. Streaming and token requests are not logged.
- **Where:** `AuditService.java`, the controllers, `AuditLog.java`
- **Fix:** in each service, take the username from the token and save each entry, with a time, to its own `audit_logs` table. Do A2 first, because every token currently has the user `agent1`.
- **Fixed when:** each service's table shows who did what, and when.

### C4. Money is stored as Double

- **Problem:** `Double` cannot store many decimal amounts exactly, so totals can be slightly wrong.
- **Where:** `Transaction.java`, and the SQL in [Data model](05-data-model.md#create-the-table)
- **Fix:** use `BigDecimal` in Java and `DECIMAL(19,2)` in the database.
- **Fixed when:** both use exact decimal types.

### C5. Tables are created by hand

- **Problem:** the application does not create its tables, so a new setup fails until the SQL is run by hand.
- **Where:** `application.properties`, and the SQL in [Data model](05-data-model.md#create-the-table)
- **Fix:** move to PostgreSQL first, then add Flyway.
- **Fixed when:** the application starts with an empty database and creates its own tables.

### C6. A missing date breaks reports

- **Problem:** one transaction with an empty `created_at` makes every report fail.
- **Where:** `ReportService.filterByDate`
- **Fix:** keep the column `NOT NULL`, as in [Data model](05-data-model.md#create-the-table). Fixing D1 also removes the problem.
- **Fixed when:** the database rejects a transaction without a date.

---

## D. Performance

### D1. Whole table is loaded into memory

- **Problem:** reports, analytics, and the date, merchant and payment method filters load every transaction and filter in Java. This gets slower as data grows.
- **Where:** `TransactionService.java`, `ReportService.java`, `AnalyticsService.java`
- **Fix:** filter and count with repository queries, and add indexes on `created_at`, `customer_email` and `status`.
- **Fixed when:** the SQL log shows a `WHERE` or `COUNT` for these requests.

### D2. No pagination

- **Problem:** `/transactions` returns every row at once.
- **Where:** `TransactionController.java`, `TransactionService.java`
- **Fix:** accept a Spring `Pageable`, with a maximum page size.
- **Fixed when:** `?page=0&size=20` returns at most 20 transactions.

---

## E. Tests and cleanup

### E1. Almost no tests

- **Problem:** the only test checks that the application starts, and it needs a running MySQL. It would not catch A1.
- **Where:** `backend/dashboard/src/test`
- **Fix:** test the role rules first, then login (A2) and refunds (C1).
- **Fixed when:** undoing the A1 fix makes a test fail.

### E2. Build output is in Git

- **Fixed on 24 December 2026.** The root `.gitignore` covers `target/`, and the committed build files are no longer tracked.
- **Problem:** `api-gateway/target/` was committed, so building the project showed up as a change.
- **Fixed when:** `git status` stays clean after a build.

### E3. Test is in the wrong folder

- **Problem:** `DashboardApplicationTests` is in `com/npst/dashboard` but its package is `com.paymentbackend.dashboard`.
- **Where:** `backend/dashboard/src/test/java`
- **Fix:** move it to `com/paymentbackend/dashboard`.
- **Fixed when:** the folder and package match.

### E4. Leftover settings

- **Problem:** `spring.application.name` is set twice, and `spring.autoconfigure.exclude` has no effect.
- **Where:** `application.properties`
- **Fix:** remove the duplicate and the exclusion.
- **Fixed when:** the application still starts without them.

### E5. Gateway uses an old Spring Boot version

- **Problem:** the gateway uses Spring Boot 3.2.5, which no longer gets free security updates. The dashboard uses 4.0.1.
- **Where:** `backend/api-gateway/pom.xml`
- **Fix:** upgrade Spring Boot and Spring Cloud together, using a pair that Spring lists as compatible. Newer Spring Cloud Gateway versions rename the starter and the `spring.cloud.gateway` settings, so check the upgrade notes.
- **Fixed when:** the gateway runs on a supported version and `/api/transactions` still works.

---

## F. Frontend

### F1. There is no frontend

- **Problem:** the API can only be used through tools such as curl and Postman.
- **Where:** a new `frontend/` folder
- **Fix:** build the React app described in [Frontend](04-frontend.md).
- **Fixed when:** an agent can log in and find a transaction in the browser.

---

## G. Showcase material

Items still to make for presenting the project. Fix A1 before recording a demo.

| Item | Why it helps | Priority |
|---|---|---|
| New Swagger screenshots | The old ones showed the name "NPST" and have been removed | High |
| Demo video, 2 to 3 minutes | Shows it working without any setup | High |
| Slides, 5 to 7 | For a viva or presentation | If presenting |
| Test report | Only useful once there are real tests | After E1 |
| `LICENSE` | Tells others whether they may reuse the code | Optional |
