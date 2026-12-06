
package com.banking.system.service;

import com.banking.system.entity.BankTransaction;
import com.banking.system.entity.TransactionAudit;
import com.banking.system.repository.TransactionAuditRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionAuditService {

    private final TransactionAuditRepository auditRepository;

    public TransactionAuditService(TransactionAuditRepository auditRepository) {

        this.auditRepository = auditRepository;
    }

    @Transactional
    public void recordSuccess(BankTransaction transaction, long startTime) {

        TransactionAudit audit = new TransactionAudit();

        audit.setTransaction(transaction);

        audit.setAction("SUCCESS");

        audit.setThreadName(Thread.currentThread().getName());

        long durationMs = (System.nanoTime() - startTime) / 1_000_000;

        audit.setDurationMs(durationMs);

        audit.setDetails(transaction.getTransactionType() + " completed successfully");

        auditRepository.save(audit);
    }
}
