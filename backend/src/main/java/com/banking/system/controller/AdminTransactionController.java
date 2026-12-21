package com.banking.system.controller;

import com.banking.system.dto.TransactionRow;
import com.banking.system.enums.TransactionStatus;
import com.banking.system.enums.TransactionType;
import com.banking.system.repository.AdminTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@RestController
@RequestMapping("/api/admin/transactions")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminTransactionController {
    private final AdminTransactionRepository repository;

    public record Results(List<TransactionRow> content, boolean hasNext) {}

    @GetMapping
    public Results browse(@RequestParam(required = false) TransactionType type,
                          @RequestParam(required = false) TransactionStatus status,
                          @RequestParam(required = false) String transactionId,
                          @RequestParam(required = false) String accountId,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "25") int size,
                          @RequestParam(defaultValue = "createdAt") String sortBy,
                          @RequestParam(defaultValue = "desc") String direction) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid page or size (1-100)");
        }
        if (!AdminTransactionRepository.supportsSort(sortBy)) {
            throw new IllegalArgumentException("Unsupported sort field");
        }
        var order = Sort.Direction.fromOptionalString(direction)
                .orElseThrow(() -> new IllegalArgumentException("Use asc or desc"));
        var sort = Sort.by(order, sortBy);
        var slice = repository.browseTransactions(type, status, clean(transactionId), clean(accountId),
                PageRequest.of(page, size, sort));
        return new Results(slice.getContent(), slice.hasNext());
    }

    @GetMapping("/count")
    public long count(@RequestParam(required = false) TransactionType type,
                      @RequestParam(required = false) TransactionStatus status,
                      @RequestParam(required = false) String transactionId,
                      @RequestParam(required = false) String accountId) {
        return repository.countTransactions(type, status, clean(transactionId), clean(accountId));
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalidParameter() {}
}
