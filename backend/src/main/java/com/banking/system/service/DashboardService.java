
package com.banking.system.service;

import com.banking.system.dto.DashboardSummaryResponse;
import com.banking.system.dto.TransactionStatsResponse;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.enums.TransactionType;
import com.banking.system.enums.TransactionStatus;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankTransactionRepository;
import com.banking.system.repository.FailedTransactionRepository;
import com.banking.system.repository.CustomerRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.banking.system.entity.User;
import com.banking.system.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;

@Service
public class DashboardService {

    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;
    private final FailedTransactionRepository failedTransactionRepository;
    private final CustomerRepository customerRepository;
    private final TransactionService transactionService;
    private final UserRepository userRepository;

    public DashboardService(
            AccountRepository accountRepository,
            BankTransactionRepository transactionRepository,
            FailedTransactionRepository failedTransactionRepository,
            CustomerRepository customerRepository,
            TransactionService transactionService, UserRepository userRepository) {

        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.failedTransactionRepository = failedTransactionRepository;
        this.customerRepository = customerRepository;
        this.transactionService = transactionService;
        this.userRepository = userRepository;
    }

    private void validateCustomer(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer not found with ID: " + customerId
            );
        }
    }


    private Long getAuthenticatedCustomerId(String email) {

    User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new AccessDeniedException(
                    "Authenticated user not found."
            ));

    if (user.getCustomer() == null) {
        throw new AccessDeniedException(
                "This user is not associated with a customer."
        );
    }

    return user.getCustomer().getCustomerId();
}



   public DashboardSummaryResponse getDashboardSummary(Long customerId, String email) {
        Long authenticatedCustomerId = getAuthenticatedCustomerId(email);

if (!authenticatedCustomerId.equals(customerId)) {
    throw new AccessDeniedException(
            "You are not authorized to access this customer's dashboard."
    );
}

        validateCustomer(customerId);

        Long totalAccounts =
                accountRepository.countCustomerAccounts(customerId);

        BigDecimal totalBalance =
                accountRepository.getTotalBalanceByCustomerId(customerId);

        Long totalDeposits = transactionRepository
                .countCustomerTransactionsByTypeAndStatus(
                        customerId, TransactionType.DEPOSIT,
                        TransactionStatus.SUCCESS);

        Long totalWithdrawals = transactionRepository
                .countCustomerTransactionsByTypeAndStatus(
                        customerId, TransactionType.WITHDRAWAL,
                        TransactionStatus.SUCCESS);

        Long totalTransfers = transactionRepository
                .countCustomerTransactionsByTypeAndStatus(
                        customerId, TransactionType.TRANSFER,
                        TransactionStatus.SUCCESS);

        Long successfulTransactions = totalDeposits
                + totalWithdrawals
                + totalTransfers;

        Long failedTransactions =
                failedTransactionRepository
                        .countFailedTransactionsByCustomerId(customerId);

        return new DashboardSummaryResponse(
                customerId,
                totalAccounts,
                totalBalance,
                totalDeposits,
                totalWithdrawals,
                totalTransfers,
                successfulTransactions,
                failedTransactions
        );
    }

    public TransactionStatsResponse getTransactionStats(Long customerId, String email) {
        Long authenticatedCustomerId = getAuthenticatedCustomerId(email);

            if (!authenticatedCustomerId.equals(customerId)) {
              throw new AccessDeniedException("You are not authorized to access this customer's transaction statistics.");
}
        validateCustomer(customerId);

        Long totalDeposits = transactionRepository
                .countCustomerTransactionsByTypeAndStatus(
                        customerId, TransactionType.DEPOSIT,
                        TransactionStatus.SUCCESS);

        Long totalWithdrawals = transactionRepository
                .countCustomerTransactionsByTypeAndStatus(
                        customerId, TransactionType.WITHDRAWAL,
                        TransactionStatus.SUCCESS);

        Long totalTransfers = transactionRepository
                .countCustomerTransactionsByTypeAndStatus(
                        customerId, TransactionType.TRANSFER,
                        TransactionStatus.SUCCESS);

        Long successfulTransactions = totalDeposits
                + totalWithdrawals
                + totalTransfers;

        Long failedTransactions =
                failedTransactionRepository
                        .countFailedTransactionsByCustomerId(customerId);

        return new TransactionStatsResponse(
                customerId,
                totalDeposits,
                totalWithdrawals,
                totalTransfers,
                successfulTransactions,
                failedTransactions
        );
    }

    public Page<TransactionResponse> getRecentTransactions(Long customerId, String email) {

        validateCustomer(customerId);

        return transactionService.getTransactionsByCustomerId(
        customerId,
        email,
        PageRequest.of(
                0,
                5,
                Sort.by(Sort.Direction.DESC, "createdAt")
        )
);
    }
}
