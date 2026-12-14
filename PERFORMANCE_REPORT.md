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
| ------: | ----: | ------: | -----: | -----------------------: | --------: | -------------: |
| 1 | 50000 | 49500 | 500 | 531.182 | 94.13 | 93.19 |
| 5 | 50000 | 49500 | 500 | 111.375 | 448.93 | 444.61 |
| 10 | 50000 | 49500 | 500 | 107.110 | 466.81 | 462.14 |
| 20 | 50000 | 49500 | 500 | 198.259 | 252.20 | 249.67 |

## 4. Experiment 2 – HikariCP Pool Size 20

| Workers | Total | Success | Failed | Execution Time (seconds) | Total TPS | Successful TPS |
| ------: | ----: | ------: | -----: | -----------------------: | --------: | -------------: |
| 1 | 50000 | 49500 | 500 | 345.025 | 144.92 | 143.47 |
| 5 | 50000 | 49500 | 500 | 126.249 | 396.04 | 392.08 |
| 10 | 50000 | 49500 | 500 | 92.778 | 538.92 | 533.53 |
| 20 | 50000 | 49500 | 500 | 95.552 | 523.28 | 518.04 |

## 5. Experiment 3 – HikariCP Pool Size 20 (Latest Run)

| Workers | Total | Success | Failed | Execution Time (seconds) | Total TPS | Successful TPS |
| ------: | ----: | ------: | -----: | -----------------------: | --------: | -------------: |
| 1 | 50000 | 49500 | 500 | 329.925 | 151.55 | 150.03 |
| 5 | 50000 | 49500 | 500 | 71.500 | 699.30 | 692.31 |
| 10 | 50000 | 49500 | 500 | 67.192 | 744.14 | 736.69 |
| 20 | 50000 | 49500 | 500 | 66.491 | 751.98 | 744.46 |

The latest experiment completed successfully with Maven reporting BUILD SUCCESS and no test failures or errors.

## 6. Performance Analysis

The first experiment showed that throughput increased as the worker count increased from 1 to 10. However, performance decreased when the worker count was increased to 20.

In the second experiment, the HikariCP maximum connection pool size was increased from 10 to 20.

The 20-worker throughput improved from 252.20 TPS to 523.28 TPS between the first and second experiments, an improvement of approximately 107.5%.

The third experiment was conducted with the same connection-pool size of 20. It produced the highest measured throughput across the three experiments.

The latest experiment achieved:

- Highest total throughput: 751.98 TPS.
- Highest successful throughput: 744.46 TPS.
- Best worker configuration: 20 workers.
- Execution time for the 20-worker configuration: 66.491 seconds.

The latest 20-worker result was approximately 43.7% higher than the previous 20-worker result of 523.28 TPS.

The difference between the latest 10-worker and 20-worker results was relatively small. This suggests that increasing concurrency further may provide diminishing performance improvements.

These results indicate that connection-pool configuration and worker concurrency can influence transaction-processing performance. Other possible factors include database locking, CPU utilization, disk I/O and transaction-processing overhead.

## 7. Database Verification

The database verification checks showed:

- 100 dedicated performance-test accounts were present.
- All 100 performance-test accounts were restored to their expected starting balance of ₹100,000 after the latest completed benchmark.
- The successful transaction count and corresponding audit-record count matched in the database query.

The database also contained records from earlier or interrupted benchmark attempts, so cumulative transaction counts were not treated as the counts for the individual completed benchmark runs.

## 8. Database Monitoring and Troubleshooting

During performance testing and subsequent database troubleshooting, the following observations were recorded:

- CPU utilization was approximately 60% in one monitoring snapshot.
- Memory utilization was approximately 70%.
- MySQL reported 22 connected threads, 2 running threads and a maximum connection limit of 151.
- One InnoDB snapshot showed no queued queries or pending asynchronous I/O operations.
- During troubleshooting, several idle MySQL connections were found with open InnoDB transactions.
- These stale connections were terminated after the Maven test had been stopped, and the active transaction check subsequently returned zero rows.

An account-balance reset query initially failed with MySQL Error 2013 (Lost connection to MySQL server during query). After clearing the stale database connections, the account balances were successfully restored.

These observations identify database connection and transaction management as areas worth monitoring. The individual monitoring snapshots do not establish a definitive performance bottleneck.

## 9. Conclusion

The performance tests evaluated the Banking Transaction System using 50,000 transaction requests under four worker-thread configurations.

Three experiments were conducted using different connection-pool settings and repeated measurements.

The experiments demonstrated that increasing concurrency does not always result in proportional throughput improvements.

Increasing the HikariCP connection pool size improved the 20-worker result substantially in the initial comparison. The latest experiment achieved the highest measured throughput of 751.98 TPS using 20 worker threads and a pool size of 20.

The experiments highlight the importance of database connection management, transaction handling, concurrency control and performance testing when developing a concurrent banking application.

## 10. Performance Metrics

- Total TPS = Total transaction requests / Execution time
- Successful TPS = Successful transactions / Execution time