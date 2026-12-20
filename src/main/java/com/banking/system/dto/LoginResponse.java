
package com.banking.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        description = "Response containing authentication token and user information"
)
public record LoginResponse(

        @Schema(
                description = "JWT token used to authenticate subsequent API requests",
                example = "eyJhbGciOiJIUzI1NiJ9..."
        )
        String token,

        @Schema(
                description = "Authentication scheme used for the token",
                example = "Bearer"
        )
        String tokenType,

        @Schema(
                description = "Unique user ID",
                example = "1"
        )
        Long userId,

        @Schema(
                description = "Registered email address",
                example = "annanya@example.com"
        )
        String email,

        @Schema(
                description = "Role assigned to the user",
                example = "CUSTOMER",
                allowableValues = {"CUSTOMER", "ADMIN"}
        )
        String role,

        @Schema(
                description = "Customer ID associated with the user, if applicable",
                example = "1"
        )
        Long customerId

) {}
