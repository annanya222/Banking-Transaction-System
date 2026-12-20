
package com.banking.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(
        description = "Request containing customer personal and contact information"
)
public record CustomerRequest(

        @Schema(
                description = "Full name of the customer",
                example = "Annanya Jaswal",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Customer name is required")
        String fullName,

        @Schema(
                description = "Customer's email address",
                example = "annanya@example.com",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Customer email is required")
        @Email(message = "Enter a valid email address")
        String email,

        @Schema(
                description = "Customer phone number. Must contain 10 to 15 digits, with an optional leading +.",
                example = "+919876543210",
                pattern = "^\\+?[0-9]{10,15}$",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Customer phn number is required")
        @Pattern(
                regexp = "^\\+?[0-9]{10,15}$",
                message = "Enter a valid phone number"
        )
        String phone

) {}
