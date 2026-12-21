package com.banking.system.controller;

import com.banking.system.dto.AuditLogResponse;
import com.banking.system.dto.AuditStatisticsResponse;
import com.banking.system.dto.PageResponse;
import com.banking.system.enums.TransactionType;
import com.banking.system.service.AuditLogQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/audit-logs")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAuditLogController {
    private final AuditLogQueryService service;

    @GetMapping
    public PageResponse<AuditLogResponse> search(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) TransactionType transactionType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return PageResponse.from(service.search(search, transactionType, fromDate, toDate,
                pageRequest(page, size, sortBy, direction)));
    }

    public record AuditSlice(java.util.List<AuditLogResponse> content, boolean hasNext) {}

    // Fetch one extra row for the Next button without counting every match.
    @GetMapping("/browse")
    public AuditSlice browse(@RequestParam(defaultValue = "") String search,
                             @RequestParam(required = false) TransactionType transactionType,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "20") int size,
                             @RequestParam(defaultValue = "auditId") String sortBy) {
        var results = service.browse(search, transactionType, pageRequest(page, size, sortBy, "desc"));
        return new AuditSlice(results.getContent(), results.hasNext());
    }

    private PageRequest pageRequest(int page, int size, String sortBy, String direction) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid page or size (1-100)");
        }
        String property = switch (sortBy) {
            case "auditId", "action", "createdAt", "durationMs", "threadName" -> sortBy;
            case "transactionId", "transactionType" -> "transaction." + sortBy;
            default -> throw new IllegalArgumentException("Unsupported sort field");
        };
        Sort.Direction order = Sort.Direction.fromOptionalString(direction)
                .orElseThrow(() -> new IllegalArgumentException("Use asc or desc"));
        Sort sort = Sort.by(order, property);
        if (!property.equals("auditId")) {
            sort = sort.and(Sort.by(order, "auditId"));
        }
        return PageRequest.of(page, size, sort);
    }

    @GetMapping("/stats")
    public AuditStatisticsResponse statistics() {
        return service.statistics();
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuditLogResponse> detail(@PathVariable long id) {
        return ResponseEntity.of(service.find(id));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalidParameter() {}
}
