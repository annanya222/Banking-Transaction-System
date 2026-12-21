
package com.banking.system;

import com.banking.system.dto.CustomerRequest;
import com.banking.system.entity.Customer;
import com.banking.system.entity.Account;
import com.banking.system.entity.AccountStatus;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.CustomerRepository;
import com.banking.system.service.CustomerService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;
import java.math.BigDecimal;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CustomerServiceTest {

    @Autowired
    private CustomerService customerService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @MockitoSpyBean
    private AccountRepository accountRepositorySpy;

    private CustomerRequest createRequest() {
        String unique = UUID.randomUUID().toString().substring(0, 8);

        return new CustomerRequest(
                "Test Customer",
                "test" + unique + "@example.com",
                "98765" + unique.substring(0, 5)
        );
    }

    @Test
    void createCustomerShouldSaveCustomer() {

        CustomerRequest request = createRequest();

        var response = customerService.createCustomer(request);

        assertNotNull(response);

        Customer saved = customerRepository.findByEmail(request.email())
                .orElseThrow();

        assertEquals(request.fullName(), saved.getFullName());
        assertEquals(request.email(), saved.getEmail());
        assertEquals(request.phone(), saved.getPhone());
        assertTrue(saved.getIsActive());

        customerRepository.delete(saved);
    }

    @Test
    void getCustomerShouldReturnExistingCustomer() {

        CustomerRequest request = createRequest();
        customerService.createCustomer(request);

        Customer saved = customerRepository.findByEmail(request.email())
                .orElseThrow();

        var response = customerService.getCustomer(saved.getCustomerId());

        assertNotNull(response);

        customerRepository.delete(saved);
    }

    @Test
    void updateCustomerShouldModifyCustomerDetails() {

        CustomerRequest original = createRequest();
        customerService.createCustomer(original);

        Customer saved = customerRepository.findByEmail(original.email())
                .orElseThrow();

        CustomerRequest updated = new CustomerRequest(
                "Updated Customer",
                "updated" + original.email(),
                "91234" + original.phone().substring(5)
        );

        var response = customerService.updateCustomer(
                saved.getCustomerId(), updated);

        assertNotNull(response);

        Customer result = customerRepository.findById(saved.getCustomerId())
                .orElseThrow();

        assertEquals("Updated Customer", result.getFullName());
        assertEquals(updated.email(), result.getEmail());
        assertEquals(updated.phone(), result.getPhone());

        customerRepository.delete(result);
    }

    @Test
    void duplicateEmailShouldBeRejected() {

        CustomerRequest original = createRequest();
        customerService.createCustomer(original);

        CustomerRequest duplicate = new CustomerRequest(
                "Another Customer",
                original.email(),
                "91234" + original.phone().substring(5)
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> customerService.createCustomer(duplicate)
        );

        assertEquals(409, exception.getStatusCode().value());

        Customer saved = customerRepository.findByEmail(original.email())
                .orElseThrow();

        customerRepository.delete(saved);
    }

    @Test
    void duplicatePhoneShouldBeRejected() {

        CustomerRequest original = createRequest();
        customerService.createCustomer(original);

        CustomerRequest duplicate = new CustomerRequest(
                "Another Customer",
                "different" + original.email(),
                original.phone()
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> customerService.createCustomer(duplicate)
        );

        assertEquals(409, exception.getStatusCode().value());

        Customer saved = customerRepository.findByEmail(original.email())
                .orElseThrow();

        customerRepository.delete(saved);
    }

    @Test
    void deactivationOnlyDeactivatesActiveAccounts() {
        Customer customer = createCustomerForStatusTest();
        Account active = createAccount("ACT" + UUID.randomUUID().toString().substring(0, 8), customer, AccountStatus.ACTIVE);
        Account blocked = createAccount("BLK" + UUID.randomUUID().toString().substring(0, 8), customer, AccountStatus.BLOCKED);
        Account inactive = createAccount("INA" + UUID.randomUUID().toString().substring(0, 8), customer, AccountStatus.INACTIVE);

        customerService.deactivateCustomer(customer.getCustomerId());

        assertEquals(AccountStatus.INACTIVE, accountRepository.findById(active.getAccountId()).orElseThrow().getStatus());
        assertEquals(AccountStatus.ACTIVE, accountRepository.findById(active.getAccountId()).orElseThrow().getStatusBeforeCustomerDeactivation());
        assertEquals(AccountStatus.BLOCKED, accountRepository.findById(blocked.getAccountId()).orElseThrow().getStatus());
        assertEquals(AccountStatus.INACTIVE, accountRepository.findById(inactive.getAccountId()).orElseThrow().getStatus());
        assertFalse(customerRepository.findById(customer.getCustomerId()).orElseThrow().getIsActive());
    }

    @Test
    void reactivationRestoresOnlyAccountsDeactivatedWithCustomer() {
        Customer customer = createCustomerForStatusTest();
        Account active = createAccount("ACT" + UUID.randomUUID().toString().substring(0, 8), customer, AccountStatus.ACTIVE);
        Account blocked = createAccount("BLK" + UUID.randomUUID().toString().substring(0, 8), customer, AccountStatus.BLOCKED);
        Account inactive = createAccount("INA" + UUID.randomUUID().toString().substring(0, 8), customer, AccountStatus.INACTIVE);

        customerService.deactivateCustomer(customer.getCustomerId());
        customerService.reactivateCustomer(customer.getCustomerId());

        assertEquals(AccountStatus.ACTIVE, accountRepository.findById(active.getAccountId()).orElseThrow().getStatus());
        assertNull(accountRepository.findById(active.getAccountId()).orElseThrow().getStatusBeforeCustomerDeactivation());
        assertEquals(AccountStatus.BLOCKED, accountRepository.findById(blocked.getAccountId()).orElseThrow().getStatus());
        assertEquals(AccountStatus.INACTIVE, accountRepository.findById(inactive.getAccountId()).orElseThrow().getStatus());
        assertTrue(customerRepository.findById(customer.getCustomerId()).orElseThrow().getIsActive());
    }

    @Test
    void deactivatedCustomerRetrievalReturnsOnlyInactiveCustomers() {
        Customer active = createCustomerForStatusTest();
        Customer inactive = createCustomerForStatusTest();
        customerService.deactivateCustomer(inactive.getCustomerId());

        var ids = customerService.getDeactivatedCustomers().stream().map(r -> r.customerId()).toList();
        assertTrue(ids.contains(inactive.getCustomerId()));
        assertFalse(ids.contains(active.getCustomerId()));
    }

    @Test
    void accountUpdateFailureRollsBackCustomerAndAccountChanges() {
        Customer customer = createCustomerForStatusTest();
        Account account = createAccount("RBK" + UUID.randomUUID().toString().substring(0, 8), customer, AccountStatus.ACTIVE);
        doThrow(new RuntimeException("forced account persistence failure"))
                .when(accountRepositorySpy).saveAllAndFlush(anyList());

        assertThrows(RuntimeException.class, () -> customerService.deactivateCustomer(customer.getCustomerId()));

        assertTrue(customerRepository.findById(customer.getCustomerId()).orElseThrow().getIsActive());
        assertEquals(AccountStatus.ACTIVE, accountRepository.findById(account.getAccountId()).orElseThrow().getStatus());
        assertNull(accountRepository.findById(account.getAccountId()).orElseThrow().getStatusBeforeCustomerDeactivation());
    }

    private Customer createCustomerForStatusTest() {
        CustomerRequest request = createRequest();
        customerService.createCustomer(request);
        return customerRepository.findByEmail(request.email()).orElseThrow();
    }

    private Account createAccount(String id, Customer customer, AccountStatus status) {
        Account account = new Account();
        account.setAccountId(id);
        account.setCustomer(customer);
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(status);
        return accountRepository.saveAndFlush(account);
    }
}
