
package com.banking.system;

import com.banking.system.dto.AccountRequest;
import com.banking.system.entity.Account;
import com.banking.system.entity.Customer;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.CustomerRepository;
import com.banking.system.service.AccountService;

import jakarta.validation.Validator;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AccountServiceTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private Validator validator;

    private Customer createTestCustomer() {
        String unique = UUID.randomUUID().toString().substring(0, 8);

        Customer customer = new Customer();
        customer.setFullName("Account Test Customer");
        customer.setEmail("account" + unique + "@example.com");
        customer.setPhone("98765" + unique.substring(0, 5));

        return customerRepository.saveAndFlush(customer);
    }

    @Test
    void createAccountShouldSaveAccount() {

        Customer customer = createTestCustomer();
        String accountId = "T-" + UUID.randomUUID()
        .toString().substring(0, 12);

        try {
            AccountRequest request = new AccountRequest(
                    accountId,
                    customer.getCustomerId(),
                    new BigDecimal("5000.00")
            );

            var response = accountService.createAccount(request);

            assertNotNull(response);

            Account saved = accountRepository.findById(accountId)
                    .orElseThrow();

            assertEquals(new BigDecimal("5000.00"), saved.getBalance());
            assertEquals(customer.getCustomerId(),
                    saved.getCustomer().getCustomerId());
            assertEquals("ACTIVE", saved.getStatus().name());

        } finally {
            accountRepository.deleteById(accountId);
            customerRepository.deleteById(customer.getCustomerId());
        }
    }

    @Test
    void accountWithInvalidCustomerShouldBeRejected() {

        AccountRequest request = new AccountRequest(
            "T-" + UUID.randomUUID().toString().substring(0, 12),
                Long.MAX_VALUE,
                new BigDecimal("1000.00")
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> accountService.createAccount(request)
        );

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void negativeInitialBalanceShouldFailValidation() {

        AccountRequest request = new AccountRequest(
               "T-" + UUID.randomUUID().toString().substring(0, 12),
                1L,
                new BigDecimal("-100.00")
        );

        var violations = validator.validate(request);

        assertFalse(violations.isEmpty());

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString()
                        .equals("initialBalance")));
    }

    @Test
    void duplicateAccountIdShouldBeRejected() {

        Customer customer = createTestCustomer();
        String accountId ="T-" + UUID.randomUUID().toString().substring(0, 12);

        try {
            AccountRequest request = new AccountRequest(
                    accountId,
                    customer.getCustomerId(),
                    new BigDecimal("2000.00")
            );

            accountService.createAccount(request);

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> accountService.createAccount(request)
            );

            assertEquals(409, exception.getStatusCode().value());

        } finally {
            accountRepository.deleteById(accountId);
            customerRepository.deleteById(customer.getCustomerId());
        }
    }
}
