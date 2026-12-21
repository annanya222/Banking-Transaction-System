package com.banking.system.dto;

import java.time.LocalDateTime;

public record FailedTransactionResponse(
        Long failureId,
        String transactionId,
        String sourceAccountId,
        String destinationAccountId,
        String errorCategory,
        String failureReason,
        String outcome,
        LocalDateTime failedAt) {
}
