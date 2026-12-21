
package com.banking.system;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.entity.Account;
import com.banking.system.entity.AccountStatus;
import com.banking.system.entity.Customer;
import com.banking.system.entity.User;
import com.banking.system.enums.Role;
import com.banking.system.enums.TransactionStatus;
import com.banking.system.enums.TransactionType;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankTransactionRepository;
import com.banking.system.repository.CustomerRepository;
import com.banking.system.repository.UserRepository;
import com.banking.system.service.TransactionService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TransactionHistoryTest {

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
    private User user;
    private Account account;

    private String email;
    private String accountId;

    private final List<String> transactionIds = new ArrayList<>();

    @BeforeEach
    void setUp() throws InterruptedException {

        email = "history-" + UUID.randomUUID() + "@test.com";

        accountId = "H-" +
                UUID.randomUUID().toString().substring(0, 12);

        customer = new Customer();
        customer.setFullName("History Test Customer");
        customer.setEmail(email);
        customer.setPhone(
                "9" + String.format(
                        "%09d",
                        Math.floorMod(
                                UUID.randomUUID().hashCode(),
                                1_000_000_000
                        )
                )
        );

        customer = customerRepository.saveAndFlush(customer);

        user = new User();
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode("testPassword123")
        );
        user.setRole(Role.CUSTOMER);
        user.setCustomer(customer);

        userRepository.saveAndFlush(user);

        account = new Account();
        account.setAccountId(accountId);
        account.setCustomer(customer);
        account.setBalance(new BigDecimal("10000.00"));
        account.setStatus(AccountStatus.ACTIVE);

        accountRepository.saveAndFlush(account);

        // Create three successful transactions.

        createDeposit(new BigDecimal("100.00"));
        Thread.sleep(50);

        createDeposit(new BigDecimal("200.00"));
        Thread.sleep(50);

        createDeposit(new BigDecimal("300.00"));
    }

    private void createDeposit(BigDecimal amount) {

        String transactionId = "HIST-" + UUID.randomUUID();

        TransactionRequest request = new TransactionRequest(
                transactionId,
                TransactionType.DEPOSIT,
                amount,
                null,
                accountId
        );

        TransactionResponse response =
                transactionService.deposit(request, email);

        assertEquals(TransactionStatus.SUCCESS, response.status());

        transactionIds.add(transactionId);
    }

    @AfterEach
    void cleanUp() {

        for (String transactionId : transactionIds) {

            jdbcTemplate.update(
                    "DELETE FROM transaction_audit WHERE transaction_id = ?",
                    transactionId
            );

            if (bankTransactionRepository.existsById(transactionId)) {
                bankTransactionRepository.deleteById(transactionId);
            }
        }

        if (accountId != null &&
                accountRepository.existsById(accountId)) {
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
    void shouldFilterTransactionsByDate() {

        LocalDateTime startDate = LocalDateTime.now().minusDays(1);
        LocalDateTime endDate = LocalDateTime.now().plusDays(1);

        Page<TransactionResponse> result =
                transactionService.getTransactionsByFilters(
                        startDate,
                        endDate,
                        null,
                        null,
                        accountId,
                        PageRequest.of(0, 10)
                );

        assertEquals(3, result.getTotalElements());
    }

    @Test
    void shouldFilterTransactionsByType() {

        Page<TransactionResponse> result =
                transactionService.getTransactionsByType(
                        TransactionType.DEPOSIT,
                        PageRequest.of(0, 100)
                );

        for (String id : transactionIds) {

            assertTrue(
                    result.getContent().stream()
                            .anyMatch(t -> t.transactionId().equals(id)),
                    "Deposit transaction should be present: " + id
            );
        }
    }


    @Test
void shouldFilterTransactionsByStatus() {

    Page<TransactionResponse> result =
            transactionService.getTransactionsByFilters(
                    null,
                    null,
                    null,
                    TransactionStatus.SUCCESS,
                    accountId,
                    PageRequest.of(0, 10)
            );

    assertEquals(3, result.getTotalElements());

    for (String id : transactionIds) {

        assertTrue(
                result.getContent().stream()
                        .anyMatch(t -> t.transactionId().equals(id)),
                "Successful transaction should be present: " + id
        );
    }
}

    @Test
    void shouldFilterTransactionsByAccountId() {

        Page<TransactionResponse> result =
                transactionService.getTransactionsByFilters(
                        null,
                        null,
                        null,
                        null,
                        accountId,
                        PageRequest.of(0, 10)
                );

        assertEquals(3, result.getTotalElements());
    }

    @Test
    void shouldSupportPagination() {

        Page<TransactionResponse> firstPage =
                transactionService.getTransactionsByAccountId(
                        accountId,
                        email,
                        PageRequest.of(0, 2)
                );

        Page<TransactionResponse> secondPage =
                transactionService.getTransactionsByAccountId(
                        accountId,
                        email,
                        PageRequest.of(1, 2)
                );

        assertEquals(2, firstPage.getContent().size());
        assertEquals(1, secondPage.getContent().size());

        assertEquals(3, firstPage.getTotalElements());
        assertEquals(2, firstPage.getTotalPages());
    }

    @Test
    void shouldSortTransactionsAscending() {

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.ASC, "createdAt")
        );

        Page<TransactionResponse> result =
                transactionService.getTransactionsByAccountId(
                        accountId,
                        email,
                        pageable
                );

        List<TransactionResponse> transactions = result.getContent();

        assertEquals(3, transactions.size());

        assertTrue(
                !transactions.get(0).timestamp()
                        .isAfter(transactions.get(1).timestamp())
        );

        assertTrue(
                !transactions.get(1).timestamp()
                        .isAfter(transactions.get(2).timestamp())
        );
    }

    @Test
    void shouldSortTransactionsDescending() {

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<TransactionResponse> result =
                transactionService.getTransactionsByAccountId(
                        accountId,
                        email,
                        pageable
                );

        List<TransactionResponse> transactions = result.getContent();

        assertEquals(3, transactions.size());

        assertTrue(
                !transactions.get(0).timestamp()
                        .isBefore(transactions.get(1).timestamp())
        );

        assertTrue(
                !transactions.get(1).timestamp()
                        .isBefore(transactions.get(2).timestamp())
        );
    }

    @Test
    void shouldAllowCustomerToAccessOwnTransactionHistory() {

        Page<TransactionResponse> result =
                transactionService.getTransactionsByCustomerId(
                        customer.getCustomerId(),
                        email,
                        PageRequest.of(0, 10)
                );

        assertEquals(3, result.getTotalElements());
    }

    @Test
    void shouldRejectAccessToAnotherCustomersHistory() {

        Long anotherCustomerId = customer.getCustomerId() + 9999;

        assertThrows(
                AccessDeniedException.class,
                () -> transactionService.getTransactionsByCustomerId(
                        anotherCustomerId,
                        email,
                        PageRequest.of(0, 10)
                )
        );
    }
}
