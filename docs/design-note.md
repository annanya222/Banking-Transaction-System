# Design Note

## Multi-Threaded Banking Transaction Processing System

### 1. Transaction Management

The application uses Spring's `@Transactional` annotation to manage database transaction boundaries.

Deposit, withdrawal and account-to-account transfer operations are handled within database transactions.

A transfer updates both the source and destination account balances within one transaction. If an operation fails, the transaction is rolled back to maintain data consistency.

### 2. Concurrency Control

The system uses pessimistic write locking to protect account balances during concurrent transactions.

When multiple requests attempt to modify the same account, the locking mechanism prevents them from simultaneously updating the balance without proper coordination.

This helps prevent race conditions and incorrect account balances.

### 3. Idempotency

Every banking transaction uses a unique transaction ID.

The transaction ID is the primary key of the `bank_transactions` table.

The system checks for an existing transaction before processing a repeated request.

- If the same transaction ID is submitted with identical details, the existing transaction result can be returned.
- If the same transaction ID is submitted with different details, the request is rejected as a duplicate transaction.

This prevents accidental duplicate processing.

### 4. Audit and Failure Management

Successful transactions are recorded in the `transaction_audit` table.

Failed and rejected attempts are stored in the `failed_transactions` table.

The Failure Recording Service uses a separate transaction with `Propagation.REQUIRES_NEW`.

This allows failure information to be committed independently, even if the original banking transaction is rolled back.

### 5. Exception Handling

The application uses custom exceptions for conditions such as:

- Account not found
- Inactive account
- Insufficient balance
- Invalid transaction
- Duplicate transaction ID

The `GlobalExceptionHandler` handles application exceptions and returns structured API error responses.

### 6. Logging

The application uses SLF4J and Logback for logging.

Transaction-related logs capture useful execution information, including transaction identifiers, operation details, processing results, thread information and execution duration.

Log files are configured with size-based rotation and retention.

Sensitive information should not be included in application logs.

### 7. Database Design and Indexing

The application uses MySQL with five main tables:

- `customers`
- `accounts`
- `bank_transactions`
- `transaction_audit`
- `failed_transactions`

Primary keys and foreign keys maintain database relationships.

Additional indexes support frequently used searches and reporting operations.

The SQL scripts for indexes and query analysis are maintained in the `database` directory.

### 8. Performance Testing

The application was tested with 50,000 transaction requests for each worker configuration:

- 1 worker
- 5 workers
- 10 workers
- 20 workers

The benchmark used 99% valid requests and 1% deliberately invalid requests.

The measured results are maintained in `performance-results.csv` and `PERFORMANCE_REPORT.md`.

The highest measured throughput was 751.98 transactions per second with 20 workers.

Increasing workers from 10 to 20 produced only a marginal throughput improvement, indicating a performance plateau in the tested configuration.
