
package com.banking.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(
        description = "Dashboard summary containing customer account and transaction statistics"
)
public record DashboardSummaryResponse(

        @Schema(
                description = "Unique customer ID",
                example = "1"
        )
        Long customerId,

        @Schema(
                description = "Total number of accounts owned by the customer",
                example = "2"
        )
        Long totalAccounts,

        @Schema(
                description = "Combined balance across all customer accounts",
                example = "60600.00"
        )
        BigDecimal totalBalance,

        @Schema(
                description = "Total number of deposit transactions",
                example = "5"
        )
        Long totalDeposits,

        @Schema(
                description = "Total number of withdrawal transactions",
                example = "2"
        )
        Long totalWithdrawals,

        @Schema(
                description = "Total number of transfer transactions",
                example = "3"
        )
        Long totalTransfers,

        @Schema(
                description = "Total number of successful transactions",
                example = "8"
        )
        Long successfulTransactions,

        @Schema(
                description = "Total number of failed transactions",
                example = "2"
        )
        Long failedTransactions

) {}
