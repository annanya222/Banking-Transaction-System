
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

@Service
public class TransactionService {

    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;

    public TransactionService(AccountRepository accountRepository,BankTransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }
                             //
    @Transactional
    public TransactionResponse deposit(TransactionRequest request) {

        validateRequest(request, TransactionType.DEPOSIT);

        TransactionResponse existing = getExistingTransaction(request, TransactionType.DEPOSIT);

                     if (existing != null) {
                           return existing;
                               }

    BankTransaction transaction = reserveTransaction(request, TransactionType.DEPOSIT);


        if (request.destinationAccount() == null || request.destinationAccount().isBlank()) {
            throw new IllegalArgumentException(
                    "Destination account is required for deposit"
            );
        }

        Account account = accountRepository
                .findByAccountIdForUpdate(request.destinationAccount())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Destination account not found"
                ));

        validateActiveAccount(account);

        BigDecimal newBalance = account.getBalance().add(request.amount()); 

        account.setBalance(newBalance);

        accountRepository.save(account);

       transaction.setDestinationAccount(account);
       transaction.setStatus(TransactionStatus.SUCCESS);
       BankTransaction savedTransaction = transactionRepository.saveAndFlush(transaction);

        return createResponse( savedTransaction, "Deposit successful");
    }


                                  //

    @Transactional
    public TransactionResponse withdraw(TransactionRequest request) {

        validateRequest(request, TransactionType.WITHDRAWAL);

        TransactionResponse existing = getExistingTransaction(request, TransactionType.WITHDRAWAL);
                        
                        if (existing != null) { 
                              return existing;
                                   }

           BankTransaction transaction = reserveTransaction(request, TransactionType.WITHDRAWAL);

        if (request.sourceAccount() == null || request.sourceAccount().isBlank()) {
            throw new IllegalArgumentException(
                    "Source account is required for withdrawal"
            );
        }

        Account account = accountRepository.findByAccountIdForUpdate(request.sourceAccount())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Source account not found"
                ));

        validateActiveAccount(account);

        if (account.getBalance().compareTo(request.amount()) < 0) 
        {
            throw new IllegalStateException(
                    "Insufficient account balance"
            );
        }

        BigDecimal newBalance = account.getBalance().subtract(request.amount());

        account.setBalance(newBalance);

        accountRepository.save(account);

       

                   transaction.setSourceAccount(account);
                   transaction.setStatus(TransactionStatus.SUCCESS);

           BankTransaction savedTransaction =  transactionRepository.saveAndFlush(transaction);

                   return createResponse(savedTransaction, "Withdrawal successful");
    }


                            //

@Transactional
public TransactionResponse transfer(TransactionRequest request) {

    validateRequest(request, TransactionType.TRANSFER);

     TransactionResponse existing = getExistingTransaction(request, TransactionType.TRANSFER);
                   if (existing != null) {
                        return existing;
                           }

      BankTransaction transaction = reserveTransaction(request, TransactionType.TRANSFER);

    if (request.sourceAccount() == null || request.sourceAccount().isBlank()) {
        throw new IllegalArgumentException("Source account is required");
    }

    if (request.destinationAccount() == null || request.destinationAccount().isBlank()) {
        throw new IllegalArgumentException("Destination account is required");
    }

    String sourceId = request.sourceAccount();
    String destinationId = request.destinationAccount();

    if (sourceId.equals(destinationId)) {
        throw new IllegalArgumentException("Source and destination accounts cannot be the same");
    }


    String firstId = sourceId.compareTo(destinationId) < 0 ? sourceId : destinationId;

    String secondId = sourceId.compareTo(destinationId) < 0 ? destinationId : sourceId;

    Account firstAccount = accountRepository
            .findByAccountIdForUpdate(firstId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found: " + firstId));

    Account secondAccount = accountRepository
            .findByAccountIdForUpdate(secondId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found: " + secondId));

  
    Account sourceAccount = sourceId.equals(firstId) ? firstAccount : secondAccount;

    Account destinationAccount = destinationId.equals(firstId) ? firstAccount : secondAccount;

    validateActiveAccount(sourceAccount);
    validateActiveAccount(destinationAccount);

    if (sourceAccount.getBalance().compareTo(request.amount()) < 0) {
        throw new IllegalStateException("Insufficient balance in source account");
    }

    
    sourceAccount.setBalance(sourceAccount.getBalance().subtract(request.amount()));

    
    destinationAccount.setBalance(destinationAccount.getBalance().add(request.amount()));

    accountRepository.save(sourceAccount);
    accountRepository.save(destinationAccount);


          transaction.setSourceAccount(sourceAccount);
          transaction.setDestinationAccount(destinationAccount);

          transaction.setStatus(TransactionStatus.SUCCESS);

         BankTransaction savedTransaction = transactionRepository.saveAndFlush(transaction);
            return createResponse(savedTransaction, "Transfer successful");
}


                                              //

private TransactionResponse getExistingTransaction( TransactionRequest request,TransactionType expectedType) {

    return transactionRepository.findById(request.transactionId()).map(existing -> {

    boolean sameTransaction =  existing.getTransactionType() == expectedType && existing.getRequestedAmount().compareTo(request.amount()) == 0
                        && java.util.Objects.equals(existing.getRequestedSourceAccount(), request.sourceAccount())
                        && java.util.Objects.equals( existing.getRequestedDestinationAccount(), request.destinationAccount());

                if (!sameTransaction) {
                    throw new IllegalArgumentException(
                            "Transaction ID already exists with different details: "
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
            throw new IllegalArgumentException("Transaction request cannot be empty");
        }

        if (request.type() != expectedType) {
            throw new IllegalArgumentException(
                    "Invalid transaction type for this operation"
            );
        }

        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Transaction amount must be greater than zero"
            );
        }

        if (request.transactionId() == null || request.transactionId().isBlank()) {
            throw new IllegalArgumentException(
                    "Transaction ID is required"
            );
        }
    }




    private void validateActiveAccount(Account account) {

        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new IllegalStateException(
                    "Account is not active"
            );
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
}
