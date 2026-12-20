
package com.banking.system.dto;

import com.banking.system.entity.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(
        description = "Request to update the status of a bank account"
)
public record AccountStatusRequest(

        @Schema(
                description = "New status to assign to the account",
                example = "ACTIVE",
                allowableValues = {"ACTIVE", "INACTIVE"},
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Account status is required")
        AccountStatus status

) {}
