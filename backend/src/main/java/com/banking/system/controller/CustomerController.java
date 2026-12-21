
package com.banking.system.controller;

import com.banking.system.dto.CustomerRequest;
import com.banking.system.dto.CustomerResponse;
import com.banking.system.service.CustomerService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@PreAuthorize("hasRole('ADMIN')")
@Tag(
    name = "Customer Management",
    description = "APIs for creating, retrieving, updating and deactivating customers"
)
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Create a customer",
        description = "Creates a new customer with the provided details. Admin access required."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Customer created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid customer details or validation failed"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "409", description = "Customer email or phone already exists")
    })
    public CustomerResponse createCustomer(
            @Valid @RequestBody CustomerRequest request) {

        return customerService.createCustomer(request);
    }

    @GetMapping("/{customerId}")
    @Operation(
        summary = "Get customer by ID",
        description = "Retrieves customer details using the customer ID."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Customer retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public CustomerResponse getCustomer(
            @Parameter(description = "Unique customer ID", example = "1")
            @PathVariable Long customerId) {

        return customerService.getCustomer(customerId);
    }

    @GetMapping
    @Operation(
        summary = "Get all customers",
        description = "Retrieves the list of all customers."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Customers retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    public List<CustomerResponse> getAllCustomers() {
        return customerService.getAllCustomers();
    }

    @GetMapping("/deactivated")
    @Operation(summary = "Get deactivated customers", description = "Admin-only list of deactivated customers.")
    public List<CustomerResponse> getDeactivatedCustomers() {
        return customerService.getDeactivatedCustomers();
    }

    @PatchMapping("/{customerId}/reactivate")
    @Operation(summary = "Reactivate a customer", description = "Reactivates a customer and restores accounts deactivated with that customer.")
    public CustomerResponse reactivateCustomer(@PathVariable Long customerId) {
        return customerService.reactivateCustomer(customerId);
    }

    @PutMapping("/{customerId}")
    @Operation(
        summary = "Update customer",
        description = "Updates the details of an existing customer."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Customer updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid customer details"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "404", description = "Customer not found"),
        @ApiResponse(responseCode = "409", description = "Email or phone already exists")
    })
    public CustomerResponse updateCustomer(
            @Parameter(description = "Unique customer ID", example = "1")
            @PathVariable Long customerId,
            @Valid @RequestBody CustomerRequest request) {

        return customerService.updateCustomer(customerId, request);
    }

    @DeleteMapping("/{customerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
        summary = "Deactivate customer",
        description = "Deactivates an existing customer. This operation does not physically delete the customer record."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Customer deactivated successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public void deactivateCustomer(
            @Parameter(description = "Unique customer ID", example = "1")
            @PathVariable Long customerId) {

        customerService.deactivateCustomer(customerId);
    }
}
