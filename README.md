# Banking Transaction System

A backend banking application developed using **Java 21, Spring Boot, Spring Data JPA, Hibernate, and MySQL** to manage customers, bank accounts, and financial transactions.

## Technologies Used

- Java 21
- Spring Boot
- Spring Data JPA
- Hibernate
- MySQL
- Maven
- Git and GitHub
- Postman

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
- Transaction records stored in the database

## Current Progress

- Database schema and entity classes implemented.
- Repository interfaces created using Spring Data JPA.
- Customer and Account DTOs, services, and REST controllers implemented.
- Customer and Account API endpoints tested successfully using Postman.
- Deposit, withdrawal, and transfer APIs implemented and tested.
- Transaction idempotency and duplicate transaction prevention currently being implemented.

## Project Structure

The application follows a layered architecture:

- **Entity:** Represents database tables.
- **Repository:** Handles database operations using Spring Data JPA.
- **DTO:** Manages request and response data.
- **Service:** Contains business logic and transaction processing.
- **Controller:** Exposes REST API endpoints.
- **Exception:** Handles application exceptions.

## Database

The application uses MySQL with the following tables:

- `customers`
- `accounts`
- `bank_transactions`
- `transaction_audit`
- `failed_transactions`

## API Testing

APIs are tested using Postman to verify request validation, transaction processing, account balances and database updates.

