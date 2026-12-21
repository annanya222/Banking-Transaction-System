
package com.banking.system;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.entity.Account;
import com.banking.system.entity.AccountStatus;
import com.banking.system.enums.TransactionType;
import com.banking.system.exception.AccountInactiveException;
import com.banking.system.exception.InsufficientBalanceException;
import com.banking.system.exception.AccountNotFoundException;
import com.banking.system.exception.InvalidTransactionException;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankTransactionRepository;
import com.banking.system.service.TransactionExecutionService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TransactionValidationTest {

    @Autowired
    private TransactionExecutionService transactionService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BankTransactionRepository transactionRepository;

    @Test
    void validDepositShouldIncreaseBalance() {

        String accountId = "ACC1001";
        Account account = accountRepository.findById(accountId).orElseThrow();

        BigDecimal originalBalance = account.getBalance();

        try {
            transactionService.deposit(
                    new TransactionRequest(
                            "VALID-DEP-" + UUID.randomUUID(),
                            TransactionType.DEPOSIT,
                            new BigDecimal("1000.00"),
                            null,
                            accountId
                    )
            );

            Account updated = accountRepository.findById(accountId).orElseThrow();

            assertEquals(
                    0,
                    originalBalance.add(new BigDecimal("1000.00"))
                            .compareTo(updated.getBalance())
            );

        } finally {
            restoreBalance(accountId, originalBalance);
        }
    }

    @Test
    void invalidDepositAmountShouldBeRejected() {

        TransactionRequest request = new TransactionRequest(
                "INVALID-DEP-" + UUID.randomUUID(),
                TransactionType.DEPOSIT,
                new BigDecimal("-100.00"),
                null,
                "ACC1001"
        );

        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.deposit(request)
        );
    }

    @Test
    void depositToInactiveAccountShouldBeRejected() {

        testInactiveAccount(
                TransactionType.DEPOSIT,
                null,
                "ACC1001"
        );
    }

    @Test
    void validWithdrawalShouldDecreaseBalance() {

        String accountId = "ACC1001";
        Account account = accountRepository.findById(accountId).orElseThrow();

        BigDecimal originalBalance = account.getBalance();

        try {
            transactionService.withdraw(
                    new TransactionRequest(
                            "VALID-WD-" + UUID.randomUUID(),
                            TransactionType.WITHDRAWAL,
                            new BigDecimal("500.00"),
                            accountId,
                            null
                    )
            );

            Account updated = accountRepository.findById(accountId).orElseThrow();

            assertEquals(
                    0,
                    originalBalance.subtract(new BigDecimal("500.00"))
                            .compareTo(updated.getBalance())
            );

        } finally {
            restoreBalance(accountId, originalBalance);
        }
    }

    @Test
    void withdrawalWithInsufficientBalanceShouldFail() {

        String accountId = "ACC1001";
        Account account = accountRepository.findById(accountId).orElseThrow();

        BigDecimal originalBalance = account.getBalance();

        try {
            account.setBalance(new BigDecimal("100.00"));
            accountRepository.saveAndFlush(account);

            TransactionRequest request = new TransactionRequest(
                    "INSUFFICIENT-WD-" + UUID.randomUUID(),
                    TransactionType.WITHDRAWAL,
                    new BigDecimal("500.00"),
                    accountId,
                    null
            );

            assertThrows(
                    InsufficientBalanceException.class,
                    () -> transactionService.withdraw(request)
            );

            Account unchanged = accountRepository.findById(accountId).orElseThrow();

            assertEquals(
                    0,
                    new BigDecimal("100.00").compareTo(unchanged.getBalance())
            );

        } finally {
            restoreBalance(accountId, originalBalance);
        }
    }

    @Test
    void validTransferShouldMoveMoneyBetweenAccounts() {

        String sourceId = "ACC1001";
        String destinationId = "ACC1002";

        BigDecimal originalSource =
                accountRepository.findById(sourceId).orElseThrow().getBalance();

        BigDecimal originalDestination =
                accountRepository.findById(destinationId).orElseThrow().getBalance();

        try {
            transactionService.transfer(
                    new TransactionRequest(
                            "VALID-TR-" + UUID.randomUUID(),
                            TransactionType.TRANSFER,
                            new BigDecimal("500.00"),
                            sourceId,
                            destinationId
                    )
            );

            BigDecimal sourceBalance =
                    accountRepository.findById(sourceId).orElseThrow().getBalance();

            BigDecimal destinationBalance =
                    accountRepository.findById(destinationId).orElseThrow().getBalance();

            assertEquals(
                    0,
                    originalSource.subtract(new BigDecimal("500.00"))
                            .compareTo(sourceBalance)
            );

            assertEquals(
                    0,
                    originalDestination.add(new BigDecimal("500.00"))
                            .compareTo(destinationBalance)
            );

        } finally {
            restoreBalance(sourceId, originalSource);
            restoreBalance(destinationId, originalDestination);
        }
    }

    @Test
    void transferWithInsufficientFundsShouldFail() {

        String sourceId = "ACC1001";
        String destinationId = "ACC1002";

        BigDecimal originalSource =
                accountRepository.findById(sourceId).orElseThrow().getBalance();

        try {
            Account source = accountRepository.findById(sourceId).orElseThrow();
            source.setBalance(new BigDecimal("100.00"));
            accountRepository.saveAndFlush(source);

            TransactionRequest request = new TransactionRequest(
                    "INSUFFICIENT-TR-" + UUID.randomUUID(),
                    TransactionType.TRANSFER,
                    new BigDecimal("500.00"),
                    sourceId,
                    destinationId
            );

            assertThrows(
                    InsufficientBalanceException.class,
                    () -> transactionService.transfer(request)
            );

            assertEquals(
                    0,
                    new BigDecimal("100.00").compareTo(
                            accountRepository.findById(sourceId).orElseThrow().getBalance()
                    )
            );

        } finally {
            restoreBalance(sourceId, originalSource);
        }
    }

    @Test
    void transferBetweenSameAccountsShouldFail() {

        TransactionRequest request = new TransactionRequest(
                "SAME-ACC-" + UUID.randomUUID(),
                TransactionType.TRANSFER,
                new BigDecimal("100.00"),
                "ACC1001",
                "ACC1001"
        );

        assertThrows(
                InvalidTransactionException.class,
                () -> transactionService.transfer(request)
        );
    }

    private void testInactiveAccount(
            TransactionType type,
            String sourceId,
            String destinationId) {

        String accountId = "ACC1001";

        Account account = accountRepository.findById(accountId).orElseThrow();
        AccountStatus originalStatus = account.getStatus();

        try {
            account.setStatus(AccountStatus.INACTIVE);
            accountRepository.saveAndFlush(account);

            TransactionRequest request = new TransactionRequest(
                    "INACTIVE-" + UUID.randomUUID(),
                    type,
                    new BigDecimal("100.00"),
                    sourceId,
                    destinationId
            );

            if (type == TransactionType.DEPOSIT) {
    assertThrows(
            AccountInactiveException.class,
            () -> transactionService.deposit(request)
    );
} else {
    assertThrows(
            AccountInactiveException.class,
            () -> transactionService.withdraw(request)
    );
}

        } finally {
            account.setStatus(originalStatus);
            accountRepository.saveAndFlush(account);
        }
    }

    private void restoreBalance(String accountId, BigDecimal balance) {

        Account account = accountRepository.findById(accountId).orElseThrow();
        account.setBalance(balance);
        accountRepository.saveAndFlush(account);
    }
}
