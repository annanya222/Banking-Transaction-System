# Database Setup Guide

## 1. Prerequisites

Before setting up the database, make sure you have:

- MySQL Server installed.
- MySQL Workbench installed (optional, but recommended).
- Java 21 installed.
- Maven (the project includes Maven Wrapper).

## 2. Create the Databases

Open MySQL Workbench and execute:

```sql
CREATE DATABASE banking_transaction_db;
CREATE DATABASE banking_transaction_test_db;
```

The project uses separate databases for normal application operations and automated integration testing.

| Database | Purpose |
|---|---|
| `banking_transaction_db` | Main application database |
| `banking_transaction_test_db` | Automated integration testing |

## 3. Create the Database Tables

The same database schema is used in both databases.

Select the database where you want to create the tables:

```sql
USE banking_transaction_db;
```

For the testing database, use:

```sql
USE banking_transaction_test_db;
```

Execute the SQL schema script to create these six tables:

1. `customers`
2. `users`
3. `accounts`
4. `bank_transactions`
5. `transaction_audit`
6. `failed_transactions`

The schema defines primary keys, foreign keys, unique constraints, indexes and check constraints.

**Important:** Execute the schema script separately in each database. Do not execute it twice in the same database because the tables already exist.

## 4. Configure Environment Variables

The application uses environment variables to store database credentials and JWT configuration.

The following properties are defined in `src/main/resources/application.properties`:

```properties
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}

jwt.secret=${JWT_SECRET}
jwt.expiration=${JWT_EXPIRATION:86400000}
```

Set the required environment variables in PowerShell before starting the application.

Replace the example values with your own MySQL credentials and a securely generated JWT secret.

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/banking_transaction_db"
$env:DB_USERNAME="your_mysql_username"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="your_secure_jwt_secret"
$env:JWT_EXPIRATION="86400000"
```

These environment variables apply to the current PowerShell session.

**Security note:** Never commit actual database passwords or JWT secrets to GitHub.

## 5. Database Configuration

The application uses the following Hibernate configuration:

```properties
spring.jpa.hibernate.ddl-auto=none
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.format_sql=false
```

- `ddl-auto=none`: Hibernate does not automatically create or modify database tables.
- `show-sql=false`: SQL queries are not printed to the console.
- `format_sql=false`: Hibernate does not format SQL queries for console display.

The database schema must therefore be created manually before running the application.

## 6. Database Connection Pool

The application uses HikariCP for database connection pooling.

```properties
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5
```

- Maximum pool size: 20 connections.
- Minimum idle connections: 5.

Connection pooling helps manage database connections efficiently.

## 7. Run the Application

Navigate to the project root directory:

```powershell
cd C:\path\to\banking-transaction-system
```

Compile the project:

```powershell
.\mvnw clean compile
```

Run the Spring Boot application:

```powershell
.\mvnw spring-boot:run
```

The application runs on:

```text
http://localhost:8080
```

## 8. API Documentation

Once the application is running, access Swagger UI:

```text
http://localhost:8080/swagger-ui/index.html
```

OpenAPI specification:

```text
http://localhost:8080/v3/api-docs
```

## 9. Verify Database Setup

In MySQL Workbench, execute:

```sql
USE banking_transaction_db;

SHOW TABLES;
```

You should see the six application tables:

- accounts
- bank_transactions
- customers
- failed_transactions
- transaction_audit
- users

To verify the testing database, execute:

```sql
USE banking_transaction_test_db;

SHOW TABLES;
```

The same six tables should be present.

## 10. Important Notes

- The main application and integration tests use separate databases.
- Do not use the production/application database for automated integration tests.
- Ensure the MySQL server is running before starting the application.
- Keep credentials and JWT secrets outside the source code.
- The database schema must match the application's JPA entity mappings.
- Performance testing uses a separate database, `banking_transaction_performance_db`, configured through the performance test profile.