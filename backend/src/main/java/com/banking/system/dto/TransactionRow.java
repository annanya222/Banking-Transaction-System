package com.banking.system.dto;

import com.banking.system.enums.TransactionStatus;
import com.banking.system.enums.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionRow(String transactionId, TransactionType type, BigDecimal amount,
                             TransactionStatus status, String sourceAccount,
                             String destinationAccount, LocalDateTime timestamp, Long failureId) {}
