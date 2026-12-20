# Entity Relationship Diagram (ER Diagram)

## Database: `banking_transaction_db`

The Banking Transaction System uses six main tables to manage customers, users, accounts, transactions, transaction audits, and failed transactions.

## ER Diagram

```mermaid
erDiagram
    CUSTOMERS ||--o{ ACCOUNTS : owns
    CUSTOMERS ||--o| USERS : has
    ACCOUNTS ||--o{ BANK_TRANSACTIONS : source
    ACCOUNTS ||--o{ BANK_TRANSACTIONS : destination
    BANK_TRANSACTIONS ||--o{ TRANSACTION_AUDIT : generates

    CUSTOMERS {
        BIGINT customer_id PK
        VARCHAR full_name
        VARCHAR email
        VARCHAR phone
        TIMESTAMP created_at
    }

    USERS {
        BIGINT user_id PK
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR role
        BIGINT customer_id FK,UK
    }

    ACCOUNTS {
        VARCHAR account_id PK
        BIGINT customer_id FK
        DECIMAL balance
        VARCHAR status
        TIMESTAMP created_at
    }

    BANK_TRANSACTIONS {
        VARCHAR transaction_id PK
        VARCHAR transaction_type
        DECIMAL requested_amount
        DECIMAL amount
        VARCHAR source_account_id FK
        VARCHAR destination_account_id FK
        VARCHAR requested_source_account
        VARCHAR requested_destination_account
        VARCHAR status
        TIMESTAMP created_at
    }

    TRANSACTION_AUDIT {
        BIGINT audit_id PK
        VARCHAR transaction_id FK
        VARCHAR action
        TEXT details
        TIMESTAMP created_at
        VARCHAR thread_name
        BIGINT duration_ms
    }

    FAILED_TRANSACTIONS {
        BIGINT failure_id PK
        VARCHAR transaction_id
        VARCHAR error_category
        VARCHAR failure_reason
        VARCHAR outcome
        DATETIME failed_at
    }
```

## Table Relationships

1. **Customers and Accounts:** One customer can own multiple accounts. Each account belongs to one customer.
2. **Customers and Users:** A customer can have one associated user login account. Each user is linked to at most one customer through the unique `customer_id` column.
3. **Accounts and Bank Transactions:** An account can be used in multiple transactions as either the source or destination account.
4. **Bank Transactions and Transaction Audit:** One transaction can generate multiple audit records.
5. **Failed Transactions:** Stores information about failed transaction attempts. Its `transaction_id` is intentionally not a foreign key, allowing failure records to remain even when the original transaction operation is rolled back.

## Primary and Foreign Keys

| Table | Primary Key | Foreign Keys |
|---|---|---|
| customers | customer_id | None |
| users | user_id | customer_id → customers.customer_id |
| accounts | account_id | customer_id → customers.customer_id |
| bank_transactions | transaction_id | source_account_id → accounts.account_id; destination_account_id → accounts.account_id |
| transaction_audit | audit_id | transaction_id → bank_transactions.transaction_id |
| failed_transactions | failure_id | None |

**Note:** `users.customer_id` is unique, enforcing the one-to-one association between users and customers. The failed transaction table intentionally has no foreign key on `transaction_id` so that failure information can survive transaction rollbacks.