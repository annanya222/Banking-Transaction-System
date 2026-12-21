package com.banking.system.service;

import com.banking.system.dto.FailedTransactionResponse;
import com.banking.system.dto.FailureStatisticsResponse;
import com.banking.system.entity.FailedTransaction;
import com.banking.system.repository.FailedTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class FailedTransactionQueryService {

    private final FailedTransactionRepository repository;

    public FailedTransactionQueryService(FailedTransactionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<FailedTransactionResponse> search(
            String search,
            String transactionId,
            String accountId,
            String errorCategory,
            String outcome,
            LocalDate fromDate,
            LocalDate toDate,
            Pageable pageable) {

        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            throw new IllegalArgumentException("toDate must be on or after fromDate");
        }

        LocalDateTime from = fromDate == null ? null : fromDate.atStartOfDay();
        LocalDateTime toExclusive = toDate == null ? null : toDate.plusDays(1).atStartOfDay();
        return repository.findFiltered(
                clean(search), clean(transactionId), clean(accountId), clean(errorCategory), clean(outcome),
                from, toExclusive, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public FailureStatisticsResponse statistics() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        return new FailureStatisticsResponse(
                repository.count(),
                repository.countByFailedAtGreaterThanEqual(todayStart),
                repository.countByOutcome("FAILED"),
                repository.countByOutcomeAndFailedAtGreaterThanEqual("FAILED", todayStart),
                repository.countByOutcome("REJECTED"),
                repository.countByOutcomeAndFailedAtGreaterThanEqual("REJECTED", todayStart));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private FailedTransactionResponse toResponse(FailedTransaction failure) {
        return new FailedTransactionResponse(
                failure.getFailureId(),
                failure.getTransactionId(),
                failure.getSourceAccountId(),
                failure.getDestinationAccountId(),
                failure.getErrorCategory(),
                failure.getFailureReason(),
                failure.getOutcome(),
                failure.getFailedAt());
    }
}
