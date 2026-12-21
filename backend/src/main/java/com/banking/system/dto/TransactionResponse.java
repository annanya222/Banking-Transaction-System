
package com.banking.system.dto;

import com.banking.system.enums.TransactionStatus;
import com.banking.system.enums.TransactionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(
        description = "Response containing the details and result of a banking transaction"
)
public record TransactionResponse(

        @Schema(
                description = "Unique transaction identifier",
                example = "TXN1001"
        )
        String transactionId,

        @Schema(
                description = "Type of transaction",
                example = "DEPOSIT"
        )
        TransactionType type,

        @Schema(
                description = "Amount involved in the transaction",
                example = "1000.00"
        )
        BigDecimal amount,

        @Schema(
                description = "Current transaction status",
                example = "SUCCESS",
                allowableValues = {"PROCESSING", "SUCCESS", "FAILED", "REJECTED"}
        )
        TransactionStatus status,

        @Schema(
                description = "Source account ID, if applicable",
                example = "ACC1001"
        )
        String sourceAccount,

        @Schema(
                description = "Destination account ID, if applicable",
                example = "ACC1002"
        )
        String destinationAccount,

        @Schema(
                description = "Message describing the transaction result",
                example = "Deposit successful"
        )
        String message,

        @Schema(
                description = "Date and time when the transaction was created",
                example = "2026-12-20T14:30:00"
        )
        LocalDateTime timestamp

) {}
