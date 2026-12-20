
package com.banking.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(
        description = "Request containing the details required to create a bank account"
)
public record AccountRequest(

        @Schema(
                description = "Unique account identifier",
                example = "ACC1001",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Account ID is required")
        String accountId,

        @Schema(
                description = "ID of the customer who will own this account",
                example = "1",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Customer ID is required")
        Long customerId,

        @Schema(
                description = "Initial account balance. Cannot be negative and supports up to 2 decimal places.",
                example = "5000.00",
                minimum = "0.00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Initial balance is required")
        @DecimalMin(value = "0.00", message = "Balance cannot be negative")
        @Digits(integer = 17, fraction = 2)
        BigDecimal initialBalance

) {}
