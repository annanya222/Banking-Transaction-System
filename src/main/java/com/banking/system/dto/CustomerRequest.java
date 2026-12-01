package com.banking.system.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CustomerRequest(

        @NotBlank(message = "Customer name is required")
        String fullName,

        @Email(message = "Enter a valid email address")
        String email,

        @Pattern(
                regexp = "^\\+?[0-9]{10,15}$",
                message = "Enter a valid phone number"
        )
        String phone

) {}
