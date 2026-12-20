
package com.banking.system;

import com.banking.system.entity.FailedTransaction;
import com.banking.system.repository.FailedTransactionRepository;
import com.banking.system.service.FailureRecordingService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.argThat;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class FailureRecordingTest {

    @Mock
    private FailedTransactionRepository failedTransactionRepository;

    @InjectMocks
    private FailureRecordingService failureRecordingService;

    @Test
    void recordFailureShouldSaveFailureRecord() {

        failureRecordingService.recordFailure(
            "FAIL001",
            "ACC1001",
            "ACC1002",
            "InsufficientBalanceException",
            "Insufficient balance",
            "FAILED"
        );

        verify(failedTransactionRepository, times(1))
            .save(argThat(failure ->

                failure.getTransactionId().equals("FAIL001")
                && failure.getSourceAccountId().equals("ACC1001")
                && failure.getDestinationAccountId().equals("ACC1002")
                && failure.getErrorCategory().equals("InsufficientBalanceException")
                && failure.getFailureReason().equals("Insufficient balance")
                && failure.getOutcome().equals("FAILED")
            ));
    }

    @Test
    void recordFailureShouldUseUnknownWhenTransactionIdIsNull() {

        failureRecordingService.recordFailure(
            null,
            null,
            null,
            "InvalidTransactionException",
            "Invalid amount",
            "REJECTED"
        );

        verify(failedTransactionRepository).save(argThat(failure ->
            failure.getTransactionId().equals("UNKNOWN")
        ));
    }

    @Test
    void recordFailureShouldLimitReasonTo500Characters() {

        String longReason = "A".repeat(600);

        failureRecordingService.recordFailure(
            "FAIL002",
            "ACC1001",
            null,
            "Exception",
            longReason,
            "FAILED"
        );

        verify(failedTransactionRepository).save(argThat(failure ->
            failure.getFailureReason().length() == 500
        ));
    }

    @Test
    void recordFailureShouldHandleEmptyReason() {

        failureRecordingService.recordFailure(
            "FAIL003",
            null,
            null,
            "Exception",
            " ",
            "FAILED"
        );

        verify(failedTransactionRepository).save(argThat(failure ->
            failure.getFailureReason().equals("No failure reason provided")
        ));
    }
}
