package com.banking.system.service;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.entity.Account;
import com.banking.system.entity.BankTransaction;
import com.banking.system.enums.TransactionType;
import com.banking.system.repository.BankTransactionRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.banking.system.exception.InvalidTransactionException;
import com.banking.system.exception.DuplicateTransactionException;
import org.springframework.dao.DataIntegrityViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.banking.system.enums.TransactionStatus;
import com.banking.system.repository.UserRepository;
import com.banking.system.repository.AccountRepository;
import com.banking.system.entity.User;
import org.springframework.security.access.AccessDeniedException;


@Service
public class TransactionService {

private static final Logger log = LoggerFactory.getLogger(TransactionService.class);
    private final BankTransactionRepository transactionRepository;
    private final FailureRecordingService failureRecordingService;
    private final TransactionExecutionService transactionExecutionService;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;

   public TransactionService(
        BankTransactionRepository transactionRepository,
        FailureRecordingService failureRecordingService,
        TransactionExecutionService transactionExecutionService,
        UserRepository userRepository,
        AccountRepository accountRepository) {

    this.transactionRepository = transactionRepository;
    this.failureRecordingService = failureRecordingService;
    this.transactionExecutionService = transactionExecutionService;
    this.userRepository = userRepository;
    this.accountRepository = accountRepository;
}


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
        failureRecordingService.recordFailure(
        transactionId,
        request != null ? request.sourceAccount() : null,
        request != null ? request.destinationAccount() : null,
        errorCategory,
        exception.getMessage(),
        outcome
);

    } catch (RuntimeException recordingException) {
        
        log.error(
        "FAILURE_RECORDING_ERROR | transactionId={} | errorCategory={}",
        transactionId,
        recordingException.getClass().getSimpleName(),
        recordingException
);
    }
}





        
    
                                        //
    public TransactionResponse deposit(TransactionRequest request, String email){

    try {
        validateRequest(request, TransactionType.DEPOSIT);
        validateTransactionOwnership(request, email);

        TransactionResponse existing = getExistingTransaction(request, TransactionType.DEPOSIT);

        if (existing != null) {
            return existing;
        }

        try {
    return transactionExecutionService.deposit(request);

          } catch (DataIntegrityViolationException e) {

          TransactionResponse existingTransaction = getExistingTransaction(request, TransactionType.DEPOSIT);

           if (existingTransaction != null) {
                 return existingTransaction;
                       }

    throw e;
}

    } catch (RuntimeException e) {

        recordFailureSafely(request, e);

       log.warn(
        "TRANSACTION_FAILURE | transactionId={} | operation={} | errorCategory={} | message={}",
        request != null ? request.transactionId() : "UNKNOWN",
        "DEPOSIT",
        e.getClass().getSimpleName(),
        e.getMessage()
);
        throw e;
    }
}


                                  //

    public TransactionResponse withdraw(TransactionRequest request, String email){
    try {
        validateRequest(request, TransactionType.WITHDRAWAL);
        validateTransactionOwnership(request, email);

        TransactionResponse existing = getExistingTransaction(request, TransactionType.WITHDRAWAL);

        if (existing != null) {
            return existing;
        }

        try {
    return transactionExecutionService.withdraw(request);

} catch (DataIntegrityViolationException e) {

    TransactionResponse existingTransaction = getExistingTransaction(request, TransactionType.WITHDRAWAL);

    if (existingTransaction != null) {
        return existingTransaction;
    }

    throw e;
}

    } catch (RuntimeException e) {

        recordFailureSafely(request, e);

       log.warn(
        "TRANSACTION_FAILURE | transactionId={} | operation={} | errorCategory={} | message={}",
        request != null ? request.transactionId() : "UNKNOWN",
        "WITHDRAWAL",
        e.getClass().getSimpleName(),
        e.getMessage()
);
        throw e;
    }
}

                            //

public TransactionResponse transfer(TransactionRequest request, String email){

    try {
        validateRequest(request, TransactionType.TRANSFER);
        validateTransactionOwnership(request, email);

        TransactionResponse existing =
                getExistingTransaction(request, TransactionType.TRANSFER);

        if (existing != null) {
            return existing;
        }

        try {
    return transactionExecutionService.transfer(request);

} catch (DataIntegrityViolationException e) {

    TransactionResponse existingTransaction = getExistingTransaction(request, TransactionType.TRANSFER);

    if (existingTransaction != null) {
        return existingTransaction;
    }

    throw e;
}

    } catch (RuntimeException e) {

        recordFailureSafely(request, e);

        log.warn(
        "TRANSACTION_FAILURE | transactionId={} | operation={} | errorCategory={} | message={}",
        request != null ? request.transactionId() : "UNKNOWN",
        "TRANSFER",
        e.getClass().getSimpleName(),
        e.getMessage()
);

        throw e;
    }
}





