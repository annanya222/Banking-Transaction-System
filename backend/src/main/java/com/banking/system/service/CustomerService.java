package com.banking.system.service;
import java.util.List;
import com.banking.system.dto.CustomerRequest;
import com.banking.system.dto.CustomerResponse;
import com.banking.system.entity.Customer;
import com.banking.system.entity.Account;
import com.banking.system.entity.AccountStatus;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.CustomerRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;

    public CustomerService(CustomerRepository customerRepository, AccountRepository accountRepository) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
    }


    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) { //main

        if (customerRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Email already exists"
            );
        }

        if (customerRepository.existsByPhone(request.phone())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Phone number already exists"
            );
        }

        Customer customer = new Customer();

        customer.setFullName(request.fullName());
        customer.setEmail(request.email());
        customer.setPhone(request.phone());

        Customer savedCustomer = customerRepository.save(customer);

        return toResponse(savedCustomer);
    }


    
    public CustomerResponse getCustomer(Long customerId) { // main

        Customer customer = customerRepository.findById(customerId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Customer not found"
            ));

            if (!customer.getIsActive()) {
                throw new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Customer not found");
            }

        return toResponse(customer);
    }


    public List<CustomerResponse> getAllCustomers() {
    return customerRepository.findAll()
            .stream()
            .filter(customer -> Boolean.TRUE.equals(customer.getIsActive()))
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> getDeactivatedCustomers() {
        return customerRepository.findAll().stream()
                .filter(customer -> !Boolean.TRUE.equals(customer.getIsActive()))
                .map(this::toResponse)
                .toList();
    }


    @Transactional
public CustomerResponse updateCustomer(Long customerId, CustomerRequest request) {

    Customer customer = customerRepository.findByIdForUpdate(customerId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Customer not found"));

    if (!customer.getIsActive()) {
    throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Cannot update a deactivated customer");
}

    if (customerRepository.existsByEmailAndCustomerIdNot(
            request.email(), customerId)) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Email already exists");
    }

    if (customerRepository.existsByPhoneAndCustomerIdNot(
            request.phone(), customerId)) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Phone number already exists");
    }

    customer.setFullName(request.fullName());
    customer.setEmail(request.email());
    customer.setPhone(request.phone());

    Customer updatedCustomer = customerRepository.save(customer);

    return toResponse(updatedCustomer);
}



@Transactional
public void deactivateCustomer(Long customerId) {

    Customer customer = customerRepository.findByIdForUpdate(customerId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Customer not found"));

    if (!customer.getIsActive()) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Customer is already deactivated");
    }

    List<Account> accounts = accountRepository.findAllByCustomerIdForUpdate(customerId);
    for (Account account : accounts) {
        if (account.getStatus() == AccountStatus.ACTIVE) {
            account.setStatusBeforeCustomerDeactivation(AccountStatus.ACTIVE);
            account.setStatus(AccountStatus.INACTIVE);
        }
    }

    customer.setIsActive(false);
    // Flush both sides before returning so any persistence failure rolls back the whole operation.
    customerRepository.saveAndFlush(customer);
    accountRepository.saveAllAndFlush(accounts);
}

@Transactional
public CustomerResponse reactivateCustomer(Long customerId) {
    Customer customer = customerRepository.findByIdForUpdate(customerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
    if (Boolean.TRUE.equals(customer.getIsActive())) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer is already active");
    }

    List<Account> accounts = accountRepository.findAllByCustomerIdForUpdate(customerId);
    for (Account account : accounts) {
        AccountStatus previousStatus = account.getStatusBeforeCustomerDeactivation();
        if (previousStatus != null) {
            account.setStatus(previousStatus);
            account.setStatusBeforeCustomerDeactivation(null);
        }
    }

    customer.setIsActive(true);
    customerRepository.saveAndFlush(customer);
    accountRepository.saveAllAndFlush(accounts);
    return toResponse(customer);
}




    private CustomerResponse toResponse(Customer customer) //main
    {
        return new CustomerResponse(
            customer.getCustomerId(),
            customer.getFullName(),
            customer.getEmail(),
            customer.getPhone(),
            customer.getCreatedAt()
        );
    }
}
