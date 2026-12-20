
package com.banking.system.controller;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.enums.TransactionType;
import com.banking.system.enums.TransactionStatus;
import com.banking.system.service.TransactionService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

@RestController
@RequestMapping("/api/transactions")
@Tag(
    name = "Transaction Management",
    description = "APIs for deposits, withdrawals, transfers and transaction history"
)
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/deposit")
    @Operation(
        summary = "Deposit money",
        description = "Deposits money into an account belonging to the authenticated customer."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Deposit successful"),
        @ApiResponse(responseCode = "400", description = "Invalid transaction request or amount"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Account ownership denied"),
        @ApiResponse(responseCode = "404", description = "Account not found"),
        @ApiResponse(responseCode = "409", description = "Account inactive or duplicate transaction conflict")
    })
    public ResponseEntity<TransactionResponse> deposit(
            @Valid
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Deposit request details",
                required = true,
                content = @Content(
                    examples = @ExampleObject(
                        name = "Deposit Example",
                        value = """
                        {
                          "transactionId": "TXN1001",
                          "type": "DEPOSIT",
                          "amount": 1000.00,
                          "destinationAccount": "ACC1001"
                        }
                        """
                    )
                )
            )
            @org.springframework.web.bind.annotation.RequestBody
            TransactionRequest request,
            Authentication authentication) {

        TransactionResponse response =
                transactionService.deposit(request, authentication.getName());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/withdrawal")
    @Operation(
        summary = "Withdraw money",
        description = "Withdraws money from the authenticated customer's account, subject to sufficient balance."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Withdrawal successful"),
        @ApiResponse(responseCode = "400", description = "Invalid transaction request or amount"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Account ownership denied"),
        @ApiResponse(responseCode = "404", description = "Account not found"),
        @ApiResponse(responseCode = "409", description = "Insufficient balance, inactive account or duplicate transaction conflict")
    })
    public ResponseEntity<TransactionResponse> withdraw(
            @Valid
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Withdrawal request details",
                required = true,
                content = @Content(
                    examples = @ExampleObject(
                        name = "Withdrawal Example",
                        value = """
                        {
                          "transactionId": "TXN1002",
                          "type": "WITHDRAWAL",
                          "amount": 500.00,
                          "sourceAccount": "ACC1001"
                        }
                        """
                    )
                )
            )
            @org.springframework.web.bind.annotation.RequestBody
            TransactionRequest request,
            Authentication authentication) {

        TransactionResponse response =
                transactionService.withdraw(request, authentication.getName());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/transfer")
    @Operation(
        summary = "Transfer money",
        description = "Transfers money between two accounts. The authenticated customer must own the source account."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Transfer successful"),
        @ApiResponse(responseCode = "400", description = "Invalid transaction request or amount"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Source account ownership denied"),
        @ApiResponse(responseCode = "404", description = "Source or destination account not found"),
        @ApiResponse(responseCode = "409", description = "Insufficient balance, inactive account, same-account transfer or duplicate transaction conflict")
    })
    public ResponseEntity<TransactionResponse> transfer(
            @Valid
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Transfer request details",
                required = true,
                content = @Content(
                    examples = @ExampleObject(
                        name = "Transfer Example",
                        value = """
                        {
                          "transactionId": "TXN1003",
                          "type": "TRANSFER",
                          "amount": 750.00,
                          "sourceAccount": "ACC1001",
                          "destinationAccount": "ACC1002"
                        }
                        """
                    )
                )
            )
            @org.springframework.web.bind.annotation.RequestBody
            TransactionRequest request,
            Authentication authentication) {

        TransactionResponse response =
                transactionService.transfer(request, authentication.getName());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{transactionId}")
    @Operation(
        summary = "Get transaction by ID",
        description = "Retrieves an individual transaction. Customers can access only transactions belonging to their accounts."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Transaction retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Transaction ownership denied"),
        @ApiResponse(responseCode = "404", description = "Transaction not found")
    })
    public ResponseEntity<TransactionResponse> getTransactionById(
            @Parameter(description = "Unique transaction ID", example = "TXN1001")
            @PathVariable String transactionId,
            Authentication authentication) {

        TransactionResponse response =
                transactionService.getTransactionById(
                        transactionId, authentication.getName());

        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    @Operation(
        summary = "Get all transactions",
        description = "Retrieves all transactions with pagination and sorting. Admin access required."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Transactions retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    public ResponseEntity<Page<TransactionResponse>> getAllTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<TransactionResponse> response =
                transactionService.getAllTransactions(pageable);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/account/{accountId}")
    @Operation(
        summary = "Get transactions by account",
        description = "Retrieves paginated transaction history for an account owned by the authenticated customer."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Account transactions retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Account ownership denied"),
        @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public ResponseEntity<Page<TransactionResponse>> getTransactionsByAccountId(
            @Parameter(description = "Account ID", example = "ACC1001")
            @PathVariable String accountId,
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<TransactionResponse> response =
                transactionService.getTransactionsByAccountId(
                        accountId, authentication.getName(), pageable);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/customer/{customerId}")
    @Operation(
        summary = "Get transactions by customer",
        description = "Retrieves paginated transaction history for the authenticated customer's accounts."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Customer transactions retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Customer ownership denied")
    })
    public ResponseEntity<Page<TransactionResponse>> getTransactionsByCustomerId(
            @Parameter(description = "Customer ID", example = "1")
            @PathVariable Long customerId,
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<TransactionResponse> response =
                transactionService.getTransactionsByCustomerId(
                        customerId, authentication.getName(), pageable);

        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/type/{type}")
    @Operation(
        summary = "Get transactions by type",
        description = "Filters transactions by DEPOSIT, WITHDRAWAL or TRANSFER. Admin access required."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Transactions retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid transaction type"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    public ResponseEntity<Page<TransactionResponse>> getTransactionsByType(
            @Parameter(description = "Transaction type", example = "DEPOSIT")
            @PathVariable TransactionType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<TransactionResponse> response =
                transactionService.getTransactionsByType(type, pageable);

        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/status/{status}")
    @Operation(
        summary = "Get transactions by status",
        description = "Filters transactions by PROCESSING, SUCCESS, FAILED or REJECTED. Admin access required."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Transactions retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid transaction status"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    public ResponseEntity<Page<TransactionResponse>> getTransactionsByStatus(
            @Parameter(description = "Transaction status", example = "SUCCESS")
            @PathVariable TransactionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<TransactionResponse> response =
                transactionService.getTransactionsByStatus(status, pageable);

        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/filter")
    @Operation(
        summary = "Filter transactions",
        description = "Filters transactions by date range, type, status and account ID. All filters are optional. Admin access required."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Filtered transactions retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid date, filter or pagination parameters"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    public ResponseEntity<Page<TransactionResponse>> getTransactionsByFilters(
            @Parameter(description = "Start date and time in ISO format", example = "2026-12-01T00:00:00")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @Parameter(description = "End date and time in ISO format", example = "2026-12-31T23:59:59")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            @Parameter(description = "Transaction type", example = "DEPOSIT")
            @RequestParam(required = false) TransactionType type,

            @Parameter(description = "Transaction status", example = "SUCCESS")
            @RequestParam(required = false) TransactionStatus status,

            @Parameter(description = "Account ID", example = "ACC1001")
            @RequestParam(required = false) String accountId,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<TransactionResponse> response =
                transactionService.getTransactionsByFilters(
                        startDate, endDate, type, status, accountId, pageable
                );

        return ResponseEntity.ok(response);
    }
}
