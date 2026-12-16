# Banking Transaction System

A backend banking application built using **Java 21, Spring Boot, Spring Data JPA, Hibernate, and MySQL** to manage customers, bank accounts, and financial transactions with a focus on transaction safety, data consistency, concurrency control, and failure tracking.

## Technologies Used

- Java 21
- Spring Boot
- Spring Data JPA
- Hibernate
- MySQL
- Maven
- Git and GitHub
- Postman
- SLF4J and Logback

## Key Features

- Customer creation and retrieval
- Bank account creation and retrieval
- Fetching accounts associated with a customer
- Deposit, withdrawal, and fund transfer operations
- Account balance and account status validation
- Pessimistic locking for concurrent transaction safety
- Transaction management using Spring's `@Transactional`
- Idempotency to prevent duplicate transaction processing
- Custom exceptions and centralized exception handling
- Successful transaction audit recording
- Independent recording of failed and rejected transactions
- Failure persistence using `Propagation.REQUIRES_NEW`
- Structured transaction logging
- Transaction execution time and thread information tracking
- Log file generation, rotation, and retention

## Architecture

The application follows a layered architecture:

| Layer | Responsibility |
|---|---|
| Entity | Represents database tables |
| Repository | Handles database operations using Spring Data JPA |
| DTO | Manages API request and response data |
| Service | Contains business logic and transaction processing |
| Controller | Exposes REST API endpoints |
| Exception | Handles application exceptions |
| Enums | Defines transaction types and statuses |

## Database Design

The application uses MySQL with the following tables:

- `customers`
- `accounts`
- `bank_transactions`
- `transaction_audit`
- `failed_transactions`

## Transaction Management and Failure Handling

- Successful transactions are recorded in the `transaction_audit` table.
- Failed and rejected transactions are stored in the `failed_transactions` table.
- Failure recording uses `Propagation.REQUIRES_NEW` so that failure records can persist independently of the main transaction.
- Pessimistic locking helps prevent conflicting concurrent updates to account balances.
- Idempotency helps prevent duplicate transaction processing.
- Transaction execution details, duration, and thread information are captured for monitoring and auditing.

## Logging and Exception Handling

- Custom exceptions for different transaction failure scenarios.
- Centralized exception handling using `GlobalExceptionHandler`.
- Structured logging using SLF4J and Logback.
- Transaction operation, status, execution duration, and thread information recorded in logs.
- Console and file-based logging.
- Size-based log rotation and retention.

## API Testing

REST APIs are tested using Postman for:

- Customer and account operations
- Deposit, withdrawal, and transfer processing
- Account balance updates
- Duplicate transaction prevention
- Insufficient balance handling
- Inactive account validation
- Account-not-found scenarios
- Request validation and exception handling
- Successful and failed transaction responses

## Performance Testing

Performance testing was implemented using a multithreaded benchmark with **50,000 transaction requests per worker configuration**.

The benchmark was executed with different worker-thread configurations while using a HikariCP connection pool size of 20.

### Latest Benchmark Results

| Worker Threads | Total Requests | Successful | Failed | Elapsed Time (Seconds) | Throughput (TPS) |
|---:|---:|---:|---:|---:|---:|
| 1 | 50,000 | 49,500 | 500 | 298.111 | 167.72 |
| 5 | 50,000 | 49,500 | 500 | 66.788 | 748.64 |
| 10 | 50,000 | 49,500 | 500 | 66.430 | 752.67 |
| 20 | 50,000 | 49,500 | 500 | 69.457 | 719.87 |

**Key observations:**

- The highest measured throughput was **752.67 transactions per second** with 10 worker threads.
- Throughput increased significantly when moving from a single worker to concurrent execution.
- Increasing workers from 10 to 20 resulted in a decrease in measured throughput.
- Each configuration processed 49,500 successful requests and 500 failed requests.
- Account balances were checked after testing to verify that no account had a negative balance.

Detailed benchmark results are available in `PERFORMANCE_REPORT.md` and `performance-results.csv`.

## Current Project Status

- Database schema and entity classes implemented.
- Repository interfaces created using Spring Data JPA.
- Customer and Account REST APIs implemented and tested.
- Deposit, withdrawal, and transfer APIs implemented and tested.
- Transaction validation and exception handling implemented.
- Pessimistic locking and transaction management implemented.
- Transaction idempotency implemented.
- Successful transaction audit and independent failure recording implemented.
- Structured logging and log rotation configured.
- Transaction scenarios and database records verified.
- Multithreaded performance testing completed.
- Performance results documented and benchmark data exported to CSV.

## Remaining Work

- Complete duplicate transaction ID testing with different transaction details.
- Execute and document the remaining SQL reports and query analysis.

## Repository Files

### Documentation
- `PERFORMANCE_REPORT.md` – Detailed performance testing report.
- `performance-results.csv` – Benchmark results.
- `docs/architecture.md` – Application architecture.
- `docs/er-diagram.md` – Database entity relationship diagram.
- `docs/design-note.md` – Technical design decisions.
- `docs/sample-logs.txt` – Sample structured log entries.

### Database Scripts
- `database/schema.sql`
- `database/seed-data.sql`
- `database/indexes.sql`
- `database/reports.sql`
