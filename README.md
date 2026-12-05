# Banking Transaction System

A backend banking application developed using **Java 21, Spring Boot, Spring Data JPA, Hibernate, and MySQL** to manage customers, bank accounts, and financial transactions with transaction safety and data consistency.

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

## Features Implemented

- Customer creation and retrieval
- Bank account creation and retrieval
- Fetching accounts associated with a customer
- Deposit transactions
- Withdrawal transactions
- Fund transfers between accounts
- Account balance validation
- Active account validation
- Pessimistic locking for transaction safety
- Transaction management using Spring transactions
- Transaction idempotency and duplicate transaction prevention
- Custom exception handling
- Centralized exception handling using GlobalExceptionHandler
- Structured transaction logging
- Successful and failed transaction logging
- Log file generation and rotation

## Current Progress

- Database schema and entity classes implemented.
- Repository interfaces created using Spring Data JPA.
- Customer and Account DTOs, services, and REST controllers implemented.
- Customer and Account API endpoints tested successfully using Postman.
- Deposit, withdrawal, and transfer APIs implemented and tested.
- Transaction idempotency implemented to prevent duplicate transactions.
- Pessimistic locking implemented to maintain account balance consistency.
- Custom exception classes and centralized exception handling implemented.
- Structured logging implemented using SLF4J and Logback.
- Application logging configured for console and file output.
- API validation, exception handling, and transaction scenarios tested using Postman.
- Maven tests executed successfully.

## Project Structure

The application follows a layered architecture:

- **Entity:** Represents database tables.
- **Repository:** Handles database operations using Spring Data JPA.
- **DTO:** Manages request and response data.
- **Service:** Contains business logic and transaction processing.
- **Controller:** Exposes REST API endpoints.
- **Exception:** Handles application exceptions.
- **Enums:** Defines transaction types and statuses.

## Database

The application uses MySQL with the following tables:

- `customers`
- `accounts`
- `bank_transactions`
- `transaction_audit`
- `failed_transactions`

## API Testing

APIs are tested using Postman to verify:

- Request validation
- Customer and account operations
- Deposit, withdrawal, and transfer processing
- Account balance updates
- Duplicate transaction prevention
- Insufficient balance handling
- Inactive account validation
- Account-not-found scenarios
- Successful and failed transaction responses

## Logging and Exception Handling

- Custom exceptions for different transaction failures.
- Centralized exception handling using Spring Boot.
- Structured logs for successful and failed transactions.
- Transaction details, operation type, thread information, and execution duration recorded in logs.
- Log files configured with size-based rotation and retention.

## Testing

- Maven tests executed successfully.
- Transaction scenarios tested using Postman.
- Concurrent transaction scenarios tested to verify account balance consistency and prevent deadlocks.

