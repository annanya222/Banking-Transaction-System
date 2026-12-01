package com.banking.system.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountResponse(
        String accountId,
        Long customerId,
        String customerName,
        BigDecimal balance,
        String status,
        LocalDateTime createdAt
) {}
