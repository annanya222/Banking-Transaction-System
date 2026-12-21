
package com.banking.system;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.entity.Account;
import com.banking.system.entity.AccountStatus;
import com.banking.system.enums.TransactionStatus;
import com.banking.system.enums.TransactionType;
import com.banking.system.exception.InvalidTransactionException;
import com.banking.system.repository.AccountRepository;
import com.banking.system.service.TransactionExecutionService;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

import com.sun.management.OperatingSystemMXBean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;

import java.lang.management.ManagementFactory;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ScheduledExecutorService;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("performance")
@SpringBootTest
@ActiveProfiles("performance")
class TransactionPerformanceTest {

    private static final int TOTAL_TRANSACTIONS = 50_000;
    private static final int ACCOUNT_COUNT = 100;

    private static final int EXPECTED_SUCCESS = 49_500;
    private static final int EXPECTED_REJECTED = 500;

    private static final BigDecimal INITIAL_BALANCE =
            new BigDecimal("100000.00");

    private static final BigDecimal VALID_AMOUNT =
            new BigDecimal("10.00");

    private static final BigDecimal EXPECTED_FINAL_BALANCE =
            new BigDecimal("104950.00");

    @Autowired
    private TransactionExecutionService transactionService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Value("${spring.datasource.hikari.maximum-pool-size:20}")
    private int poolSize;

    @Test
    void runPerformanceBenchmark() throws Exception {

        List<String> accountIds = new ArrayList<>();

        Map<String, BigDecimal> originalBalances = new HashMap<>();

        for (int i = 1; i <= ACCOUNT_COUNT; i++) {

            String accountId = String.format("PERF_ACC_%03d", i);

            Account account = accountRepository.findById(accountId)
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Performance account not found: " + accountId
                            )
                    );

            if (account.getStatus() != AccountStatus.ACTIVE) {
                throw new IllegalStateException(
                        "Account is not ACTIVE: " + accountId
                );
            }

