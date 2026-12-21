package com.banking.system.service;

import com.banking.system.dto.AccountRequest;
import com.banking.system.dto.AccountResponse;
import com.banking.system.entity.Account;
import com.banking.system.entity.Customer;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.CustomerRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.banking.system.entity.AccountStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.banking.system.repository.UserRepository;

import java.util.List;
import java.math.BigDecimal;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    public AccountService(AccountRepository accountRepository, CustomerRepository customerRepository,UserRepository userRepository) {

    this.accountRepository = accountRepository;
    this.customerRepository = customerRepository;
    this.userRepository = userRepository;
}

    @Transactional
    public AccountResponse createAccount(AccountRequest request) {

        if (accountRepository.existsById(request.accountId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Account ID already exists"
            );
        }

        Customer customer = customerRepository.findByIdForUpdate(request.customerId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Customer not found"
            ));

        if (!Boolean.TRUE.equals(customer.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot create an account for a deactivated customer");
        }

        Account account = new Account();

        account.setAccountId(request.accountId());
        account.setCustomer(customer);
        account.setBalance(request.initialBalance());
       account.setStatus(AccountStatus.ACTIVE);

        Account savedAccount = accountRepository.saveAndFlush(account);

        return toResponse(savedAccount);
    }



    public AccountResponse getAccount(String accountId, String email) {

    var user = userRepository.findByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.UNAUTHORIZED, "Authenticated user not found"
        ));

    if (user.getCustomer() == null) {
        throw new ResponseStatusException(
            HttpStatus.FORBIDDEN, "User is not associated with a customer"
        );
    }

    Long customerId = user.getCustomer().getCustomerId();

    Account account = getAccountForCustomer(accountId, customerId);

    return toResponse(account);
}





    public BigDecimal getAccountBalance(String accountId, String email) {

    var user = userRepository.findByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.UNAUTHORIZED, "Authenticated user not found"
        ));

    if (user.getCustomer() == null) {
        throw new ResponseStatusException(
            HttpStatus.FORBIDDEN, "User is not associated with a customer"
        );
    }

    Long customerId = user.getCustomer().getCustomerId();

    Account account = getAccountForCustomer(accountId, customerId);

    return account.getBalance();
    }



    public List<AccountResponse> getCustomerAccounts(Long customerId, String email) {

    var user = userRepository.findByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.UNAUTHORIZED, "Authenticated user not found"
        ));

    if (user.getCustomer() == null ||
        !user.getCustomer().getCustomerId().equals(customerId)) {

        throw new org.springframework.security.access.AccessDeniedException(
            "You are not authorized to access these accounts."
        );
    }

    if (!customerRepository.existsById(customerId)) {
        throw new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Customer not found"
        );
    }

    return accountRepository.findAllByCustomer_CustomerId(customerId)
        .stream()
        .map(this::toResponse)
        .toList();
}



    public Page<AccountResponse> getAllAccounts(Pageable pageable) {
                return accountRepository.findAll(pageable)
                   .map(this::toResponse);
        }


        @Transactional
        public AccountResponse updateAccountStatus(String accountId, AccountStatus newStatus) {
        Account account = accountRepository.findByAccountIdForUpdate(accountId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Account not found"
        ));

           account.setStatus(newStatus);
           // An explicit account-level status change supersedes customer deactivation history.
           account.setStatusBeforeCustomerDeactivation(null);
            Account updatedAccount = accountRepository.saveAndFlush(account);
            return toResponse(updatedAccount);
              }



        private Account getAccountForCustomer(String accountId, Long customerId) {
            Account account = accountRepository.findById(accountId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Account not found"
        ));

    if (!account.getCustomer().getCustomerId().equals(customerId)) {
        throw new org.springframework.security.access.AccessDeniedException(
            "You are not authorized to access this account."
        );
    }

    return account;
}

    private AccountResponse toResponse(Account account) 
    {
        return new AccountResponse(
            account.getAccountId(),
            account.getCustomer().getCustomerId(),
            account.getCustomer().getFullName(),
            account.getBalance(),
           account.getStatus().name(),
            account.getCreatedAt()
        );
    }
}
