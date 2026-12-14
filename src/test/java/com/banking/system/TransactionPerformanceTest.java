
package com.banking.system;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.entity.Account;
import com.banking.system.enums.TransactionType;
import com.banking.system.repository.AccountRepository;
import com.banking.system.service.TransactionService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class TransactionPerformanceTest {

    private static final int TOTAL_TRANSACTIONS = 50_000;
    private static final int ACCOUNT_COUNT = 100;

    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("100000.00");

    private static final BigDecimal VALID_AMOUNT = new BigDecimal("10.00");

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void runPerformanceBenchmark() throws Exception {

    
        List<String> accountIds = new ArrayList<>();

        for (int i = 1; i <= ACCOUNT_COUNT; i++) {

            String accountId = String.format("PERF_ACC_%03d", i);

            Account account = accountRepository.findById(accountId)
                    .orElseThrow(() -> new IllegalStateException("Performance account not found: " + accountId)
                    );

            if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
                throw new IllegalStateException(
                        "Account is not ACTIVE: " + accountId
                );
            }

            accountIds.add(accountId);
        }

        // Store original balances before benchmarking.
        Map<String, BigDecimal> originalBalances = new HashMap<>();

        for (String accountId : accountIds) {

            Account account = accountRepository.findById(accountId)
                    .orElseThrow();

            originalBalances.put(accountId, account.getBalance());
        }

        int[] workerCounts = {1, 5, 10, 20};

        StringBuilder csv = new StringBuilder();

        csv.append("Workers,Total,Success,Failed,ElapsedSeconds,TPS,SuccessfulTPS\n");

        try {

            for (int workers : workerCounts) {

                resetAccountBalances(accountIds);
                System.out.println("\nStarting benchmark with " + workers + " workers...");

                List<Callable<Boolean>> tasks = createTransactionTasks(accountIds);

                ExecutorService executor =  Executors.newFixedThreadPool(workers);

                long startTime = System.nanoTime();

                List<Future<Boolean>> results;

                try {

                    results = executor.invokeAll(tasks);
                
                } finally {

                    executor.shutdown();

                    if (!executor.awaitTermination(2, TimeUnit.MINUTES)) {
                        executor.shutdownNow();
                        throw new IllegalStateException( "Benchmark workers did not terminate in time.");
                    }
                }

                long endTime = System.nanoTime();
                long successCount = 0;
                long failedCount = 0;

                for (Future<Boolean> result : results) {

                    if (result.get()) {
                        successCount++;
                    } else {
                        failedCount++;
                    }
                }
                double elapsedSeconds = (endTime - startTime) / 1_000_000_000.0;

                double tps = TOTAL_TRANSACTIONS / elapsedSeconds;
                double successfulTps = successCount / elapsedSeconds;
                System.out.println("Workers: " + workers);
                System.out.println("Total: " + TOTAL_TRANSACTIONS);
                System.out.println("Successful: " + successCount);
                System.out.println("Failed/Rejected: " + failedCount);

                System.out.printf("Time: %.2f seconds%n", elapsedSeconds);

                System.out.printf("TPS: %.2f%n", tps);

                assertEquals(50_000, successCount + failedCount);

                assertEquals(49_500, successCount, "Unexpected successful transaction count");

                assertEquals(
                        500,
                        failedCount,
                        "Unexpected failed transaction count"
                );

        csv.append(String.format(
                        java.util.Locale.US,
                        "%d,%d,%d,%d,%.3f,%.2f%n",
                        workers,
                        TOTAL_TRANSACTIONS,
                        successCount,
                        failedCount,
                        elapsedSeconds,
                        tps,
                        successfulTps
                ));
            }

        } 
        finally {

            restoreOriginalBalances(originalBalances);
        }

        Files.writeString(
                Path.of("performance-results.csv"),
                csv.toString()
        );

        System.out.println(
                "\nPerformance results saved to performance-results.csv"
        );
    }

    private List<Callable<Boolean>> createTransactionTasks(
            List<String> accountIds) {

        List<Callable<Boolean>> tasks = new ArrayList<>();

        String runId = UUID.randomUUID().toString();

        for (int i = 0; i < TOTAL_TRANSACTIONS; i++) {

            final int index = i;

            tasks.add(() -> {

                String accountId =
                        accountIds.get(index % accountIds.size());

                // Every 100th request is deliberately invalid.
                BigDecimal amount =
                        (index % 100 == 0)
                                ? new BigDecimal("-10.00")
                                : VALID_AMOUNT;

                String transactionId =
                        "PERF-" + runId + "-" + index;

                TransactionRequest request =
                        new TransactionRequest(
                                transactionId,
                                TransactionType.DEPOSIT,
                                amount,
                                null,
                                accountId
                        );

                try {

                    TransactionResponse response =
                            transactionService.deposit(request);

                    return response != null
                            && response.status().name().equals("SUCCESS");

                } catch (RuntimeException exception) {

                    return false;
                }
            });
        }

        return tasks;
    }

    private void resetAccountBalances(List<String> accountIds) {

        for (String accountId : accountIds) {

            Account account = accountRepository.findById(accountId)
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Test account not found: " + accountId
                            )
                    );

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
}
  