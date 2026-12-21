
package com.banking.system.controller;

import com.banking.system.dto.AccountRequest;
import com.banking.system.dto.AccountResponse;
import com.banking.system.dto.AccountStatusRequest;
import com.banking.system.service.AccountService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@Tag(
    name = "Account Management",
    description = "APIs for creating, retrieving and managing bank accounts"
)
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Create a bank account",
        description = "Creates a new bank account for an existing customer. Admin access required."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Account created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid account details"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "404", description = "Customer not found"),
        @ApiResponse(responseCode = "409", description = "Account already exists or account conflict")
    })
    public AccountResponse createAccount(
            @Valid @RequestBody AccountRequest request) {

        return accountService.createAccount(request);
    }

    @GetMapping("/{accountId}")
    @Operation(
        summary = "Get account by ID",
        description = "Retrieves account details. Customers can access only their own accounts."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Account retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Access denied"),
        @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public AccountResponse getAccount(
            @Parameter(description = "Unique account ID", example = "ACC1001")
            @PathVariable String accountId,
            Authentication authentication) {

        return accountService.getAccount(
                accountId,
                authentication.getName()
        );
    }

    @GetMapping("/customer/{customerId}")
    @Operation(
        summary = "Get customer accounts",
        description = "Retrieves all accounts belonging to a customer. Customers can access only their own accounts."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Customer accounts retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Access denied")
    })
    public List<AccountResponse> getCustomerAccounts(
            @Parameter(description = "Unique customer ID", example = "1")
            @PathVariable Long customerId,
            Authentication authentication) {

        return accountService.getCustomerAccounts(
                customerId,
                authentication.getName()
        );
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Get all accounts",
        description = "Retrieves a paginated list of all bank accounts. Admin access required."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Accounts retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    public Page<AccountResponse> getAllAccounts(
            @Parameter(description = "Pagination and sorting parameters")
            Pageable pageable) {

        return accountService.getAllAccounts(pageable);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{accountId}/status")
    @Operation(
        summary = "Update account status",
        description = "Changes an account's status, such as ACTIVE or INACTIVE. Admin access required."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Account status updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid account status"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public AccountResponse updateAccountStatus(
            @Parameter(description = "Unique account ID", example = "ACC1001")
            @PathVariable String accountId,
            @Valid @RequestBody AccountStatusRequest request) {

        return accountService.updateAccountStatus(
                accountId,
                request.status()
        );
    }

    @GetMapping("/{accountId}/balance")
    @Operation(
        summary = "Get account balance",
        description = "Retrieves the current balance of an account. Customers can access only their own accounts."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Account balance retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Access denied"),
        @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public BigDecimal getAccountBalance(
            @Parameter(description = "Unique account ID", example = "ACC1001")
            @PathVariable String accountId,
            Authentication authentication) {

        return accountService.getAccountBalance(
                accountId,
                authentication.getName()
        );
    }
}
