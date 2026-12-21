# Testing Documentation

## 1. Overview

The Banking Transaction System uses automated testing to verify application functionality, transaction correctness, security, and database operations.

The testing strategy includes unit testing, integration testing, security testing, concurrency testing, and performance testing.

## 2. Testing Tools

| Tool | Purpose |
|---|---|
| JUnit 5 | Writing and executing test cases |
| Mockito | Mocking dependencies and testing service logic |
| Spring Boot Test | Testing Spring application components |
| MockMvc | Testing REST API endpoints |
| MySQL | Database integration testing |
| Maven | Running automated tests |

## 3. Types of Testing

### 3.1 Unit Testing

Unit tests verify individual components independently.

Examples:
- Customer service operations.
- Account service operations.
- Transaction request validation.
- Transaction ID idempotency checks.

### 3.2 Integration Testing

Integration tests verify interactions between application components and the database.

Examples:
- Customer and account creation.
- Deposit, withdrawal and transfer operations.
- Transaction history retrieval.
- Transaction audit record creation.
- Failure recording.

A dedicated MySQL database, `banking_transaction_test_db`, is used for integration testing.

### 3.3 Security Testing

Security tests verify authentication and authorization.

Examples:
- JWT authentication.
- Successful login and registration.
- Access to protected endpoints.
- Unauthorized access rejection.
- Role-based access control.
- Customer access restrictions.

### 3.4 Concurrency Testing

Concurrency tests verify that simultaneous transaction requests do not cause incorrect account balances or inconsistent transaction records.

Examples:
- Simultaneous withdrawals.
- Concurrent transaction requests.
- Account locking.
- Transaction ID idempotency under concurrent requests.

### 3.5 Performance Testing

Performance tests evaluate transaction processing under different workloads.

The performance testing process uses:
- 50,000 transaction requests per configuration.
- 49,500 successful deposits.
- 500 rejected deposits.
- Worker configurations of 1, 5, 10 and 20.
- Connection pool sizes of 10 and 20.

Performance tests run separately from the regular test suite.

## 4. Running Automated Tests

Run the complete regular test suite using:

```powershell
.\mvnw test
```

This executes the regular automated tests while excluding tests tagged as performance tests.

## 5. Running Performance Tests

To execute the performance test suite:

```powershell
.\mvnw -Pperformance test
```

Performance tests use a separate database:

`banking_transaction_performance_db`

They should be executed separately from regular tests because they generate a large transaction workload.

## 6. Test Coverage

The automated test suite covers:

- Customer service operations.
- Account service operations.
- Transaction validation.
- Deposits, withdrawals and transfers.
- Transaction idempotency.
- Transaction history and filtering.
- Transaction audit records.
- Failure recording.
- JWT authentication and authorization.
- Concurrent transaction processing.

## 7. Latest Automated Test Results

The regular automated test suite completed successfully.

| Result | Count |
|---|---:|
| Total tests | 71 |
| Passed | 71 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

**Build status:** BUILD SUCCESS

## 8. Performance Test Results

The performance benchmark was executed using connection pool sizes of 10 and 20, with 1, 5, 10 and 20 worker threads. Each configuration processed 50,000 transaction requests.

| Pool Size | Workers | Total Requests | Successful | Rejected | Failed | Elapsed Time (Seconds) | Throughput (TPS) |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 10 | 1 | 50,000 | 49,500 | 500 | 0 | 152.834 | 327.15 |
| 10 | 5 | 50,000 | 49,500 | 500 | 0 | 42.195 | 1,184.96 |
| 10 | 10 | 50,000 | 49,500 | 500 | 0 | 27.542 | 1,815.38 |
| 10 | 20 | 50,000 | 49,500 | 500 | 0 | 29.767 | 1,679.74 |
| 20 | 1 | 50,000 | 49,500 | 500 | 0 | 221.132 | 226.11 |
| 20 | 5 | 50,000 | 49,500 | 500 | 0 | 38.611 | 1,294.97 |
| 20 | 10 | 50,000 | 49,500 | 500 | 0 | 29.427 | 1,699.11 |
| 20 | 20 | 50,000 | 49,500 | 500 | 0 | 23.586 | 2,119.88 |

Across all eight configurations:

- 49,500 transactions succeeded per configuration.
- 500 expected invalid requests were rejected per configuration.
- 0 transactions failed unexpectedly.
- 49,500 transaction records were verified per configuration.
- 49,500 audit records were verified per configuration.
- 0 failure records were generated for the expected rejected requests.

The highest measured throughput was **2,119.88 transactions per second**, achieved with a connection pool size of 20 and 20 workers.

With a pool size of 10, throughput peaked at 10 workers. With a pool size of 20, throughput peaked at 20 workers.

These results reflect the tested local environment. Performance may vary under different hardware and deployment conditions.

For detailed latency, resource usage and benchmark information, refer to `PERFORMANCE_TESTING_REPORT.md`.
## 9. Conclusion

Automated testing verifies the core functionality, transaction correctness, security controls, concurrency handling and performance characteristics of the Banking Transaction System.

The regular test suite and separate performance test suite both completed successfully.