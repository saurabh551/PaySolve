# 06. API Reference

This describes the API as it works **today**. Changes to come are in [Planned API](#planned-api).

| Access | Base URL |
|---|---|
| Through the gateway | `http://localhost:8081/api` |
| Directly to the dashboard | `https://localhost:8080` (self-signed; use `curl -k`) |

Paths below are relative to either base URL. All endpoints except `/token` need this header:

```
Authorization: Bearer <token>
```

"Intended roles" shows the design. [Roles are not currently enforced](known-gaps.md#a1-roles-are-not-enforced), so any valid token works.

| Method | Path | Intended roles | Returns |
|---|---|---|---|
| GET | [`/token`](#get-token) | Public | Plain text |
| GET | [`/transactions`](#get-transactions) | All | JSON array |
| GET | [`/transactions/{id}`](#get-transactionsid) | All | JSON object |
| GET | [`/reactive/transactions/stream`](#get-reactivetransactionsstream) | All | Event stream |
| POST | [`/refunds/{transactionId}`](#post-refundstransactionid) | SUPERVISOR, ADMIN | JSON object |
| GET | [`/chargebacks`](#get-chargebacks) | SUPERVISOR, ADMIN | JSON array |
| GET | [`/analytics/summary`](#get-analyticssummary) | SUPERVISOR, ADMIN | JSON object |
| GET | [`/reports/daily`, `/weekly`, `/monthly`](#get-reportsdaily-weekly-monthly) | SUPERVISOR, ADMIN | CSV text |

The examples use these variables:

```bash
BASE=http://localhost:8081/api
TOKEN=$(curl -s "$BASE/token?role=SUPERVISOR")
```

## GET /token

Returns a JWT as plain text, valid for one hour.

| Query parameter | Default | Values |
|---|---|---|
| `role` | `AGENT` | `AGENT`, `SUPERVISOR`, `ADMIN` (any case) |

## GET /transactions

Returns all transactions, or those matching one filter.

| Query parameter | Match |
|---|---|
| `from` and `to` | Between two ISO date-times, exclusive, e.g. `2026-01-01T00:00:00`. Both are required. |
| `paymentMethod` | Exact, ignoring case |
| `email` | Exact, ignoring case |
| `status` | Exact, ignoring case |
| `merchant` | Exact, ignoring case |

**Filters do not combine.** If you send several, only the first in the table's order is used. If you send only `from` or only `to`, it is ignored.

```bash
curl -H "Authorization: Bearer $TOKEN" "$BASE/transactions?status=FAILED"
```

```json
[
  {
    "id": 2,
    "amount": 1200.0,
    "status": "FAILED",
    "customerEmail": "customer2@example.com",
    "merchant": "FLIPKART",
    "paymentMethod": "UPI",
    "createdAt": "2026-12-21T16:32:28"
  }
]
```

## GET /transactions/{id}

Returns one transaction in the same format. An unknown ID returns `200` with an empty body, not `404`.

## GET /reactive/transactions/stream

Sends every transaction as a Server-Sent Event, one per second, then closes. Use `-N` so curl prints events as they arrive.

```bash
curl -N -H "Authorization: Bearer $TOKEN" "$BASE/reactive/transactions/stream"
```

```
data:{"id":1,"amount":500.0,"status":"SUCCESS",...}

data:{"id":2,"amount":1200.0,"status":"FAILED",...}
```

## POST /refunds/{transactionId}

Mock. Takes no body and saves nothing. The refund `id` is always `1`, and the transaction is not checked, so unknown IDs also succeed.

```json
{"id": 1, "transactionId": 1, "status": "INITIATED"}
```

## GET /chargebacks

Mock. Always returns the same two chargebacks, with dates relative to now.

```json
[
  {"id": 1, "transactionId": 2, "reason": "Unauthorized transaction", "status": "OPEN", "createdAt": "2026-12-21T22:02:50.059"},
  {"id": 2, "transactionId": 3, "reason": "Duplicate charge", "status": "RESOLVED", "createdAt": "2026-12-22T22:02:50.059"}
]
```

## GET /analytics/summary

Transaction counts come from MySQL. The refund and chargeback counts are mock values, always `2`.

```json
{"successCount": 3, "failureCount": 2, "pendingCount": 1, "refundCount": 2, "chargebackCount": 2}
```

## GET /reports/daily, /weekly, /monthly

Transactions from the last 1, 7 or 30 days, up to now. The response is CSV sent as `text/plain`, with a download filename such as `daily-report.csv`.

```bash
curl -H "Authorization: Bearer $TOKEN" "$BASE/reports/weekly" -o weekly-report.csv
```

```csv
ID,Amount,Status,Email,Merchant,PaymentMethod,CreatedAt
1,500.0,SUCCESS,customer1@example.com,AMAZON,CARD,2026-12-23T14:32:28
```

## Errors

| Status | When | Body |
|---|---|---|
| 400 | Non-numeric ID or badly formatted date | JSON |
| 401 | Missing, invalid or expired token | Empty; see the `WWW-Authenticate` header |
| 401 | Unknown `role` on `/token`, with no token sent | Empty |
| 500 | Unknown `role` on `/token`, with a valid token sent | JSON |
| 404 | Gateway path without `/api` | JSON |

```json
{"timestamp": "2026-12-23T16:32:49.624Z", "status": 400, "error": "Bad Request", "path": "/transactions/abc"}
```

## Swagger and Postman

Swagger UI (`https://localhost:8080/swagger-ui/index.html`) currently needs a token, so [a browser gets a 401](known-gaps.md#a4-swagger-ui-returns-401-in-a-browser). Until that is fixed, you can download the spec from the running dashboard and import it into Postman:

```bash
curl -k -H "Authorization: Bearer $TOKEN" https://localhost:8080/v3/api-docs -o openapi.json
```

## Planned API

None of this is built yet. Paths are relative to the gateway's `/api`.

| Method | Path | Service | Change | Track |
|---|---|---|---|:-:|
| POST | `/auth/login` | auth | New; replaces `GET /token` | 4 |
| GET | `/auth/jwks` | auth | New; public key for checking tokens | 4 |
| GET | `/transactions` | transaction | Filters combine; results come in pages | 5 |
| GET | `/transactions/{id}` | transaction | 404 for an unknown ID | 5 |
| GET | `/analytics/summary` | transaction | Payment counts only | 6 |
| POST | `/refunds/{transactionId}` | resolution | Saved and checked; returns 201 | 6 |
| GET | `/refunds/summary` | resolution | New; refund count | 6 |
| GET | `/chargebacks` | resolution | Real data | 6 |
| PATCH | `/chargebacks/{id}` | resolution | New; changes the status | 6 |
| GET | `/chargebacks/summary` | resolution | New; chargeback count | 6 |

Reports keep the same paths, with CSV values escaped. The stream does not change.

**Login**

```json
// request
{"username": "supervisor1", "password": "..."}

// response
{"token": "eyJ...", "expiresIn": 3600}
```

**A page of transactions:** `GET /transactions?status=FAILED&paymentMethod=UPI&page=0&size=20`

```json
{"items": [{"id": 2, "status": "FAILED", "paymentMethod": "UPI"}], "page": 0, "size": 20, "total": 1}
```

Each item has all the transaction fields; the example is shortened.

**Errors** use one format in every service:

```json
{"status": 409, "message": "Transaction 1 was already refunded", "path": "/refunds/1", "requestId": "a1b2c3"}
```

| Status | Meaning |
|---|---|
| 400 | Invalid input |
| 401 | Not logged in, token expired, or wrong password |
| 403 | The role is not allowed |
| 404 | Not found |
| 409 | Already refunded, or the payment did not succeed |
| 503 | A service this request needs is not responding |
