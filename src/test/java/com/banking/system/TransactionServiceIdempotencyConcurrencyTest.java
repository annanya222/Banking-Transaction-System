
package com.banking.system;

import com.banking.system.entity.Account;
import com.banking.system.entity.AccountStatus;
import com.banking.system.entity.Customer;
import com.banking.system.entity.User;
import com.banking.system.enums.Role;
import com.banking.system.enums.TransactionType;
import com.banking.system.dto.TransactionRequest;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankTransactionRepository;
import com.banking.system.repository.CustomerRepository;
import com.banking.system.repository.UserRepository;
import com.banking.system.service.TransactionService;
import com.banking.system.exception.DuplicateTransactionException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TransactionServiceIdempotencyConcurrencyTest {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BankTransactionRepository bankTransactionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Customer customer;
    private Account account;
    private User user;

    private String accountId;
    private String email;
    private String transactionId;

    private BigDecimal initialBalance;

    @BeforeEach
    void setUp() {

        email = "idempotency-" + UUID.randomUUID() + "@test.com";
        accountId = "T-" + UUID.randomUUID().toString().substring(0, 12);
        transactionId = "TX-" + UUID.randomUUID();

        initialBalance = new BigDecimal("10000.00");

        customer = new Customer();
        customer.setFullName("Idempotency Test Customer");
        customer.setEmail(email);
        customer.setPhone("9" + String.valueOf(
                Math.abs(UUID.randomUUID().hashCode())
        ).substring(0, 9));

        customer = customerRepository.saveAndFlush(customer);

        user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("testPassword123"));
        user.setRole(Role.CUSTOMER);
        user.setCustomer(customer);

        userRepository.saveAndFlush(user);

        account = new Account();
        account.setAccountId(accountId);
        account.setCustomer(customer);
        account.setBalance(initialBalance);
        account.setStatus(AccountStatus.ACTIVE);

        accountRepository.saveAndFlush(account);
    }

    @AfterEach
    void cleanUp() {

        if (transactionId != null) {

            jdbcTemplate.update(
                    "DELETE FROM transaction_audit WHERE transaction_id = ?",
                    transactionId
            );

            if (bankTransactionRepository.existsById(transactionId)) {
                bankTransactionRepository.deleteById(transactionId);
            }
        }

        if (accountId != null && accountRepository.existsById(accountId)) {
            accountRepository.deleteById(accountId);
        }

        if (user != null) {
            userRepository.delete(user);
        }

        if (customer != null) {
            customerRepository.delete(customer);
        }
    }

    @Test
    void simultaneousSameDepositShouldCreditAccountOnlyOnce()
            throws Exception {

        TransactionRequest request = new TransactionRequest(
                transactionId,
                TransactionType.DEPOSIT,
                new BigDecimal("1000.00"),
                null,
                accountId
        );

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {

            Future<TransactionResponse> first = executor.submit(() -> {
                ready.countDown();
                start.await();
                return transactionService.deposit(request, email);
            });

            Future<TransactionResponse> second = executor.submit(() -> {
                ready.countDown();
                start.await();
                return transactionService.deposit(request, email);
            });

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            start.countDown();

            TransactionResponse firstResponse =
                    first.get(30, TimeUnit.SECONDS);

            TransactionResponse secondResponse =
                    second.get(30, TimeUnit.SECONDS);

            BigDecimal finalBalance =
                    accountRepository.findById(accountId)
                            .orElseThrow()
                            .getBalance();

            assertEquals(
                    0,
                    finalBalance.compareTo(
                            initialBalance.add(new BigDecimal("1000.00"))
                    ),
                    "The account should receive the deposit only once."
            );

            assertTrue(
                    bankTransactionRepository.existsById(transactionId),
                    "The transaction record should exist."
            );

            assertNotNull(firstResponse);
            assertNotNull(secondResponse);

            assertEquals(transactionId, firstResponse.transactionId());
            assertEquals(transactionId, secondResponse.transactionId());

            assertEquals(
                    firstResponse.status(),
                    secondResponse.status(),
                    "Both requests should return the same transaction status."
            );

        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));
        }
    }

    @Test
    void simultaneousSameTransactionIdWithDifferentAmountsShouldRejectDuplicate()
            throws Exception {

        TransactionRequest requestA = new TransactionRequest(
                transactionId,
                TransactionType.DEPOSIT,
                new BigDecimal("1000.00"),
                null,
                accountId
        );

        TransactionRequest requestB = new TransactionRequest(
                transactionId,
                TransactionType.DEPOSIT,
                new BigDecimal("2000.00"),
                null,
                accountId
        );

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {

            Future<Boolean> first = executor.submit(() -> {
                ready.countDown();
                start.await();

                try {
                    transactionService.deposit(requestA, email);
                    return true;
                } catch (DuplicateTransactionException exception) {
                    return false;
                }
            });

            Future<Boolean> second = executor.submit(() -> {
                ready.countDown();
                start.await();

                try {
                    transactionService.deposit(requestB, email);
                    return true;
                } catch (DuplicateTransactionException exception) {
                    return false;
                }
            });

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            start.countDown();

            boolean firstSucceeded = first.get(30, TimeUnit.SECONDS);
            boolean secondSucceeded = second.get(30, TimeUnit.SECONDS);

            assertNotEquals(
                    firstSucceeded,
                    secondSucceeded,
                    "Exactly one request should succeed."
            );

            BigDecimal finalBalance =
                    accountRepository.findById(accountId)
                            .orElseThrow()
                            .getBalance();

            BigDecimal expectedBalance = firstSucceeded
                    ? initialBalance.add(new BigDecimal("1000.00"))
                    : initialBalance.add(new BigDecimal("2000.00"));

            assertEquals(
                    0,
                    expectedBalance.compareTo(finalBalance),
                    "Only the amount from the successful request should be credited."
            );

            assertTrue(
                    bankTransactionRepository.existsById(transactionId),
                    "The transaction should be saved."
            );

            System.out.println("First request succeeded: " + firstSucceeded);
            System.out.println("Second request succeeded: " + secondSucceeded);
            System.out.println("Final balance: " + finalBalance);

        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));
        }
    }
}
