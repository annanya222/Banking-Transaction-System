# System Architecture

## Multi-Threaded Banking Transaction Processing System

The Banking Transaction System follows a layered architecture built using Spring Boot, Spring Data JPA, Hibernate, Spring Security, and MySQL.

The architecture separates API handling, authentication, business logic, database operations, and transaction monitoring to improve maintainability, security, and data consistency.

## 1. Architecture Diagram

```mermaid
flowchart TD
    A[Client / Postman / Frontend] --> B[Spring Security and JWT Filter]
    B --> C[REST Controllers]

    C --> D[Customer Service]
    C --> E[Account Service]
    C --> F[Transaction Service]
    C --> G[Authentication Service]
    C --> H[Dashboard Service]

    D --> I[Customer Repository]
    E --> J[Account Repository]

    F --> K[Transaction Execution Service]
    F --> L[Transaction Validation and Idempotency]

    K --> J
    K --> M[Bank Transaction Repository]
    K --> N[Transaction Audit Service]
    K --> O[Failure Recording Service]

    N --> P[Transaction Audit Repository]
    O --> Q[Failed Transaction Repository]

    G --> R[User Repository]
    H --> I
    H --> J
    H --> M

    I --> S[(MySQL Database)]
    J --> S
    M --> S
    P --> S
    Q --> S
    R --> S
```

## 2. Architecture Components

### Client Layer
- Sends HTTP requests through Postman or a frontend application.
- Receives API responses in JSON format.
- Uses JWT authentication for protected endpoints.

### Security Layer
- Spring Security manages authentication and authorization.
- JWT tokens are validated by a custom JWT filter.
- Role-based access control restricts administrative endpoints.
- Customer ownership checks prevent unauthorized access to other customers' data.

### Controller Layer
- Exposes REST API endpoints.
- Accepts and validates incoming requests.
- Delegates business operations to the appropriate services.
- Returns structured HTTP responses.

### Service Layer

Contains the application's business logic.

- **Customer Service:** Handles customer creation, retrieval, and updates.
- **Account Service:** Manages bank accounts, balances, and account status.
- **Transaction Service:** Coordinates transaction validation, ownership checks, and idempotency.
- **Transaction Execution Service:** Executes deposits, withdrawals, and transfers within transactional boundaries.
- **Authentication Service:** Handles user registration, login, and authentication details.
- **Dashboard Service:** Provides customer account summaries and transaction statistics.
- **Transaction Audit Service:** Records successful transaction execution.
- **Failure Recording Service:** Independently records failed and rejected transactions.

### Repository Layer
- Uses Spring Data JPA for database operations.
- Provides CRUD operations and custom database queries.
- Uses pessimistic locking when accessing accounts during transaction execution.

### Entity and DTO Layers
- **Entity:** Represents database tables and their relationships.
- **DTO:** Defines structured API request and response objects, separating external API data from internal entities.

### Exception Layer
- Contains custom exceptions for transaction and account-related errors.
- Uses `GlobalExceptionHandler` for centralized exception handling.
- Returns structured error responses through `ApiErrorResponse`.

### Database Layer
MySQL stores customer information, user credentials, account balances, transaction records, audit information, and failure records.

## 3. Transaction Processing

Deposit, withdrawal, and transfer operations are coordinated by the Transaction Service and executed by the Transaction Execution Service.

The transaction processing flow includes:

1. Validate the transaction request.
2. Verify customer ownership and account details.
3. Check whether the transaction ID has already been processed.
4. Create a transaction record with an initial processing status.
5. Acquire the required account locks.
6. Validate account status and available balance.
7. Update account balances.
8. Mark the transaction as successful.
9. Record the successful operation in the transaction audit table.

If an operation fails, the main transaction is rolled back where applicable, and the Failure Recording Service persists the failure independently using `Propagation.REQUIRES_NEW`.

## 4. Concurrency Control

The system uses pessimistic locking to protect account balances during concurrent transaction processing.

- Account rows are locked during transaction execution.
- Transfer operations acquire account locks in a consistent order to reduce deadlock risk.
- Spring's `@Transactional` ensures that related database changes are committed or rolled back together.
- Idempotency prevents duplicate requests from processing the same transaction more than once.

## 5. Security Architecture

The application uses JWT-based authentication with Spring Security.

- Users authenticate through registration and login endpoints.
- A JWT token is returned after successful authentication.
- Protected requests are validated through the JWT filter.
- Customer and administrator roles have different access permissions.
- Customer ownership validation protects account and transaction data.

## 6. Testing and Performance Architecture

The project uses automated tests with JUnit 5, Mockito, Spring Boot Test, and MockMvc.

Testing covers service operations, validation, authentication, authorization, idempotency, transaction auditing, failure recording, and concurrent transaction processing.

Performance testing uses a separate MySQL database and a multithreaded benchmark to measure:

- Transaction throughput (TPS).
- Average, p95, and p99 latency.
- CPU and heap memory usage.
- HikariCP database connection usage.
- Transaction and audit record consistency.

Performance tests are separated from the regular Maven test suite.
