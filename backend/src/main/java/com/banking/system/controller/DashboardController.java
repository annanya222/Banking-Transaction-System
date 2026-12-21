
package com.banking.system.controller;

import com.banking.system.dto.DashboardSummaryResponse;
import com.banking.system.dto.TransactionStatsResponse;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.service.DashboardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/dashboard")
@Tag(
        name = "Dashboard",
        description = "APIs for customer dashboard summary and transaction statistics"
)
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary/{customerId}")
    @Operation(
            summary = "Get dashboard summary",
            description = "Retrieves the account and balance summary for a customer."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Dashboard summary retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Access denied for this customer"),
            @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public DashboardSummaryResponse getDashboardSummary(
            @Parameter(description = "Customer ID", example = "1")
            @PathVariable Long customerId,
            Authentication authentication) {

        return dashboardService.getDashboardSummary(
                customerId,
                authentication.getName()
        );
    }

    @GetMapping("/transactions/{customerId}")
    @Operation(
            summary = "Get recent transactions",
            description = "Retrieves paginated recent transactions belonging to a customer."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Recent transactions retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Access denied for this customer"),
            @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public Page<TransactionResponse> getRecentTransactions(
            @Parameter(description = "Customer ID", example = "1")
            @PathVariable Long customerId,
            Authentication authentication) {

        return dashboardService.getRecentTransactions(
                customerId,
                authentication.getName()
        );
    }

    @GetMapping("/transaction-stats/{customerId}")
    @Operation(
            summary = "Get transaction statistics",
            description = "Retrieves deposit, withdrawal and transfer statistics for a customer."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Transaction statistics retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required"),
            @ApiResponse(responseCode = "403", description = "Access denied for this customer"),
            @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public TransactionStatsResponse getTransactionStats(
            @Parameter(description = "Customer ID", example = "1")
            @PathVariable Long customerId,
            Authentication authentication) {

        return dashboardService.getTransactionStats(
                customerId,
                authentication.getName()
        );
    }
}
