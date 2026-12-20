
package com.banking.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(
        description = "Response containing bank account details"
)
public record AccountResponse(

        @Schema(
                description = "Unique account identifier",
                example = "ACC1001"
        )
        String accountId,

        @Schema(
                description = "ID of the customer who owns the account",
                example = "1"
        )
        Long customerId,

        @Schema(
                description = "Full name of the account holder",
                example = "Annanya Jaswal"
        )
        String customerName,

        @Schema(
                description = "Current account balance",
                example = "5000.00"
        )
        BigDecimal balance,

        @Schema(
                description = "Current account status",
                example = "ACTIVE",
                allowableValues = {"ACTIVE", "INACTIVE"}
        )
        String status,

        @Schema(
                description = "Date and time when the account was created",
                example = "2026-12-20T14:30:00"
        )
        LocalDateTime createdAt

) {}
