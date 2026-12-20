package com.banking.system;

import com.banking.system.entity.BankTransaction;
import com.banking.system.entity.TransactionAudit;
import com.banking.system.enums.TransactionType;
import com.banking.system.repository.TransactionAuditRepository;
import com.banking.system.service.TransactionAuditService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class TransactionAuditTest {

    @Mock
    private TransactionAuditRepository auditRepository;

    @InjectMocks
    private TransactionAuditService auditService;


@Test
void recordSuccessShouldSaveAuditRecord() {

    BankTransaction transaction = new BankTransaction();

    transaction.setTransactionId("AUDIT001");
    transaction.setTransactionType(TransactionType.DEPOSIT);

    long startTime = System.nanoTime();

    auditService.recordSuccess(transaction, startTime);

    verify(auditRepository, times(1)).save(argThat(audit ->

        audit.getTransaction().equals(transaction)
        && audit.getAction().equals("SUCCESS")
        && audit.getThreadName().equals(Thread.currentThread().getName())
        && audit.getDetails().equals("DEPOSIT completed successfully")
        && audit.getDurationMs() >= 0
    ));
}

}
