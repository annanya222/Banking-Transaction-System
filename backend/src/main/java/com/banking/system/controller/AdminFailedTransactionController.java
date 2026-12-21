package com.banking.system.controller;

import com.banking.system.dto.FailedTransactionResponse;
import com.banking.system.dto.FailureStatisticsResponse;
import com.banking.system.dto.PageResponse;
import com.banking.system.service.FailedTransactionQueryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Set;

@RestController
@RequestMapping("/api/admin/failed-transactions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFailedTransactionController {

    private static final Set<String> SORT_FIELDS = Set.of(
            "failureId", "transactionId", "sourceAccountId", "destinationAccountId",
            "errorCategory", "outcome", "failedAt");

    private final FailedTransactionQueryService service;

    public AdminFailedTransactionController(FailedTransactionQueryService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<FailedTransactionResponse> search(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String transactionId,
            @RequestParam(defaultValue = "") String accountId,
            @RequestParam(defaultValue = "") String errorCategory,
            @RequestParam(defaultValue = "") String outcome,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "failedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be non-negative and size must be between 1 and 100");
        }
        if (!SORT_FIELDS.contains(sortBy)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported sort field");
        }

        Sort.Direction sortDirection;
        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "direction must be asc or desc");
        }

        try {
            Page<FailedTransactionResponse> results = service.search(search, transactionId, accountId, errorCategory, outcome,
                    fromDate, toDate, PageRequest.of(page, size, Sort.by(sortDirection, sortBy)));
            return PageResponse.from(results);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    @GetMapping("/stats")
    public FailureStatisticsResponse statistics() {
        return service.statistics();
    }
}
