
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
import com.banking.system.entity.AccountStatus;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class TransactionExecutionService {

private static final Logger log = LoggerFactory.getLogger(TransactionExecutionService.class);

    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;
    private final TransactionAuditService transactionAuditService;

    public TransactionExecutionService(AccountRepository accountRepository,BankTransactionRepository transactionRepository,
                                      TransactionAuditService transactionAuditService)
     {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.transactionAuditService = transactionAuditService;
    }





                                        //
   @Transactional
public TransactionResponse deposit(TransactionRequest request) {

    long startTime = System.nanoTime();

    validateRequest(request, TransactionType.DEPOSIT);

    BankTransaction transaction =  reserveTransaction(request, TransactionType.DEPOSIT);

    if (request.destinationAccount() == null ||
            request.destinationAccount().isBlank()) {
        throw new InvalidTransactionException(
                "Destination account is required for deposit");
    }

    Account account = accountRepository
            .findByAccountIdForUpdate(request.destinationAccount())
            .orElseThrow(() -> new AccountNotFoundException(
                    "Destination account not found: "
                            + request.destinationAccount()));

    validateActiveAccount(account);

    BigDecimal newBalance = account.getBalance().add(request.amount());

    account.setBalance(newBalance);
    accountRepository.save(account);

    transaction.setDestinationAccount(account);
    transaction.setStatus(TransactionStatus.SUCCESS);

    BankTransaction savedTransaction =
            transactionRepository.saveAndFlush(transaction);

    transactionAuditService.recordSuccess(savedTransaction, startTime);

    logSuccessAfterCommit(savedTransaction, "DEPOSIT", startTime);

    return createResponse(savedTransaction, "Deposit successful");
}

                                  //

    @Transactional
    public TransactionResponse withdraw(TransactionRequest request) {
          long startTime = System.nanoTime();


        validateRequest(request, TransactionType.WITHDRAWAL);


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

    }


                            //

@Transactional
public TransactionResponse transfer(TransactionRequest request) {

     long startTime = System.nanoTime();

    validateRequest(request, TransactionType.TRANSFER);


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

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountInactiveException("Account is not active");
        }
    }

  private TransactionResponse createResponse(BankTransaction transaction, String message) {

    return new TransactionResponse(
            transaction.getTransactionId(),
            transaction.getTransactionType(),
            transaction.getAmount(),
            transaction.getStatus(),
            transaction.getSourceAccount() != null
                    ? transaction.getSourceAccount().getAccountId()
                    : null,
            transaction.getDestinationAccount() != null
                    ? transaction.getDestinationAccount().getAccountId()
                    : null,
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

        log.info(
                "TRANSACTION_SUCCESS | transactionId={} | operation={} | result=SUCCESS | thread={} | durationMs={}",
                transaction.getTransactionId(),
                operation,
                Thread.currentThread().getName(),
                durationMs
        );
    };

    if (TransactionSynchronizationManager.isSynchronizationActive()) {

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

            @Override
            public void afterCommit() {
                logAction.run();
            }
        });

    } else {
        logAction.run();
    }
}
}
