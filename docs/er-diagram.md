# Entity Relationship Diagram (ER Diagram)

## Multi-Threaded Banking Transaction Processing System

### 1. ER Diagram

```mermaid
erDiagram
    CUSTOMERS ||--o{ ACCOUNTS : owns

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

### 2. Table Relationships

1. **Customers and Accounts:** One customer can own multiple accounts. Each account belongs to one customer.

2. **Accounts and Bank Transactions:** An account can be involved in multiple transactions as either the source or destination account.

3. **Bank Transactions and Transaction Audit:** One banking transaction can generate multiple audit records.

4. **Failed Transactions:** Stores failed or rejected transaction information independently.

### 3. Important Database Design Note

The `failed_transactions.transaction_id` column is intentionally not a foreign key referencing `bank_transactions`.

This allows failure information to remain stored even when the original banking transaction is rolled back and no corresponding record exists in the `bank_transactions` table.

### 4. Primary Keys and Foreign Keys

- Primary keys uniquely identify records in each table.
- `accounts.customer_id` references `customers.customer_id`.
- `bank_transactions.source_account_id` references `accounts.account_id`.
- `bank_transactions.destination_account_id` references `accounts.account_id`.
- `transaction_audit.transaction_id` references `bank_transactions.transaction_id`.
