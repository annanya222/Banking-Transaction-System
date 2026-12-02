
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

import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;

    public AccountService(AccountRepository accountRepository, CustomerRepository customerRepository) 
    {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional
    public AccountResponse createAccount(AccountRequest request) {

        if (accountRepository.existsById(request.accountId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Account ID already exists"
            );
        }

        Customer customer = customerRepository.findById(request.customerId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Customer not found"
            ));

        Account account = new Account();

        account.setAccountId(request.accountId());
        account.setCustomer(customer);
        account.setBalance(request.initialBalance());
        account.setStatus("ACTIVE");

        Account savedAccount = accountRepository.saveAndFlush(account);

        return toResponse(savedAccount);
    }



    public AccountResponse getAccount(String accountId) {

        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Account not found"
            ));

        return toResponse(account);
    }



    public List<AccountResponse> getCustomerAccounts(Long customerId) {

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

    

    private AccountResponse toResponse(Account account) 
    {
        return new AccountResponse(
            account.getAccountId(),
            account.getCustomer().getCustomerId(),
            account.getCustomer().getFullName(),
            account.getBalance(),
            account.getStatus(),
            account.getCreatedAt()
        );
    }
}
