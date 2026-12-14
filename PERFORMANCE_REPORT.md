
# Day 13 – Performance Testing and Optimization Report

## 1. Objective

To evaluate the performance of the Banking Transaction System under different levels of concurrency and examine the effect of database connection-pool configuration.

## 2. Benchmark Configuration

- Total requests per run: 50,000
- Valid requests: 49,500
- Invalid requests: 500
- Active test accounts: 100
- Worker configurations: 1, 5, 10 and 20 threads
- Transaction type: Deposit
- Valid transaction amount: ₹10
- Invalid transaction amount: -₹10

Each worker configuration was tested separately, using the same test-account starting balances.

## 3. Experiment 1 – HikariCP Pool Size 10

| Workers | Total | Success | Failed | Execution Time (seconds) | Total TPS | Successful TPS |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 50000 | 49500 | 500 | 531.182 | 94.13 | 93.19 |
| 5 | 50000 | 49500 | 500 | 111.375 | 448.93 | 444.61 |
| 10 | 50000 | 49500 | 500 | 107.110 | 466.81 | 462.14 |
| 20 | 50000 | 49500 | 500 | 198.259 | 252.20 | 249.67 |

## 4. Experiment 2 – HikariCP Pool Size 20

| Workers | Total | Success | Failed | Execution Time (seconds) | Total TPS | Successful TPS |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 50000 | 49500 | 500 | 345.025 | 144.92 | 143.47 |
| 5 | 50000 | 49500 | 500 | 126.249 | 396.04 | 392.08 |
| 10 | 50000 | 49500 | 500 | 92.778 | 538.92 | 533.53 |
| 20 | 50000 | 49500 | 500 | 95.552 | 523.28 | 518.04 |

## 5. Performance Analysis

The first experiment showed that throughput increased as the worker count increased from 1 to 10. However, performance decreased when the worker count was increased to 20.

In the second experiment, the HikariCP maximum connection pool size was increased from 10 to 20.

The 20-worker throughput improved from 252.20 TPS to 523.28 TPS, an improvement of approximately 107.5%.

The highest measured throughput was 538.92 TPS, achieved with 10 worker threads and a connection pool size of 20.

These results indicate that connection-pool configuration can influence concurrent transaction performance. Other possible factors include database locking, CPU utilization, disk I/O and transaction-processing overhead.

## 6. Database Verification

The database verification checks showed:

- 100 dedicated performance-test accounts were present.
- The test accounts were restored to their expected starting balance of ₹100,000 after the completed benchmark.
- The successful transaction count and corresponding audit-record count matched in the database query.

The database also contained records from earlier or interrupted benchmark attempts, so its cumulative transaction counts were not treated as the counts for the four completed benchmark runs.

## 7. Conclusion

The performance tests evaluated the Banking Transaction System using 50,000 transaction requests under four worker-thread configurations.

The experiments demonstrated that increasing concurrency does not always result in proportional throughput improvements.

Increasing the HikariCP connection pool size improved the 20-worker result substantially. However, the highest measured throughput was achieved using 10 worker threads with a pool size of 20.

The experiments highlight the importance of database connection management, transaction handling and performance testing when developing a concurrent banking application.

## 8. Performance Metrics

- Total TPS = Total transaction requests / Execution time
- Successful TPS = Successful transactions / Execution time

