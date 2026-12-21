package com.banking.system;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.entity.Account;
import com.banking.system.entity.BankTransaction;
import com.banking.system.entity.Customer;
import com.banking.system.entity.User;
import com.banking.system.entity.AccountStatus;
import com.banking.system.enums.TransactionStatus;
import com.banking.system.enums.TransactionType;
import com.banking.system.exception.DuplicateTransactionException;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankTransactionRepository;
import com.banking.system.repository.UserRepository;
import com.banking.system.service.FailureRecordingService;
import com.banking.system.service.TransactionExecutionService;
import com.banking.system.service.TransactionService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionIdempotencyTest {

    @Mock
    private BankTransactionRepository transactionRepository;

    @Mock
    private FailureRecordingService failureRecordingService;

    @Mock
    private TransactionExecutionService transactionExecutionService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private TransactionService transactionService;

    private static final String EMAIL = "test@example.com";
    private static final String ACCOUNT_ID = "ACC1001";
    private static final String TRANSACTION_ID = "IDEMPOTENCY001";

    private User user;
    private Account account;

    @BeforeEach
    void setUp() {

        Customer customer = new Customer();
        customer.setCustomerId(1L);

        user = new User();
        user.setEmail(EMAIL);
        user.setCustomer(customer);

        account = new Account();
        account.setAccountId(ACCOUNT_ID);
        account.setCustomer(customer);
        account.setBalance(new BigDecimal("5000.00"));
        account.setStatus(AccountStatus.ACTIVE);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

    }

    private TransactionRequest createRequest(BigDecimal amount) {

        return new TransactionRequest(
                TRANSACTION_ID,
                TransactionType.DEPOSIT,
                amount,
                null,
                ACCOUNT_ID
        );
    }

    private BankTransaction existingTransaction(BigDecimal amount) {

        BankTransaction transaction = new BankTransaction();

        transaction.setTransactionId(TRANSACTION_ID);
        transaction.setTransactionType(TransactionType.DEPOSIT);
        transaction.setRequestedAmount(amount);
        transaction.setAmount(amount);
        transaction.setRequestedSourceAccount(null);
        transaction.setRequestedDestinationAccount(ACCOUNT_ID);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setCreatedAt(LocalDateTime.now());

        transaction.setDestinationAccount(account);

        return transaction;
    }

    @Test
    void sameTransactionIdAndSameRequestShouldReturnExistingResult() {

    TransactionRequest request =
            createRequest(new BigDecimal("1000.00"));

    BankTransaction existing =
            existingTransaction(new BigDecimal("1000.00"));

    when(transactionRepository.findById(TRANSACTION_ID))
            .thenReturn(Optional.of(existing));

    // ADD THESE TWO LINES HERE
    when(accountRepository.findById(ACCOUNT_ID))
            .thenReturn(Optional.of(account));

    TransactionResponse response =
            transactionService.deposit(request, EMAIL);

    assertEquals(TRANSACTION_ID, response.transactionId());

    assertEquals(TransactionStatus.SUCCESS, response.status());

    assertEquals(
            "Transaction already processed. Returning existing result.",
            response.message()
    );

    verify(transactionExecutionService, never()).deposit(any());

    verify(transactionRepository, times(1)).findById(TRANSACTION_ID);
}


   @Test
void sameTransactionIdWithDifferentAmountShouldBeRejected() {

    TransactionRequest request =
            createRequest(new BigDecimal("2000.00"));

    BankTransaction existing =
            existingTransaction(new BigDecimal("1000.00"));

    when(transactionRepository.findById(TRANSACTION_ID))
            .thenReturn(Optional.of(existing));

    // ADD THIS STUB
    when(accountRepository.findById(ACCOUNT_ID))
            .thenReturn(Optional.of(account));

    assertThrows(
            DuplicateTransactionException.class,
            () -> transactionService.deposit(request, EMAIL)
    );

    verify(transactionExecutionService, never())
            .deposit(any());

    verify(failureRecordingService).recordFailure(
            eq(TRANSACTION_ID),
            isNull(),
            eq(ACCOUNT_ID),
            eq("DuplicateTransactionException"),
            contains("Transaction ID already exists"),
            eq("REJECTED")
    );
}

    @Test
    void sameTransactionIdWithDifferentAccountShouldBeRejected() {

        TransactionRequest request =
                new TransactionRequest(
                        TRANSACTION_ID,
                        TransactionType.DEPOSIT,
                        new BigDecimal("1000.00"),
                        null,
                        "ACC9999"
                );

        BankTransaction existing =
                existingTransaction(new BigDecimal("1000.00"));

        when(accountRepository.findById("ACC9999"))
                .thenReturn(Optional.of(account));

        when(transactionRepository.findById(TRANSACTION_ID))
                .thenReturn(Optional.of(existing));

        assertThrows(
                DuplicateTransactionException.class,
                () -> transactionService.deposit(request, EMAIL)
        );

        verify(transactionExecutionService, never())
                .deposit(any());
    }
}
