
package com.banking.system;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.entity.Account;
import com.banking.system.enums.TransactionType;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankTransactionRepository;
import com.banking.system.service.TransactionService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import com.banking.system.exception.InsufficientBalanceException;

@SpringBootTest
class TransactionConcurrencyTest {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BankTransactionRepository transactionRepository;

    @Test
    void onlyOneWithdrawalShouldSucceedWhenBalanceIsInsufficientForBoth()
            throws Exception {

        String accountId = "ACC1001";

        BigDecimal initialBalance = new BigDecimal("10000.00");

        String transactionA = "CONC-A-" + UUID.randomUUID();
        String transactionB = "CONC-B-" + UUID.randomUUID();

        // This test is intentionally not @Transactional.
        // Worker threads must use independent database transactions.

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Test account not found"));

        BigDecimal originalBalance = account.getBalance();

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            // Prepare the account with the required starting balance.
            account.setBalance(initialBalance);
            accountRepository.saveAndFlush(account);

            Future<Boolean> threadA = executor.submit(() -> {
                ready.countDown();
                start.await();

                try {
                    transactionService.withdraw(
                            new TransactionRequest(
                                    transactionA,
                                    TransactionType.WITHDRAWAL,
                                    new BigDecimal("7000.00"),
                                    accountId,
                                    null
                            )
                    );
                    return true;
                } catch (InsufficientBalanceException exception) {
                    return false;
                }
            });

            Future<Boolean> threadB = executor.submit(() -> {
                ready.countDown();
                start.await();

                try {
                    transactionService.withdraw(
                            new TransactionRequest(
                                    transactionB,
                                    TransactionType.WITHDRAWAL,
                                    new BigDecimal("5000.00"),
                                    accountId,
                                    null
                            )
                    );
                    return true;
                } catch (InsufficientBalanceException exception) {
                    return false;
                }
            });

            // Wait until both threads are ready.
            assertTrue(ready.await(10, TimeUnit.SECONDS));

            // Release both threads together.
            start.countDown();

            boolean resultA = threadA.get(30, TimeUnit.SECONDS);
            boolean resultB = threadB.get(30, TimeUnit.SECONDS);

            int successfulWithdrawals =
                    (resultA ? 1 : 0) + (resultB ? 1 : 0);

            // Exactly one withdrawal must succeed.
            assertEquals(1, successfulWithdrawals);

            Account updatedAccount = accountRepository.findById(accountId)
                    .orElseThrow();

            BigDecimal finalBalance = updatedAccount.getBalance();

            // Balance must never become negative.
            assertTrue(finalBalance.compareTo(BigDecimal.ZERO) >= 0);

            // Expected balance: either 3000 or 5000.
            assertTrue(
                    finalBalance.compareTo(new BigDecimal("3000.00")) == 0
                            || finalBalance.compareTo(new BigDecimal("5000.00")) == 0,
                    "Unexpected final balance: " + finalBalance
            );

            // Exactly one successful transaction record should exist.
            int savedTransactions =
                    (transactionRepository.existsById(transactionA) ? 1 : 0)
                            + (transactionRepository.existsById(transactionB) ? 1 : 0);

            assertEquals(1, savedTransactions);

            System.out.println("Thread A success: " + resultA);
            System.out.println("Thread B success: " + resultB);
            System.out.println("Final account balance: " + finalBalance);

        } finally {
            // Wait for worker threads before restoring test data.
            executor.shutdown();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));

            Account accountToRestore = accountRepository.findById(accountId)
                    .orElseThrow();

            accountToRestore.setBalance(originalBalance);
            accountRepository.saveAndFlush(accountToRestore);
        }
    }




@Test
void simultaneousOppositeTransfersShouldCompleteSuccessfully()
        throws Exception {

    String accountA = "ACC1001";
    String accountB = "ACC1002";

    BigDecimal originalBalanceA = accountRepository.findById(accountA)
            .orElseThrow().getBalance();

    BigDecimal originalBalanceB = accountRepository.findById(accountB)
            .orElseThrow().getBalance();

    ExecutorService executor = Executors.newFixedThreadPool(2);

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);

    try {
        Future<?> threadA = executor.submit(() -> {
            ready.countDown();
            start.await();

            transactionService.transfer(
                    new TransactionRequest(
                            "CONC-TRANSFER-A-" + UUID.randomUUID(),
                            TransactionType.TRANSFER,
                            new BigDecimal("500.00"),
                            accountA,
                            accountB
                    )
            );

            return null;
        });

        Future<?> threadB = executor.submit(() -> {
            ready.countDown();
            start.await();

            transactionService.transfer(
                    new TransactionRequest(
                            "CONC-TRANSFER-B-" + UUID.randomUUID(),
                            TransactionType.TRANSFER,
                            new BigDecimal("500.00"),
                            accountB,
                            accountA
                    )
            );

            return null;
        });

        assertTrue(ready.await(10, TimeUnit.SECONDS));

        start.countDown();

        threadA.get(30, TimeUnit.SECONDS);
        threadB.get(30, TimeUnit.SECONDS);

        BigDecimal finalBalanceA = accountRepository.findById(accountA)
                .orElseThrow().getBalance();

        BigDecimal finalBalanceB = accountRepository.findById(accountB)
                .orElseThrow().getBalance();

        assertEquals(0, originalBalanceA.compareTo(finalBalanceA));
        assertEquals(0, originalBalanceB.compareTo(finalBalanceB));

        System.out.println("ACC1001 final balance: " + finalBalanceA);
        System.out.println("ACC1002 final balance: " + finalBalanceB);

    } finally {
        executor.shutdown();

        assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));

        Account restoreA = accountRepository.findById(accountA)
                .orElseThrow();

        Account restoreB = accountRepository.findById(accountB)
                .orElseThrow();

        restoreA.setBalance(originalBalanceA);
        restoreB.setBalance(originalBalanceB);

        accountRepository.saveAllAndFlush(
                java.util.List.of(restoreA, restoreB)
        );
    }
}

}
