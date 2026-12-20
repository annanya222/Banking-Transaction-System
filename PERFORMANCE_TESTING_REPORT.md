# Banking Transaction System – Performance Testing Report

## 1. Objective

To evaluate the performance of the Banking Transaction System under different levels of concurrency and examine the effect of database connection-pool configuration.

The testing focuses on transaction throughput, response latency, CPU and memory utilization, database connection usage, and transaction data integrity.

## 2. Benchmark Configuration

- Total requests per run: 50,000
- Valid requests: 49,500
- Invalid requests: 500
- Active test accounts: 100
- Worker configurations: 1, 5, 10 and 20 threads
- Transaction type: Deposit
- Valid transaction amount: ₹10
- Invalid transaction amount: -₹10
- Database: MySQL
- Connection pool: HikariCP
- Connection-pool sizes tested: 10 and 20

Each worker configuration was tested separately. Account balances were reset to their starting values before each configuration, and original balances were restored after the benchmark.

## 3. Experiment 1 – HikariCP Pool Size 10

| Workers | Total TPS | Successful TPS | Execution Time (s) |
|---:|---:|---:|---:|
| 1 | 101.24 | 100.23 | 493.861 |
| 5 | 502.66 | 497.63 | 99.471 |
| 10 | 1,343.27 | 1,329.84 | 37.223 |
| 20 | 1,359.40 | 1,345.81 | 36.781 |

All configurations processed 49,500 successful requests and rejected 500 invalid requests, with zero unexpected failures.

## 4. Experiment 2 – HikariCP Pool Size 20

| Workers | Total TPS | Successful TPS | Execution Time (s) |
|---:|---:|---:|---:|
| 1 | 271.58 | 268.87 | 184.105 |
| 5 | 1,228.28 | 1,216.00 | 40.707 |
| 10 | 1,861.18 | 1,842.57 | 26.865 |
| 20 | 1,936.41 | 1,917.05 | 25.821 |

All configurations processed 49,500 successful requests and rejected 500 invalid requests, with zero unexpected failures.

## 5. Detailed Latency Comparison

Latency measurements help evaluate how quickly the system processes individual requests.

| Pool | Workers | Average (ms) | P95 (ms) | P99 (ms) |
|---:|---:|---:|---:|---:|
| 10 | 1 | 9.830 | 12.590 | 14.458 |
| 10 | 5 | 9.929 | 12.775 | 34.892 |
| 10 | 10 | 7.431 | 11.315 | 21.216 |
| 10 | 20 | 14.704 | 36.611 | 70.428 |
| 20 | 1 | 3.663 | 7.291 | 14.909 |
| 20 | 5 | 4.063 | 6.440 | 11.141 |
| 20 | 10 | 5.365 | 8.198 | 17.817 |
| 20 | 20 | 10.322 | 20.315 | 40.045 |

P95 represents the latency below which 95% of requests completed. P99 represents the latency below which 99% completed.

## 6. CPU, Memory and Database Connection Monitoring

### Pool size 10

| Workers | Process CPU (%) | System CPU (%) | Peak Heap (MB) | Peak Active Connections |
|---:|---:|---:|---:|---:|
| 1 | 25.47 | 86.09 | 96.19 | 1 |
| 5 | 25.36 | 61.86 | 95.56 | 5 |
| 10 | 29.41 | 77.88 | 141.99 | 10 |
| 20 | 29.34 | 81.54 | 226.90 | 10 |

### Pool size 20

| Workers | Process CPU (%) | System CPU (%) | Peak Heap (MB) | Peak Active Connections |
|---:|---:|---:|---:|---:|
| 1 | 21.83 | 54.63 | 89.77 | 1 |
| 5 | 29.97 | 63.58 | 138.17 | 5 |
| 10 | 27.68 | 75.21 | 215.71 | 10 |
| 20 | 33.06 | 96.61 | 253.23 | 20 |

The pool-size-10 configuration reached a maximum of 10 active connections, while the pool-size-20 configuration reached 20 active connections in its 20-worker run.