            accountIds.add(accountId);
            originalBalances.put(accountId, account.getBalance());
        }

        StringBuilder csv = new StringBuilder();

        csv.append(
                "PoolSize,Workers,Total,Success,Rejected,Failed,"
                + "ElapsedSeconds,TPS,SuccessfulTPS,"
                + "AverageLatencyMs,P95LatencyMs,P99LatencyMs,"
                + "PeakProcessCPUPercent,PeakSystemCPUPercent,"
                + "PeakHeapMB,PeakActiveConnections,PeakTotalConnections,"
                + "TransactionRecords,AuditRecords,FailureRecords\n"
        );

        int[] workerCounts = {1, 5, 10, 20};

        try {

            for (int workers : workerCounts) {

                resetAccountBalances(accountIds);

                String runId = UUID.randomUUID().toString();
                String transactionPrefix = "PERF-" + runId + "-%";

                System.out.println("\n==================================");
                System.out.println("Pool size: " + poolSize);
                System.out.println("Workers: " + workers);
                System.out.println("Starting 50,000 requests...");
                System.out.println("==================================");

                try {

                    List<Callable<RequestResult>> tasks =
                            createTransactionTasks(accountIds, runId);

                   ExecutorService executor = new ThreadPoolExecutor(
        workers,
        workers,
        0L,
        TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(TOTAL_TRANSACTIONS),
        new ThreadPoolExecutor.AbortPolicy()
);

                    MetricsCollector metrics =
                            new MetricsCollector(dataSource);

                    metrics.start();

                    long startTime = System.nanoTime();

                    List<Future<RequestResult>> futures;

                    try {

                        futures = executor.invokeAll(tasks);

                    } finally {

                        executor.shutdown();

                        if (!executor.awaitTermination(
                                5, TimeUnit.MINUTES)) {

                            executor.shutdownNow();

                            throw new IllegalStateException(
                                    "Benchmark workers did not terminate."
                            );
                        }
                    }

                    long endTime = System.nanoTime();

                    metrics.stop();

                    long successCount = 0;
                    long rejectedCount = 0;
                    long failedCount = 0;

                    List<Long> latencies = new ArrayList<>();

                    for (Future<RequestResult> future : futures) {

                        RequestResult result = future.get();

                        latencies.add(result.latencyNanos());

                        switch (result.outcome()) {

                            case "SUCCESS" -> successCount++;

                            case "REJECTED" -> rejectedCount++;

                            case "FAILED" -> failedCount++;
                        }
                    }

                    double elapsedSeconds =
                            (endTime - startTime) / 1_000_000_000.0;

                    double tps = TOTAL_TRANSACTIONS / elapsedSeconds;

                    double successfulTps =
                            successCount / elapsedSeconds;

                    double averageLatency =
                            latencies.stream()
                                    .mapToLong(Long::longValue)
                                    .average()
                                    .orElse(0.0) / 1_000_000.0;

                    double p95Latency =
                            percentile(latencies, 95);

                    double p99Latency =
                            percentile(latencies, 99);

                    // Verify request counts.

                    assertEquals(
                            TOTAL_TRANSACTIONS,
                            successCount + rejectedCount + failedCount
                    );

                    assertEquals(EXPECTED_SUCCESS, successCount);
                    assertEquals(EXPECTED_REJECTED, rejectedCount);
                    assertEquals(0, failedCount);

                    // Verify actual database records.

                    long transactionRecords = jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM bank_transactions "
                                    + "WHERE transaction_id LIKE ? "
                                    + "AND status = 'SUCCESS'",
                            Long.class,
                            transactionPrefix
                    );

                    long auditRecords = jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM transaction_audit "
                                    + "WHERE transaction_id LIKE ? "
                                    + "AND action = 'SUCCESS'",
                            Long.class,
                            transactionPrefix
                    );

                    long failureRecords = jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM failed_transactions "
                                    + "WHERE transaction_id LIKE ?",
                            Long.class,
                            transactionPrefix
                    );

                    assertEquals(EXPECTED_SUCCESS, transactionRecords);
                    assertEquals(EXPECTED_SUCCESS, auditRecords);
                    assertEquals(0, failureRecords);

                    // Verify final balance of every account.

                    for (String accountId : accountIds) {

                        Account account = accountRepository.findById(accountId)
                                .orElseThrow();

                        assertEquals(
                                0,
                                EXPECTED_FINAL_BALANCE.compareTo(
                                        account.getBalance()
                                ),
                                "Incorrect final balance: " + accountId
                        );
                    }

                    System.out.println("\nBENCHMARK RESULTS");

                    System.out.println("Pool size: " + poolSize);
                    System.out.println("Workers: " + workers);

                    System.out.println("Successful: " + successCount);
                    System.out.println("Rejected: " + rejectedCount);
                    System.out.println("Failed: " + failedCount);

                    System.out.printf(
                            "Elapsed time: %.2f seconds%n",
                            elapsedSeconds
                    );

                    System.out.printf("TPS: %.2f%n", tps);
                    System.out.printf(
                            "Successful TPS: %.2f%n",
                            successfulTps
                    );

                    System.out.printf(
                            "Average latency: %.3f ms%n",
                            averageLatency
                    );

                    System.out.printf(
                            "P95 latency: %.3f ms%n",
                            p95Latency
                    );

                    System.out.printf(
                            "P99 latency: %.3f ms%n",
                            p99Latency
                    );

                    System.out.println(
                            "Transaction records: " + transactionRecords
                    );

                    System.out.println(
                            "Audit records: " + auditRecords
                    );

                    System.out.println(
                            "Failure records: " + failureRecords
                    );

                    System.out.printf(
                            "Peak process CPU: %.2f%%%n",
                            metrics.peakProcessCpu() * 100
                    );

                    System.out.printf(
                            "Peak system CPU: %.2f%%%n",
                            metrics.peakSystemCpu() * 100
                    );

                    System.out.printf(
                            "Peak heap memory: %.2f MB%n",
                            metrics.peakHeapMb()
                    );

                    System.out.println(
                            "Peak active connections: "
                                    + metrics.peakActiveConnections()
                    );

                    System.out.println(
                            "Peak total connections: "
                                    + metrics.peakTotalConnections()
                    );

                    csv.append(String.format(
                            java.util.Locale.US,
                            "%d,%d,%d,%d,%d,%d,%.3f,%.2f,%.2f,"
                                    + "%.3f,%.3f,%.3f,%.2f,%.2f,"
                                    + "%.2f,%d,%d,%d,%d,%d%n",

                            poolSize,
                            workers,
                            TOTAL_TRANSACTIONS,
                            successCount,
                            rejectedCount,
                            failedCount,
                            elapsedSeconds,
                            tps,
                            successfulTps,
                            averageLatency,
                            p95Latency,
                            p99Latency,
                            metrics.peakProcessCpu() * 100,
                            metrics.peakSystemCpu() * 100,
                            metrics.peakHeapMb(),
                            metrics.peakActiveConnections(),
                            metrics.peakTotalConnections(),
                            transactionRecords,
                            auditRecords,
                            failureRecords
                    ));

                } finally {

                    // Keep the dedicated database clean between runs.

                    deleteBenchmarkRecords(transactionPrefix);
                }
            }

        } finally {

            restoreOriginalBalances(originalBalances);
        }

        Path output = Path.of("performance-results-pool-" + poolSize + ".csv");

        Files.writeString(
                output,
                csv.toString(),
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        );

        System.out.println(
                "\nPerformance results saved to: " + output.toAbsolutePath()
        );
    }

    private List<Callable<RequestResult>> createTransactionTasks(
            List<String> accountIds,
            String runId) {

        List<Callable<RequestResult>> tasks = new ArrayList<>();

        for (int i = 0; i < TOTAL_TRANSACTIONS; i++) {

            final int index = i;

            tasks.add(() -> {

                boolean invalid = index % 100 == 0;

                // Distribute valid requests evenly across all accounts.
                int accountIndex;

                if (invalid) {

                    accountIndex = (index / 100) % ACCOUNT_COUNT;

                } else {

                    int validIndex = index - (index / 100) - 1;

                    accountIndex = validIndex % ACCOUNT_COUNT;
                }

                String accountId = accountIds.get(accountIndex);

                BigDecimal amount = invalid
                        ? new BigDecimal("-10.00")
                        : VALID_AMOUNT;

                String transactionId =
                        "PERF-" + runId + "-" + index;

                TransactionRequest request = new TransactionRequest(
                        transactionId,
                        TransactionType.DEPOSIT,
                        amount,
                        null,
                        accountId
                );

                long start = System.nanoTime();

                try {

                    TransactionResponse response =
                            transactionService.deposit(request);

                    long latency = System.nanoTime() - start;

                    if (response != null
                            && response.status() == TransactionStatus.SUCCESS) {

                        return new RequestResult("SUCCESS", latency);
                    }

                    return new RequestResult("FAILED", latency);

                } catch (InvalidTransactionException exception) {

                    long latency = System.nanoTime() - start;

                    return new RequestResult("REJECTED", latency);

                } catch (RuntimeException exception) {

                    long latency = System.nanoTime() - start;

                    System.err.println(
                            "Unexpected benchmark failure: "
                                    + transactionId + " - "
                                    + exception.getMessage()
                    );

                    return new RequestResult("FAILED", latency);
                }
            });
        }

        return tasks;
    }

    private double percentile(List<Long> values, int percentile) {

        long[] sorted = values.stream()
                .mapToLong(Long::longValue)
                .toArray();

        Arrays.sort(sorted);

        int index = (int) Math.ceil(
                percentile / 100.0 * sorted.length
        ) - 1;

        return sorted[Math.max(0, index)] / 1_000_000.0;
    }

    private void resetAccountBalances(List<String> accountIds) {

        for (String accountId : accountIds) {

            Account account = accountRepository.findById(accountId)
                    .orElseThrow();

            account.setBalance(INITIAL_BALANCE);

            accountRepository.save(account);
        }

        accountRepository.flush();
    }

    private void restoreOriginalBalances(
            Map<String, BigDecimal> originalBalances) {

        for (Map.Entry<String, BigDecimal> entry :
                originalBalances.entrySet()) {

            Account account = accountRepository.findById(entry.getKey())
                    .orElseThrow();

            account.setBalance(entry.getValue());

            accountRepository.save(account);
        }

        accountRepository.flush();
    }

    private void deleteBenchmarkRecords(String transactionPrefix) {

        jdbcTemplate.update(
                "DELETE FROM transaction_audit WHERE transaction_id LIKE ?",
                transactionPrefix
        );

        jdbcTemplate.update(
                "DELETE FROM failed_transactions WHERE transaction_id LIKE ?",
                transactionPrefix
        );

        jdbcTemplate.update(
                "DELETE FROM bank_transactions WHERE transaction_id LIKE ?",
                transactionPrefix
        );
    }

    private record RequestResult(
            String outcome,
            long latencyNanos
    ) {
    }

    private static class MetricsCollector {

        private final HikariDataSource hikariDataSource;
        private final HikariPoolMXBean poolBean;

        private final OperatingSystemMXBean osBean;

        private final ScheduledExecutorService sampler =
                Executors.newSingleThreadScheduledExecutor();

        private final AtomicLong peakHeapBytes = new AtomicLong();

        private final AtomicLong peakActiveConnections =
                new AtomicLong();

        private final AtomicLong peakTotalConnections =
                new AtomicLong();

        private final AtomicReference<Double> peakProcessCpu =
                new AtomicReference<>(0.0);

        private final AtomicReference<Double> peakSystemCpu =
                new AtomicReference<>(0.0);

        MetricsCollector(DataSource dataSource) throws Exception {

            this.hikariDataSource =
                    dataSource.unwrap(HikariDataSource.class);

            this.poolBean =
                    hikariDataSource.getHikariPoolMXBean();

            this.osBean =
                    (OperatingSystemMXBean)
                            ManagementFactory.getOperatingSystemMXBean();
        }

        void start() {

            sampler.scheduleAtFixedRate(
                    this::sample,
                    0,
                    100,
                    TimeUnit.MILLISECONDS
            );
        }

        private void sample() {

            Runtime runtime = Runtime.getRuntime();

            long usedHeap =
                    runtime.totalMemory() - runtime.freeMemory();

            peakHeapBytes.accumulateAndGet(
                    usedHeap,
                    Math::max
            );

            if (poolBean != null) {

                peakActiveConnections.accumulateAndGet(
                        poolBean.getActiveConnections(),
                        Math::max
                );

                peakTotalConnections.accumulateAndGet(
                        poolBean.getTotalConnections(),
                        Math::max
                );
            }

            double processCpu = osBean.getProcessCpuLoad();
            double systemCpu = osBean.getCpuLoad();

            if (processCpu >= 0) {

                peakProcessCpu.updateAndGet(
                        old -> Math.max(old, processCpu)
                );
            }

            if (systemCpu >= 0) {

                peakSystemCpu.updateAndGet(
                        old -> Math.max(old, systemCpu)
                );
            }
        }

        void stop() throws InterruptedException {

            sampler.shutdown();

            if (!sampler.awaitTermination(5, TimeUnit.SECONDS)) {
                sampler.shutdownNow();
            }

            sample();
        }

        double peakHeapMb() {
            return peakHeapBytes.get() / (1024.0 * 1024.0);
        }

        double peakProcessCpu() {
            return peakProcessCpu.get();
        }

        double peakSystemCpu() {
            return peakSystemCpu.get();
        }

        long peakActiveConnections() {
            return peakActiveConnections.get();
        }

        long peakTotalConnections() {
            return peakTotalConnections.get();
        }
    }
}
