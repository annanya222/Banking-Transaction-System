# Banking Transaction System

A secure backend banking application built using **Java 17, Spring Boot, Spring Data JPA, Hibernate, and MySQL** to manage customers, bank accounts, and financial transactions with a focus on transaction safety, data consistency, concurrency control, security, and failure tracking.

## Technologies Used

- Java 17
- Spring Boot
- Spring Data JPA
- Hibernate
- MySQL
- Maven
- Spring Security and JWT
- Springdoc OpenAPI and Swagger UI
- JUnit 5 and Mockito
- MockMvc
- HikariCP
- Git and GitHub
- Postman
- SLF4J and Logback

## Key Features

- Customer creation, retrieval, and management
- Bank account creation and retrieval
- Customer-specific account and balance retrieval
- Deposit, withdrawal, and fund transfer operations
- Account balance and account status validation
- Pessimistic locking for concurrent transaction safety
- Transaction management using Spring's `@Transactional`
- Idempotency to prevent duplicate transaction processing
- JWT-based authentication and role-based authorization
- Customer dashboard and transaction statistics
- Transaction history with filtering, pagination, and sorting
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
| Config | Contains application and security configurations |
| Exception | Handles application exceptions |
| Enums | Defines transaction types and statuses |

## Database Design

The application uses MySQL with the following tables:

- `customers`
- `accounts`
- `bank_transactions`
- `users`
- `transaction_audit`
- `failed_transactions`

Dedicated databases are used for application operations, automated integration testing, and performance benchmarking.

## Transaction Management and Failure Handling

- Successful transactions are recorded in the `transaction_audit` table.
- Failed and rejected transactions are stored in the `failed_transactions` table.
- Failure recording uses `Propagation.REQUIRES_NEW` so that failure records can persist independently of the main transaction.
- Pessimistic locking helps prevent conflicting concurrent updates to account balances.
- Account locks are acquired in a consistent order during transfers to reduce deadlock risk.
- Idempotency prevents duplicate transaction processing.
- Transaction execution details, duration, and thread information are captured for monitoring and auditing.

## Security

- JWT-based authentication.
- Secure user registration and login.
- Role-based access control for customer and administrator endpoints.
- Customer ownership validation for account and transaction operations.
- Unauthorized and forbidden requests handled through centralized security configuration.

## Logging and Exception Handling

- Custom exceptions for different transaction failure scenarios.
- Centralized exception handling using `GlobalExceptionHandler`.
- Structured logging using SLF4J and Logback.
- Transaction operation, status, execution duration, and thread information recorded in logs.
- Console and file-based logging.
- Size-based log rotation and retention.

## API Documentation

API documentation is provided using Springdoc OpenAPI.

Swagger UI:

`http://localhost:8080/swagger-ui/index.html`

OpenAPI specification:

`http://localhost:8080/v3/api-docs`

The documentation includes endpoint descriptions, request and response DTOs, validation details, authentication requirements, and example transaction requests.

## Automated Testing

The project includes automated tests using JUnit 5, Mockito, Spring Boot Test, and MockMvc.

Test coverage includes:

- Customer and account service operations
- Request validation
- Deposit, withdrawal, and transfer operations
- Transaction idempotency
- Duplicate transaction handling
- Concurrent transaction execution
- Concurrent withdrawals and transfers
- Deadlock prevention
- Transaction audit recording
- Failure recording
- JWT authentication and authorization
- Customer transaction history and access restrictions

The latest full test execution completed with:

- **71 tests executed**
- **0 failures**
- **0 errors**
- **0 skipped**

Run the regular test suite:

```powershell
.\mvnw test
```

Performance tests are separated from the regular test suite:

```powershell
.\mvnw -Pperformance test
```

## Performance Testing

Performance testing uses a multithreaded benchmark with **50,000 transaction requests per worker configuration**.

The benchmark was executed with HikariCP connection pool sizes of 10 and 20, using 1, 5, 10 and 20 worker threads.

### Latest Benchmark Results - Connection Pool Size 10

