# PaySolve: User Stories

## The story

A customer calls support: "My payment failed, but was I charged?" The **support agent** searches by the customer's email, finds the payment, and sees its status. If money must go back, a **supervisor** starts a refund. The supervisor also reviews chargebacks and downloads reports to see how payments are going. An **admin** can do everything a supervisor can.

PaySolve is the backend that supports that work.

## Users

| Role | Who they are | What they need |
|---|---|---|
| Agent | Answers customer calls | Find and explain a payment quickly |
| Supervisor | Leads the support team | Handle refunds and chargebacks, track results |
| Admin | Runs the system | Full access |

## Status key

- **Done:** works with real data from MySQL.
- **Mock:** the endpoint works but returns sample data and saves nothing.
- **Partial:** some acceptance criteria are not met. These are left unticked.

## Summary

| ID | Story | Role | Status | Next change |
|---|---|---|---|---|
| US-01 | Get an access token | All | Done (demo login) | Real login (Track 4) |
| US-02 | View all transactions | Agent | Done | Pagination (Track 5) |
| US-03 | Find a customer's transactions | Agent | Done | None |
| US-04 | Filter transactions | Agent | Partial | Combined filters (Track 5) |
| US-05 | View one transaction | Agent | Partial | 404 for unknown IDs (Track 5) |
| US-06 | Watch transactions arrive | Agent | Partial | Not planned |
| US-07 | Start a refund | Supervisor | Mock | Saved and checked (Track 6) |
| US-08 | Review chargebacks | Supervisor | Mock | Real data (Track 6) |
| US-09 | See a payment summary | Supervisor | Partial | Real counts (Track 6) |
| US-10 | Download reports | Supervisor | Done | Safe CSV values (Track 5) |
| US-11 | Restrict actions by role | Admin | Partial | Role checks (Track 1) |
| US-12 | Keep an audit trail | Admin | Partial | Saved with real users (Track 7) |

Tracks are listed in the [build order](system-design/01-architecture.md#build-order). The screens are built in Tracks 8 and 9.

## Access

### US-01: Get an access token
**As a** support team member, **I want** an access token for my role, **so that** I can use the system securely.

- [x] I can request a token as AGENT, SUPERVISOR or ADMIN.
- [x] The token expires after one hour.
- [x] Requests without a valid token are rejected with 401.

Demo only: no username or password is checked.
Endpoint: `GET /token`

### US-11: Restrict actions by role
**As an** admin, **I want** sensitive actions limited to certain roles, **so that** agents cannot issue refunds or export data.

- [x] Every token carries a role.
- [ ] An agent gets 403 on refunds, chargebacks, analytics and reports.

Any valid token currently works everywhere. See [Known Gaps](system-design/known-gaps.md#a1-roles-are-not-enforced).

### US-12: Keep an audit trail
**As an** admin, **I want** a record of who did what, **so that** I can investigate problems.

- [x] Most actions are logged to the console (streaming and token requests are not).
- [ ] The log shows the real user, not a fixed name.
- [ ] The log is saved permanently.

## Transactions

### US-02: View all transactions
**As an** agent, **I want** to see all transactions, **so that** I have an overview of payments.

- [x] Each one shows amount, status, customer email, merchant, payment method and date.

Endpoint: `GET /transactions`

### US-03: Find a customer's transactions
**As an** agent, **I want** to search by customer email, **so that** I can help the person on the call.

- [x] I see only that customer's transactions.
- [x] Upper and lower case do not matter.

Endpoint: `GET /transactions?email=...`

### US-04: Filter transactions
**As an** agent, **I want** to filter transactions, **so that** I can narrow down a problem.

- [x] I can filter by status, payment method, merchant or date range.
- [ ] I can combine filters, such as failed UPI payments.

Endpoint: `GET /transactions?status=...`

### US-05: View one transaction
**As an** agent, **I want** to open a transaction by its ID, **so that** I can explain it to the customer.

- [x] A valid ID returns the full transaction.
- [ ] An unknown ID returns a clear "not found" error. It currently returns an empty response.

Endpoint: `GET /transactions/{id}`

### US-06: Watch transactions arrive
**As an** agent, **I want** a live stream of transactions, **so that** I notice problems early.

- [x] Transactions are sent one per second over an open connection.
- [ ] New transactions appear in the stream. It currently sends only those that already existed.

Endpoint: `GET /reactive/transactions/stream`

## Refunds and chargebacks

### US-07: Start a refund
**As a** supervisor, **I want** to start a refund for a transaction, **so that** the customer gets their money back.

- [x] I get a refund with the status INITIATED.
- [ ] The refund is saved.
- [ ] A refund for an unknown transaction is rejected.

Endpoint: `POST /refunds/{transactionId}`

### US-08: Review chargebacks
**As a** supervisor, **I want** to see chargebacks with their reason and status, **so that** I can follow up on disputes.

- [x] Each one shows its transaction, reason, status and date.
- [ ] The list comes from real data.

Endpoint: `GET /chargebacks`

## Reporting

### US-09: See a payment summary
**As a** supervisor, **I want** payment counts in one place, **so that** I can see how things are going.

- [x] I see how many payments succeeded, failed or are pending.
- [ ] Refund and chargeback counts come from real data.

Endpoint: `GET /analytics/summary`

### US-10: Download reports
**As a** supervisor, **I want** daily, weekly and monthly reports, **so that** I can share results with others.

- [x] Reports cover the last 1, 7 or 30 days.
- [x] They download as CSV files.

Endpoints: `GET /reports/daily`, `/reports/weekly`, `/reports/monthly`
