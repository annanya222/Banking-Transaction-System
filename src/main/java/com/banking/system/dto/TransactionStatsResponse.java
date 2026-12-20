
package com.banking.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        description = "Response containing transaction statistics for a customer"
)
public record TransactionStatsResponse(

        @Schema(
                description = "Unique customer ID",
                example = "1"
        )
        Long customerId,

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
