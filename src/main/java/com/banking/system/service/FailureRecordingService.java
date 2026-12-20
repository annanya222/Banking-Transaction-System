
package com.banking.system.service;

import com.banking.system.entity.FailedTransaction;
import com.banking.system.repository.FailedTransactionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FailureRecordingService {

    private final FailedTransactionRepository failedTransactionRepository;

    public FailureRecordingService(FailedTransactionRepository failedTransactionRepository) {

        this.failedTransactionRepository = failedTransactionRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW) 
    public void recordFailure(String transactionId,String sourceAccountId, String destinationAccountId,String errorCategory,String failureReason,
        String outcome) {

        FailedTransaction failure = new FailedTransaction();

        failure.setTransactionId(transactionId != null ? transactionId : "UNKNOWN");
        failure.setSourceAccountId(sourceAccountId);
        failure.setDestinationAccountId(destinationAccountId);

        failure.setErrorCategory(errorCategory);

        failure.setFailureReason(shortenReason(failureReason));

        failure.setOutcome(outcome);

        failedTransactionRepository.save(failure);
    }

    private String shortenReason(String reason) {

        if (reason == null || reason.isBlank()) {
            return "No failure reason provided";
        }

        return reason.length() > 500 ? reason.substring(0, 500) : reason;
    }
}
