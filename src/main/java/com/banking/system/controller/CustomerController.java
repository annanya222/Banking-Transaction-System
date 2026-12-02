package com.banking.system.controller;

import com.banking.system.dto.CustomerRequest;
import com.banking.system.dto.CustomerResponse;
import com.banking.system.service.CustomerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

private final CustomerService customerService;

public CustomerController(CustomerService customerService) 
{
this.customerService = customerService;
}

@PostMapping
@ResponseStatus(HttpStatus.CREATED)
public CustomerResponse createCustomer(@Valid @RequestBody CustomerRequest request)
{
return customerService.createCustomer(request);
}


@GetMapping("/{customerId}")
public CustomerResponse getCustomer(@PathVariable Long customerId) 
{
return customerService.getCustomer(customerId);
}

}