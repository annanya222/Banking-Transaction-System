
package com.banking.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(
        description = "Request containing user credentials for authentication"
)
public record LoginRequest(

        @Schema(
                description = "Registered email address of the user",
                example = "annanya@example.com",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email")
        String email,

        @Schema(
                description = "User's account password",
                example = "YourPassword123",
                requiredMode = Schema.RequiredMode.REQUIRED,
                accessMode = Schema.AccessMode.WRITE_ONLY
        )
        @NotBlank(message = "Password is required")
        String password

) {}
