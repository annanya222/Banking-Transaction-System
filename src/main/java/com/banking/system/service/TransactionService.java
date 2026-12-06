
package com.banking.system.service;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.dto.TransactionResponse;

import com.banking.system.entity.Account;
import com.banking.system.entity.BankTransaction;

import com.banking.system.enums.TransactionStatus;
import com.banking.system.enums.TransactionType;

import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankTransactionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.banking.system.exception.AccountNotFoundException;
import com.banking.system.exception.AccountInactiveException;
import com.banking.system.exception.InsufficientBalanceException;
import com.banking.system.exception.InvalidTransactionException;
import com.banking.system.exception.DuplicateTransactionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class TransactionService {

private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;
    private final FailureRecordingService failureRecordingService;
    private final TransactionAuditService transactionAuditService;

    public TransactionService(AccountRepository accountRepository,BankTransactionRepository transactionRepository, 
                                      FailureRecordingService failureRecordingService,TransactionAuditService transactionAuditService)
     {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.failureRecordingService = failureRecordingService;
        this.transactionAuditService = transactionAuditService;
    }
                
                                //


  private void recordFailureSafely(TransactionRequest request, RuntimeException exception) {

    String transactionId = request != null ? request.transactionId() : "UNKNOWN";

    String errorCategory = exception.getClass().getSimpleName();

    String outcome;

    if (exception instanceof InvalidTransactionException || exception instanceof DuplicateTransactionException) {
        outcome = "REJECTED";
    } 
    else {
        outcome = "FAILED";
    }

    try {
        failureRecordingService.recordFailure(transactionId, errorCategory, exception.getMessage(), outcome);

    } catch (RuntimeException recordingException) {
        
        log.error(
                "Could not persist failure record for transactionId={}",
                transactionId,
                recordingException
        );
    }
}


        
    
                                        //
    @Transactional
    public TransactionResponse deposit(TransactionRequest request) {
                
                  long startTime = System.nanoTime();
            
            try{
         validateRequest(request, TransactionType.DEPOSIT);

        TransactionResponse existing = getExistingTransaction(request, TransactionType.DEPOSIT);

                     if (existing != null) {
                           return existing;
                               }

    BankTransaction transaction = reserveTransaction(request, TransactionType.DEPOSIT);


        if (request.destinationAccount() == null || request.destinationAccount().isBlank()) {
          throw new InvalidTransactionException("Destination account is required for deposit");
        }

        Account account = accountRepository
                .findByAccountIdForUpdate(request.destinationAccount())
                .orElseThrow(() -> new AccountNotFoundException(
        "Destination account not found: " + request.destinationAccount()
));

        validateActiveAccount(account);

        BigDecimal newBalance = account.getBalance().add(request.amount()); 

        account.setBalance(newBalance);

        accountRepository.save(account);

       transaction.setDestinationAccount(account);
       transaction.setStatus(TransactionStatus.SUCCESS);
       BankTransaction savedTransaction = transactionRepository.saveAndFlush(transaction);
       transactionAuditService.recordSuccess(savedTransaction, startTime);

         logSuccessAfterCommit(savedTransaction, "DEPOSIT", startTime);
        return createResponse( savedTransaction, "Deposit successful");
           
         }catch (RuntimeException e) {

            recordFailureSafely(request, e);

    log.error("TRANSACTION_FAILURE | transactionId={} | account={} | operation={} | reason={}",

            request != null ? request.transactionId() : null,

            request != null ? request.destinationAccount() : null,

            "DEPOSIT",

            e.getMessage(),

            e
    );

    throw e;
}
    }


                                  //

    @Transactional
    public TransactionResponse withdraw(TransactionRequest request) {
          long startTime = System.nanoTime();

          try{
        validateRequest(request, TransactionType.WITHDRAWAL);

        TransactionResponse existing = getExistingTransaction(request, TransactionType.WITHDRAWAL);
                        
                        if (existing != null) { 
                              return existing;
                                   }

           BankTransaction transaction = reserveTransaction(request, TransactionType.WITHDRAWAL);

        if (request.sourceAccount() == null || request.sourceAccount().isBlank()) {
           throw new InvalidTransactionException("Source account is required for withdrawal");
        }

        Account account = accountRepository.findByAccountIdForUpdate(request.sourceAccount())
                .orElseThrow(() -> new AccountNotFoundException(
        "Source account not found: " + request.sourceAccount()
));

        validateActiveAccount(account);

        if (account.getBalance().compareTo(request.amount()) < 0) 
        {
            throw new InsufficientBalanceException("Insufficient account balance");
        }

        BigDecimal newBalance = account.getBalance().subtract(request.amount());

        account.setBalance(newBalance);

        accountRepository.save(account);

       

                   transaction.setSourceAccount(account);
                   transaction.setStatus(TransactionStatus.SUCCESS);

           BankTransaction savedTransaction =  transactionRepository.saveAndFlush(transaction);
           transactionAuditService.recordSuccess(savedTransaction, startTime);

                  logSuccessAfterCommit(savedTransaction, "WITHDRAWAL", startTime);
                   return createResponse(savedTransaction, "Withdrawal successful");

    }catch (RuntimeException e) {

        recordFailureSafely(request, e);
    log.error(
            "TRANSACTION_FAILURE | transactionId={} | account={} | operation={} | reason={}",

            request != null ? request.transactionId() : null,

            request != null ? request.sourceAccount() : null,

            "WITHDRAWAL",

            e.getMessage(),

            e
    );

    throw e;
}
    }


                            //

@Transactional
public TransactionResponse transfer(TransactionRequest request) {

     long startTime = System.nanoTime();
     try{
    validateRequest(request, TransactionType.TRANSFER);

     TransactionResponse existing = getExistingTransaction(request, TransactionType.TRANSFER);
                   if (existing != null) {
                        return existing;
                           }

      BankTransaction transaction = reserveTransaction(request, TransactionType.TRANSFER);

    if (request.sourceAccount() == null || request.sourceAccount().isBlank()) {
        throw new InvalidTransactionException("Source account is required");
    }

    if (request.destinationAccount() == null || request.destinationAccount().isBlank()) {
        throw new InvalidTransactionException("Destination account is required");
    }

    String sourceId = request.sourceAccount();
    String destinationId = request.destinationAccount();

    if (sourceId.equals(destinationId)) {
        throw new InvalidTransactionException("Source and destination accounts cannot be the same");
    }


    String firstId = sourceId.compareTo(destinationId) < 0 ? sourceId : destinationId;

    String secondId = sourceId.compareTo(destinationId) < 0 ? destinationId : sourceId;

    Account firstAccount = accountRepository
            .findByAccountIdForUpdate(firstId)
           .orElseThrow(() -> new AccountNotFoundException("Account not found: " + firstId));

    Account secondAccount = accountRepository
        .findByAccountIdForUpdate(secondId)
        .orElseThrow(() -> new AccountNotFoundException("Account not found: " + secondId));

  
    Account sourceAccount = sourceId.equals(firstId) ? firstAccount : secondAccount;

    Account destinationAccount = destinationId.equals(firstId) ? firstAccount : secondAccount;

    validateActiveAccount(sourceAccount);
    validateActiveAccount(destinationAccount);

    if (sourceAccount.getBalance().compareTo(request.amount()) < 0) {
       throw new InsufficientBalanceException("Insufficient balance in source account");
    }

    
    sourceAccount.setBalance(sourceAccount.getBalance().subtract(request.amount()));

    
    destinationAccount.setBalance(destinationAccount.getBalance().add(request.amount()));

    accountRepository.save(sourceAccount);
    accountRepository.save(destinationAccount);


          transaction.setSourceAccount(sourceAccount);
          transaction.setDestinationAccount(destinationAccount);

          transaction.setStatus(TransactionStatus.SUCCESS);

         BankTransaction savedTransaction = transactionRepository.saveAndFlush(transaction);
         transactionAuditService.recordSuccess(savedTransaction, startTime);

            logSuccessAfterCommit(savedTransaction, "TRANSFER", startTime);
            return createResponse(savedTransaction, "Transfer successful");
}catch (RuntimeException e) {
 
    recordFailureSafely(request, e);
    log.error(
            "TRANSACTION_FAILURE | transactionId={} | account={} | operation={} | reason={}",

            request != null ? request.transactionId() : null,

            request != null ? request.sourceAccount() : null,

            "TRANSFER",

            e.getMessage(),

            e
    );

    throw e;
}
}


                                              //

private TransactionResponse getExistingTransaction( TransactionRequest request,TransactionType expectedType) {

    return transactionRepository.findById(request.transactionId()).map(existing -> {

    boolean sameTransaction =  existing.getTransactionType() == expectedType && existing.getRequestedAmount().compareTo(request.amount()) == 0
                        && java.util.Objects.equals(existing.getRequestedSourceAccount(), request.sourceAccount())
                        && java.util.Objects.equals( existing.getRequestedDestinationAccount(), request.destinationAccount());

                if (!sameTransaction) {
                 throw new DuplicateTransactionException("Transaction ID already exists with different details: "
                 + request.transactionId()
                    );
                }

                return createResponse(
                        existing,
                        "Transaction already processed. Returning existing result."
                );
            })
            .orElse(null);
}



                                      //

    private BankTransaction reserveTransaction(TransactionRequest request,TransactionType type) {

        BankTransaction transaction = new BankTransaction();

                      transaction.setTransactionId(request.transactionId());
                       transaction.setTransactionType(type);
                       transaction.setRequestedAmount(request.amount());
                         transaction.setAmount(request.amount());

               transaction.setRequestedSourceAccount(request.sourceAccount());
               transaction.setRequestedDestinationAccount(request.destinationAccount());

                    transaction.setStatus(TransactionStatus.PROCESSING);

                 return transactionRepository.saveAndFlush(transaction);
}




                                             //

    private void validateRequest(TransactionRequest request, TransactionType expectedType) {

        if (request == null) {
            throw new InvalidTransactionException("Transaction request cannot be empty");
        }

        if (request.type() != expectedType) {
            throw new InvalidTransactionException("Invalid transaction type for this operation");
        }

        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException("Transaction amount must be greater than zero");
        }

        if (request.transactionId() == null || request.transactionId().isBlank()) {
            throw new InvalidTransactionException( "Transaction ID is required");
        }
    }



    private void validateActiveAccount(Account account) {

        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new AccountInactiveException("Account is not active");
        }
    }

    private TransactionResponse createResponse(BankTransaction transaction, String message) {

        return new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getStatus(),
                message,
                transaction.getCreatedAt() != null
                        ? transaction.getCreatedAt()
                        : LocalDateTime.now()
        );
    } 

                                              
                                                 //
    private void logSuccessAfterCommit(BankTransaction transaction, String operation, long startTime) {

    Runnable logAction = () -> {

        long durationMs = (System.nanoTime() - startTime) / 1_000_000;

        log.info( "TRANSACTION_SUCCESS | transactionId={} | account={} | " +
                "operation={} | result=SUCCESS | thread={} | durationMs={}",

                transaction.getTransactionId(),

             transaction.getRequestedSourceAccount() != null 
             ? transaction.getRequestedSourceAccount():transaction.getRequestedDestinationAccount(), operation,
                                                        Thread.currentThread().getName(), durationMs);
            };

    if (TransactionSynchronizationManager.isSynchronizationActive()) {

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        logAction.run();
                    }

                }
        );

    }
     else {

        logAction.run();

    }

}
}
