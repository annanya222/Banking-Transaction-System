# Banking Transaction System - Performance Testing Report

## 1. Objective

To evaluate the performance of the Banking Transaction System under different levels of concurrency and examine the effect of database connection-pool configuration.

The testing focuses on transaction throughput, response latency, CPU and memory utilization, database connection usage, and transaction data integrity.

## 2. Benchmark Configuration

- Total requests per configuration: 50,000
- Valid requests: 49,500
- Invalid requests: 500
- Active test accounts: 100
- Worker configurations: 1, 5, 10 and 20 threads
- Transaction type: Deposit
- Valid transaction amount: Rs. 10
- Invalid transaction amount: -Rs. 10
- Database: MySQL
- Connection pool: HikariCP
- Connection-pool sizes tested: 10 and 20

Each worker configuration was tested separately. Account balances were reset to their starting values before each configuration, and original balances were restored after the benchmark.

## 3. Experiment 1 - HikariCP Pool Size 10

| Workers | Total TPS | Successful TPS | Execution Time (s) |
|---:|---:|---:|---:|
| 1 | 327.15 | 323.88 | 152.834 |
| 5 | 1,184.96 | 1,173.11 | 42.195 |
| 10 | 1,815.38 | 1,797.23 | 27.542 |
| 20 | 1,679.74 | 1,662.94 | 29.767 |

All configurations processed 49,500 successful requests and rejected 500 invalid requests, with zero unexpected failures.

## 4. Experiment 2 - HikariCP Pool Size 20

| Workers | Total TPS | Successful TPS | Execution Time (s) |
|---:|---:|---:|---:|
| 1 | 226.11 | 223.85 | 221.132 |
| 5 | 1,294.97 | 1,282.02 | 38.611 |
| 10 | 1,699.11 | 1,682.12 | 29.427 |
| 20 | 2,119.88 | 2,098.68 | 23.586 |

All configurations processed 49,500 successful requests and rejected 500 invalid requests, with zero unexpected failures.

## 5. Detailed Latency Comparison

Latency measurements help evaluate how quickly the system processes individual requests.

| Pool | Workers | Average (ms) | P95 (ms) | P99 (ms) |
|---:|---:|---:|---:|---:|
| 10 | 1 | 3.040 | 5.461 | 13.785 |
| 10 | 5 | 4.210 | 6.827 | 15.019 |
| 10 | 10 | 5.498 | 8.916 | 17.178 |
| 10 | 20 | 11.890 | 29.240 | 49.636 |
| 20 | 1 | 4.397 | 9.193 | 14.605 |
| 20 | 5 | 3.851 | 5.805 | 9.860 |
| 20 | 10 | 5.875 | 9.404 | 36.969 |
| 20 | 20 | 9.422 | 15.207 | 27.991 |

P95 represents the latency below which 95% of requests completed. P99 represents the latency below which 99% completed.

## 6. CPU, Memory and Database Connection Monitoring

### Pool size 10

| Workers | Process CPU (%) | System CPU (%) | Peak Heap (MB) | Peak Active Connections | Peak Total Connections |
|---:|---:|---:|---:|---:|---:|
| 1 | 19.41 | 33.94 | 96.30 | 1 | 10 |
| 5 | 18.02 | 50.38 | 140.89 | 5 | 10 |
| 10 | 28.66 | 88.61 | 165.34 | 10 | 10 |
| 20 | 30.59 | 83.41 | 169.71 | 10 | 10 |

### Pool size 20

| Workers | Process CPU (%) | System CPU (%) | Peak Heap (MB) | Peak Active Connections | Peak Total Connections |
|---:|---:|---:|---:|---:|---:|
| 1 | 25.06 | 63.57 | 184.09 | 1 | 20 |
| 5 | 18.68 | 48.90 | 173.27 | 5 | 20 |
| 10 | 27.38 | 73.98 | 176.87 | 10 | 20 |
| 20 | 34.53 | 98.23 | 180.14 | 20 | 20 |

The pool-size-10 configuration reached a maximum of 10 active connections. The pool-size-20 configuration reached 20 active connections in its 20-worker run.

## 7. Performance Analysis

The fresh benchmark results show that increasing worker concurrency generally improved throughput initially, but the effect varied with the connection-pool size.

With a pool size of 10, throughput increased from 327.15 TPS with one worker to 1,815.38 TPS with ten workers. Increasing the worker count to 20 reduced throughput to 1,679.74 TPS.

With a pool size of 20, throughput increased from 226.11 TPS with one worker to 2,119.88 TPS with twenty workers.

Comparing the two pool configurations:

- At 10 workers, pool size 10 achieved approximately 6.8% higher throughput than pool size 20.
- At 20 workers, pool size 20 achieved approximately 26.2% higher throughput than pool size 10.
- At 10 workers, pool size 10 also recorded slightly lower average and P95 latency than pool size 20.
- At 20 workers, pool size 20 recorded lower average, P95 and P99 latency than pool size 10.
- The highest throughput was achieved with pool size 20 and 20 workers.
- The highest system CPU measurement was 98.23% in the pool-size-20, 20-worker configuration.
- Peak heap usage and active database connections varied across configurations.

These results indicate that the best-performing connection-pool and worker configuration depends on the concurrency level and the performance metric being prioritized. Increasing the connection-pool size does not guarantee higher throughput in every configuration.

## 8. Database Verification

Database verification was performed for each worker configuration.

The results confirmed:

- 100 dedicated performance accounts were available.
- 49,500 successful transaction records were created per configuration.
- 49,500 corresponding audit records were created per configuration.
- 500 invalid requests were rejected per configuration.
- Zero unexpected failure records were created.
- No negative account balances were detected.
- Original account balances were restored after each benchmark configuration.

The transaction and audit record counts matched for every completed run.

## 9. Recommended Configuration

Based on the fresh measurements, two configurations are noteworthy.

**Maximum measured throughput:**

- HikariCP pool size: 20
- Worker threads: 20
- Total throughput: 2,119.88 TPS
- Successful throughput: 2,098.68 TPS
- Average latency: 9.422 ms
- P95 latency: 15.207 ms
- P99 latency: 27.991 ms
- Peak heap: 180.14 MB
- Peak system CPU: 98.23%

**Balanced throughput and latency:**

- HikariCP pool size: 10
- Worker threads: 10
- Total throughput: 1,815.38 TPS
- Successful throughput: 1,797.23 TPS
- Average latency: 5.498 ms
- P95 latency: 8.916 ms
- P99 latency: 17.178 ms
- Peak heap: 165.34 MB
- Peak system CPU: 88.61%

The pool-size-10 and 10-worker configuration is a reasonable preliminary choice when balancing throughput and latency. The pool-size-20 and 20-worker configuration is preferable when maximizing throughput is the primary objective.

These recommendations are based on the tested development environment and should be validated under production-like workloads before deployment.

## 10. Conclusion

The performance tests evaluated the Banking Transaction System using 50,000 transaction requests under four worker-thread configurations and two HikariCP connection-pool settings.

Across all eight configurations, the system processed 49,500 successful transactions and rejected 500 invalid requests without unexpected failures.

The highest measured throughput was **2,119.88 transactions per second**, achieved with a connection-pool size of 20 and 20 worker threads.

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