private Long getAuthenticatedCustomerId(String email) {
    User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "User not found"
            ));

    if (user.getCustomer() == null) {
        throw new AccessDeniedException(
                "This user is not associated with a customer."
        );
    }

    return user.getCustomer().getCustomerId();
}



private void validateTransactionOwnership( TransactionRequest request, String email) {

    Long customerId = getAuthenticatedCustomerId(email);

    String accountId;

    switch (request.type()) {
        case DEPOSIT -> accountId = request.destinationAccount();
        case WITHDRAWAL, TRANSFER -> accountId = request.sourceAccount();
        default -> throw new IllegalArgumentException(
                "Invalid transaction type"
        );
    }

    Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Account not found"
            ));

    if (!account.getCustomer().getCustomerId().equals(customerId)) {
        throw new AccessDeniedException(
                "You are not authorized to perform this transaction."
        );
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


   public TransactionResponse getTransactionById(String transactionId, String email) {

    BankTransaction transaction = transactionRepository.findById(transactionId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Transaction not found with ID: " + transactionId
            ));

    Long customerId = getAuthenticatedCustomerId(email);

    boolean isOwner =
            (transaction.getSourceAccount() != null &&
             transaction.getSourceAccount().getCustomer().getCustomerId().equals(customerId))
            ||
            (transaction.getDestinationAccount() != null &&
             transaction.getDestinationAccount().getCustomer().getCustomerId().equals(customerId));

    if (!isOwner) {
        throw new AccessDeniedException(
                "You are not authorized to access this transaction."
        );
    }

    return createResponse(transaction, "Transaction retrieved successfully");
}
                                                              //

public Page<TransactionResponse> getAllTransactions(Pageable pageable) {

    return transactionRepository.findAll(pageable)
            .map(transaction -> createResponse(
                    transaction,
                    "Transaction retrieved successfully"
            ));
}

public Page<TransactionResponse> getTransactionsByAccountId(String accountId, String email, Pageable pageable) {

    Long customerId = getAuthenticatedCustomerId(email);

    Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Account not found"
            ));

    if (!account.getCustomer().getCustomerId().equals(customerId)) {
        throw new AccessDeniedException(
                "You are not authorized to access this account's transactions."
        );
    }

    return transactionRepository
            .findBySourceAccount_AccountIdOrDestinationAccount_AccountId(
                    accountId,
                    accountId,
                    pageable
            )
            .map(transaction -> createResponse(
                    transaction,
                    "Transaction retrieved successfully"
            ));
}




                                              //
public Page<TransactionResponse> getTransactionsByCustomerId(Long customerId, String email, Pageable pageable) {

    Long authenticatedCustomerId = getAuthenticatedCustomerId(email);

    if (!authenticatedCustomerId.equals(customerId)) {
        throw new AccessDeniedException(
                "You are not authorized to access this customer's transactions."
        );
    }

    return transactionRepository
            .findBySourceAccount_Customer_CustomerIdOrDestinationAccount_Customer_CustomerId(
                    customerId,
                    customerId,
                    pageable
            )
            .map(transaction -> createResponse(
                    transaction,
                    "Transaction retrieved successfully"
            ));
}

public Page<TransactionResponse> getTransactionsByType(
        TransactionType type, Pageable pageable) {

    return transactionRepository.findByTransactionType(type, pageable)
            .map(transaction -> createResponse(
                    transaction,
                    "Transaction retrieved successfully"
            ));
}

public Page<TransactionResponse> getTransactionsByStatus(
        TransactionStatus status,
        Pageable pageable) {

    return transactionRepository.findByStatus(status, pageable)
            .map(transaction -> createResponse(
                    transaction,
                    "Transaction retrieved successfully"
            ));
}

public Page<TransactionResponse> getTransactionsByFilters(
        LocalDateTime startDate,
        LocalDateTime endDate,
        TransactionType type,
        TransactionStatus status,
        String accountId,
        Pageable pageable) {

    return transactionRepository.findByFilters(
            startDate,
            endDate,
            type,
            status,
            accountId,
            pageable
    ).map(transaction -> createResponse(
            transaction,
            "Transaction retrieved successfully"
    ));
}
}
