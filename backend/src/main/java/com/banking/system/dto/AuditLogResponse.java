package com.banking.system.dto;

import com.banking.system.enums.TransactionType;
import java.time.LocalDateTime;

public record AuditLogResponse(Long auditId, String transactionId, TransactionType transactionType,
                               String action, String details, LocalDateTime createdAt,
                               String threadName, Long durationMs) {}
