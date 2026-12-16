# System Architecture

## Multi-Threaded Banking Transaction Processing System

The application follows a layered architecture based on Spring Boot.

### 1. Architecture Diagram

```mermaid
flowchart TD
    A[Client / Postman / Frontend] --> B[REST Controllers]

    B --> C[Customer Service]
    B --> D[Account Service]
    B --> E[Transaction Service]

    C --> F[Customer Repository]
    D --> G[Account Repository]

    E --> G
    E --> H[Bank Transaction Repository]
    E --> I[Transaction Audit Service]
    E --> J[Failure Recording Service]

    I --> K[Transaction Audit Repository]
    J --> L[Failed Transaction Repository]

    F --> M[(MySQL Database)]
    G --> M
    H --> M
    K --> M
    L --> M
```

### 2. Architecture Components

- **Client:** Sends HTTP requests through Postman or the application frontend.
- **Controller Layer:** Receives REST API requests and sends them to the appropriate services.
- **Service Layer:** Contains the business logic for customer, account and transaction operations.
- **Repository Layer:** Uses Spring Data JPA to communicate with the database.
- **Entity Layer:** Represents database tables such as customers, accounts and transactions.
- **Exception Layer:** Handles application errors through custom exceptions and a global exception handler.
- **Database:** MySQL stores customer details, account balances, transactions, audit records and failed transaction records.

### 3. Transaction Processing

Deposit, withdrawal and transfer operations are handled by the Transaction Service.

The service manages transaction boundaries, account locking, validation, balance updates and transaction records.

Successful transactions generate audit records. Failed or rejected attempts are recorded through the Failure Recording Service.

### 4. Concurrency Control

The system uses pessimistic locking to protect account balances during concurrent transaction processing.

Spring transaction management ensures that related database updates are handled atomically.
