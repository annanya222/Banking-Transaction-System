
package com.banking.system.dto;

import com.banking.system.enums.TransactionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(
        description = "Request details for depositing, withdrawing or transferring money"
)
public record TransactionRequest(

        @Schema(
                description = "Unique transaction ID used to prevent duplicate transactions",
                example = "TXN1001",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Transaction ID is required")
        String transactionId,

        @Schema(
                description = "Type of transaction",
                example = "DEPOSIT",
                allowableValues = {"DEPOSIT", "WITHDRAWAL", "TRANSFER"},
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Transaction type is required")
        TransactionType type,

        @Schema(
                description = "Transaction amount. Must be at least 0.01 with a maximum of 2 decimal places.",
                example = "1000.00",
                minimum = "0.01",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(integer = 17, fraction = 2)
        BigDecimal amount,

        @Schema(
                description = "Source account ID. Required for withdrawal and transfer.",
                example = "ACC1001"
        )
        String sourceAccount,

        @Schema(
                description = "Destination account ID. Required for deposit and transfer.",
                example = "ACC1002"
        )
        String destinationAccount

) {}
