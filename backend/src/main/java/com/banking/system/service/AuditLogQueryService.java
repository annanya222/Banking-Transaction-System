package com.banking.system.service;

import com.banking.system.dto.AuditLogResponse;
import com.banking.system.dto.AuditStatisticsResponse;
import com.banking.system.enums.TransactionType;
import com.banking.system.repository.TransactionAuditRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogQueryService {
    private final TransactionAuditRepository repository;

    public Page<AuditLogResponse> search(String search, TransactionType type, LocalDate from,
                                         LocalDate to, Pageable pageable) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("End date must be on or after start date");
        }
        String term = search.isBlank() ? null : search.trim().toLowerCase(Locale.ROOT);
        return repository.search(term, type, from == null ? null : from.atStartOfDay(),
                to == null ? null : to.plusDays(1).atStartOfDay(), pageable);
    }

    public Slice<AuditLogResponse> browse(String search, TransactionType type, Pageable pageable) {
        String term = search.isBlank() ? null : search.trim().toLowerCase(Locale.ROOT);
        return repository.browse(term, type, null, null, pageable);
    }

    public Optional<AuditLogResponse> find(long id) {
        return repository.findLogById(id);
    }

    public AuditStatisticsResponse statistics() {
        var start = LocalDate.now().atStartOfDay();
        return repository.statistics(start, start.plusDays(1));
    }
}
