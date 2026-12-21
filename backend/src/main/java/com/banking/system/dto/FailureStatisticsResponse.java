package com.banking.system.dto;

public record FailureStatisticsResponse(
        long totalRecords,
        long todayRecords,
        long totalFailures,
        long todayFailures,
        long totalRejected,
        long todayRejected) {
}
