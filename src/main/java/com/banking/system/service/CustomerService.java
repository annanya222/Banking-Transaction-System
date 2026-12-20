package com.banking.system.service;
import java.util.List;
import com.banking.system.dto.CustomerRequest;
import com.banking.system.dto.CustomerResponse;
import com.banking.system.entity.Customer;
import com.banking.system.repository.CustomerRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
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


    @Transactional
public CustomerResponse updateCustomer(Long customerId, CustomerRequest request) {

    Customer customer = customerRepository.findById(customerId)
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

    Customer customer = customerRepository.findById(customerId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Customer not found"));

    if (!customer.getIsActive()) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Customer is already deactivated");
    }

    customer.setIsActive(false);

    customerRepository.save(customer);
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