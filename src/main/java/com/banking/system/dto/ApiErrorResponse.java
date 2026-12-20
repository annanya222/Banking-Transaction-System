
package com.banking.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(
        description = "Standard error response returned when an API request fails"
)
public record ApiErrorResponse(

        @Schema(
                description = "Date and time when the error occurred",
                example = "2026-12-20T14:30:00"
        )
        LocalDateTime timestamp,

        @Schema(
                description = "HTTP status code",
                example = "400"
        )
        int status,

        @Schema(
                description = "HTTP error category",
                example = "Bad Request"
        )
        String error,

        @Schema(
                description = "Description of the error",
                example = "Amount must be greater than zero"
        )
        String message,

        @Schema(
                description = "API endpoint where the error occurred",
                example = "/api/transactions/deposit"
        )
        String path

) {}