## 7. Performance Analysis

The benchmark results demonstrate that increasing the number of worker threads generally improved transaction throughput. However, the improvement was not proportional to the increase in concurrency.

With a pool size of 10, throughput increased from 101.24 TPS with one worker to 1,343.27 TPS with ten workers. Increasing the worker count to 20 resulted in only a small additional improvement to 1,359.40 TPS.

With a pool size of 20, throughput increased to 1,861.18 TPS with ten workers and reached 1,936.41 TPS with twenty workers.

Comparing the two pool configurations:

- At 10 workers, pool size 20 achieved approximately 38.6% higher throughput than pool size 10.
- At 20 workers, pool size 20 achieved approximately 42.4% higher throughput than pool size 10.
- Pool size 20 produced lower average latency than pool size 10 in all four worker configurations.
- Increasing concurrency also increased peak memory usage and CPU utilization in several configurations.
- With pool size 20, the 20-worker configuration achieved the highest throughput but also had higher average, P95 and P99 latency than the 10-worker configuration.

The results indicate that increasing the connection-pool size can improve throughput under concurrent workloads, although the benefit depends on the number of workers and available system resources.

## 8. Database Verification

Database verification was performed for each worker configuration.

The results confirmed:

- 100 dedicated performance accounts were available.
- 49,500 successful transaction records were created.
- 49,500 corresponding audit records were created.
- 500 invalid requests were rejected.
- Zero unexpected failure records were created.
- No negative account balances were detected.
- Each account received the expected successful deposits during the benchmark.
- Original account balances were restored after each benchmark configuration.

The transaction and audit record counts matched for every completed run.

## 9. Recommended Configuration

Based on the latest measurements, two configurations are noteworthy.

**Maximum throughput:**

- HikariCP pool size: 20
- Worker threads: 20
- Total throughput: 1,936.41 TPS
- Successful throughput: 1,917.05 TPS
- Average latency: 10.322 ms
- P95 latency: 20.315 ms
- P99 latency: 40.045 ms

**Balanced throughput and latency:**

- HikariCP pool size: 20
- Worker threads: 10
- Total throughput: 1,861.18 TPS
- Successful throughput: 1,842.57 TPS
- Average latency: 5.365 ms
- P95 latency: 8.198 ms
- P99 latency: 17.817 ms

The pool-size-20 and 10-worker configuration is a reasonable preliminary choice when balancing throughput, latency and memory utilization. The 20-worker configuration is preferable when maximizing throughput is the primary objective.

These recommendations are based on the tested development environment and should be validated under production-like workloads before deployment.

## 10. Conclusion

The performance tests evaluated the Banking Transaction System using 50,000 transaction requests under four worker-thread configurations and two HikariCP connection-pool settings.

Across all eight configurations, the system processed 49,500 successful transactions and rejected 500 invalid requests without unexpected failures.

The highest measured throughput was **1,936.41 transactions per second**, achieved with a connection-pool size of 20 and 20 worker threads.

The results demonstrate the importance of database connection-pool sizing, concurrency management, transaction handling and latency monitoring when developing a concurrent banking application.

The tests also verified transaction persistence, corresponding audit records and account-balance integrity.

## 11. Performance Metrics

- **Total TPS** = Total transaction requests / Execution time
- **Successful TPS** = Successful transactions / Execution time
- **Average latency** = Average time taken to process a request
- **P95 latency** = Latency below which 95% of requests completed
- **P99 latency** = Latency below which 99% of requests completed
- **Peak heap memory** = Highest observed Java heap usage during the benchmark

## 12. Test Execution

The performance benchmark was executed separately from the ordinary unit and integration test suite using the Maven performance profile.

The benchmark completed successfully for both connection-pool configurations.

- Pool size 10: BUILD SUCCESS
- Pool size 20: BUILD SUCCESS
- Benchmark configurations: 8
- Unexpected transaction failures: 0

The generated CSV files contain the detailed measurements for each configuration:

- `performance-results-pool-10.csv`
- `performance-results-pool-20.csv`
