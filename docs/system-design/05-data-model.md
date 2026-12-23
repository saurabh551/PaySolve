# 05. Data Model

Today, `Transaction` is the only entity stored in the database (MySQL). Everything else is mocked or unused. The [target model](#target-model) stores all of it in PostgreSQL on Supabase.

## `transactions` table

Database: `paymentbackend_dashboard`

| Column | Type | Java field | Notes |
|---|---|---|---|
| `id` | BIGINT, primary key | `id` (`Long`) | Auto-increment |
| `amount` | DOUBLE | `amount` (`Double`) | Not exact for money, see [C4](known-gaps.md#c4-money-is-stored-as-double) |
| `status` | VARCHAR(255) | `status` | `SUCCESS`, `FAILED`, `PENDING` |
| `customer_email` | VARCHAR(255) | `customerEmail` | |
| `merchant` | VARCHAR(255) | `merchant` | e.g. `AMAZON` |
| `payment_method` | VARCHAR(255) | `paymentMethod` | `CARD`, `UPI`, `NET_BANKING` |
| `created_at` | DATETIME, not null | `createdAt` (`LocalDateTime`) | No time zone |

The status and payment method values are conventions from the demo data; the database accepts any text. There is no currency column, and the only index is the primary key.

## Classes that are not stored

| Class | Fields | Status |
|---|---|---|
| `Refund` | `id`, `transactionId`, `status` | Mock; statuses `INITIATED`, `COMPLETED` |
| `Chargeback` | `id`, `transactionId`, `reason`, `status`, `createdAt` | Mock; statuses `OPEN`, `RESOLVED` |
| `User` | `id`, `username`, `role` | Unused |
| `AuditLog` | `id`, `action`, `username` | Unused |

## Create the table

Hibernate does not create the table (`ddl-auto=none`), so run this SQL by hand. It is safe to run again.

```sql
CREATE DATABASE IF NOT EXISTS paymentbackend_dashboard;
USE paymentbackend_dashboard;

CREATE TABLE IF NOT EXISTS transactions (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    amount         DOUBLE,
    status         VARCHAR(255),
    customer_email VARCHAR(255),
    merchant       VARCHAR(255),
    payment_method VARCHAR(255),
    created_at     DATETIME     NOT NULL,  -- reports fail on NULL
    PRIMARY KEY (id)
);
```

### Demo data

Run this once, after the SQL above; running it again adds the rows a second time.

```sql
INSERT INTO transactions (amount, status, customer_email, merchant, payment_method, created_at) VALUES
    (500.00,  'SUCCESS', 'customer1@example.com', 'AMAZON',   'CARD',        NOW() - INTERVAL 2 HOUR),
    (1200.00, 'FAILED',  'customer2@example.com', 'FLIPKART', 'UPI',         NOW() - INTERVAL 2 DAY),
    (800.00,  'PENDING', 'customer1@example.com', 'SWIGGY',   'NET_BANKING', NOW() - INTERVAL 5 DAY),
    (2499.00, 'SUCCESS', 'customer3@example.com', 'AMAZON',   'UPI',         NOW() - INTERVAL 15 DAY),
    (350.00,  'SUCCESS', 'customer2@example.com', 'ZOMATO',   'CARD',        NOW() - INTERVAL 25 DAY),
    (999.00,  'FAILED',  'customer3@example.com', 'FLIPKART', 'CARD',        NOW() - INTERVAL 60 DAY);
```

The dates are relative to when you run it, so right after adding the data the daily, weekly and monthly reports return 1, 3 and 5 rows.

## Target model

This is planned. One Supabase PostgreSQL database has a schema for each service, and each service connects with a user that can access only its own schema.

```mermaid
erDiagram
    TRANSACTIONS {
        bigint id PK
        numeric amount
        varchar status
        varchar customer_email
        varchar merchant
        varchar payment_method
        timestamp created_at
    }
    REFUNDS {
        bigint id PK
        bigint transaction_id "unique"
        varchar status
        varchar created_by
        timestamp created_at
    }
    CHARGEBACKS {
        bigint id PK
        bigint transaction_id
        varchar reason
        varchar status
        timestamp created_at
        timestamp updated_at
    }
    USERS {
        bigint id PK
        varchar username "unique"
        varchar password_hash
        varchar role
    }
    AUDIT_LOGS {
        bigint id PK
        varchar username
        varchar action
        varchar request_id
        timestamp created_at
    }
```

| Schema | Service | Tables | Track |
|---|---|---|:-:|
| `transaction_service` | `transaction-service` | `transactions`, `audit_logs` | 3, audit in 7 |
| `auth_service` | `auth-service` | `users`, `audit_logs` | 4, audit in 7 |
| `resolution_service` | `resolution-service` | `refunds`, `chargebacks`, `audit_logs` | 6, audit in 7 |

### Create the schemas

Supabase already uses a schema called `auth`, so the names here end in `_service`. Run this once per service in the Supabase SQL Editor:

```sql
CREATE SCHEMA auth_service;
CREATE USER auth_app WITH PASSWORD 'choose-a-strong-password';
GRANT USAGE, CREATE ON SCHEMA auth_service TO auth_app;
```

Never save the real password in Git. This SQL has not been tested yet; check it in Track 3.

### Points to understand

- **No lines join the tables, on purpose.** A foreign key cannot cross service boundaries, so `resolution-service` checks the payment over HTTP before saving a refund.
- **`transaction_id` is unique in `refunds`.** This allows one full refund per payment. Partial refunds would need an `amount` column and a different rule.
- **Usernames are stored as text** in `created_by` and `audit_logs`. They come from the token, so no call to `auth-service` is needed.
- **Money uses `numeric(19,2)`,** which is exact.
- **Flyway creates the tables** when each service starts, replacing the SQL above.
- **Indexes** are planned on `created_at`, `customer_email` and `status` in `transactions`.
