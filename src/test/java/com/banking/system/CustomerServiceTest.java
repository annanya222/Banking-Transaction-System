
package com.banking.system;

import com.banking.system.dto.CustomerRequest;
import com.banking.system.entity.Customer;
import com.banking.system.repository.CustomerRepository;
import com.banking.system.service.CustomerService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CustomerServiceTest {

    @Autowired
    private CustomerService customerService;

    @Autowired
    private CustomerRepository customerRepository;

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
}
