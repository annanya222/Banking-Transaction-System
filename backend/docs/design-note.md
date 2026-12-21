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

## 8. Performance Testing

The application includes a multithreaded performance benchmark designed to
evaluate transaction processing under different worker-thread and database
connection-pool configurations.

Each benchmark configuration processes 50,000 transaction requests:

- 49,500 valid deposit requests.
- 500 deliberately invalid deposit requests.
- Worker configurations: 1, 5, 10 and 20.
- HikariCP connection-pool configurations: 10 and 20.

The benchmark measures transaction throughput, execution time, latency,
resource utilization and transaction data integrity.

The latest benchmark achieved a maximum throughput of 2,119.88 transactions
per second with a connection-pool size of 20 and 20 worker threads.

All eight benchmark configurations completed successfully, with 49,500
successful transactions, 500 expected rejected requests and zero unexpected
transaction failures per configuration. Database verification confirmed
49,500 transaction records and 49,500 corresponding audit records per
configuration, with zero failure records.

Detailed results are maintained in:

- `performance-results-pool-10.csv`
- `performance-results-pool-20.csv`
- `PERFORMANCE_TESTING_REPORT.md`

Performance results depend on the hardware, database configuration and
execution environment.