
package com.banking.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(
        description = "Response containing registered customer details"
)
public record CustomerResponse(

        @Schema(
                description = "Unique ID assigned to the customer",
                example = "1"
        )
        Long customerId,

        @Schema(
                description = "Full name of the customer",
                example = "Annanya Jaswal"
        )
        String fullName,

        @Schema(
                description = "Customer's registered email address",
                example = "annanya@example.com"
        )
        String email,

        @Schema(
                description = "Customer's registered phone number",
                example = "+919876543210"
        )
        String phone,

        @Schema(
                description = "Date and time when the customer was registered",
                example = "2026-12-20T14:30:00"
        )
        LocalDateTime createdAt

) {}