| Worker Threads | Total Requests | Successful | Rejected | Elapsed Time (Seconds) | Throughput (TPS) | Successful TPS |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 50,000 | 49,500 | 500 | 152.834 | 327.15 | 323.88 |
| 5 | 50,000 | 49,500 | 500 | 42.195 | 1,184.96 | 1,173.11 |
| 10 | 50,000 | 49,500 | 500 | 27.542 | 1,815.38 | 1,797.23 |
| 20 | 50,000 | 49,500 | 500 | 29.767 | 1,679.74 | 1,662.94 |

### Latest Benchmark Results - Connection Pool Size 20

| Worker Threads | Total Requests | Successful | Rejected | Elapsed Time (Seconds) | Throughput (TPS) | Successful TPS |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 50,000 | 49,500 | 500 | 221.132 | 226.11 | 223.85 |
| 5 | 50,000 | 49,500 | 500 | 38.611 | 1,294.97 | 1,282.02 |
| 10 | 50,000 | 49,500 | 500 | 29.427 | 1,699.11 | 1,682.12 |
| 20 | 50,000 | 49,500 | 500 | 23.586 | 2,119.88 | 2,098.68 |

**Key observations:**

- The highest measured throughput was **2,119.88 TPS**, achieved with a pool size of 20 and 20 worker threads.
- With a pool size of 10, throughput peaked at 10 workers and decreased at 20 workers.
- At 10 workers, the pool size of 10 achieved higher throughput than the pool size of 20.
- At 20 workers, the pool size of 20 achieved higher throughput than the pool size of 10.
- All eight configurations processed 49,500 successful transactions and 500 expected rejected requests.
- No unexpected transaction failures were recorded.
- Each configuration verified 49,500 transaction records, 49,500 audit records and zero failure records.

Additional metrics include average latency, p95 and p99 latency, CPU usage, heap memory and database connection usage.

Detailed benchmark results are documented in `PERFORMANCE_TESTING_REPORT.md`. Raw results are available in `performance-results-pool-10.csv` and `performance-results-pool-20.csv`.
## Current Project Status

- Database schema and entity classes implemented.
- Repository interfaces created using Spring Data JPA.
- Customer and Account REST APIs implemented and tested.
- Deposit, withdrawal, and transfer APIs implemented and tested.
- Transaction validation and exception handling implemented.
- Pessimistic locking and transaction management implemented.
- Transaction idempotency implemented and tested.
- Successful transaction audit and independent failure recording implemented.
- JWT authentication and role-based authorization implemented.
- Dashboard and transaction history APIs implemented.
- Structured logging and log rotation configured.
- Automated testing completed successfully.
- Multithreaded performance testing completed.
- Swagger API documentation configured.
- Request and response DTO documentation added.

## Repository Files

### Documentation

- `PERFORMANCE_TESTING_REPORT.md` – Detailed performance testing report.
- `docs/architecture.md` – Application architecture.
- `docs/er-diagram.md` – Database entity relationship diagram.
- `docs/database-setup.md` – Database creation and configuration instructions.
- `docs/testing.md` – Automated and performance testing instructions.
- `docs/design-note.md` – Technical design decisions.
- `docs/sample-logs.txt` – Sample structured log entries.

### Database Scripts

- `database/schema.sql`
- `database/schema-test.sql`
- `database/seed-data.sql`
- `database/indexes.sql`
- `database/reports.sql`

### Performance Results

- `performance-results-pool-10.csv`
- `performance-results-pool-20.csv`

## Getting Started

### Prerequisites

- Java 17
- MySQL Server
- Git

### Setup

1. Clone the repository.
2. Create the required MySQL databases.
3. Execute the database schema scripts.
4. Configure the required environment variables for database credentials and JWT.
5. Run the application using the Maven wrapper:

```powershell
.\mvnw spring-boot:run
```

6. Open Swagger UI to explore and test the APIs:

`http://localhost:8080/swagger-ui/index.html`

For detailed setup instructions, refer to `docs/database-setup.md`.

For automated testing instructions, refer to `docs/testing.md`.
