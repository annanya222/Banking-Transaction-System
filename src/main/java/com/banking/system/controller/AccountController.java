
package com.banking.system.controller;

import com.banking.system.dto.AccountRequest;
import com.banking.system.dto.AccountResponse;
import com.banking.system.service.AccountService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount( @Valid @RequestBody AccountRequest request) 
    {
        return accountService.createAccount(request);
    }


    @GetMapping("/{accountId}")
    public AccountResponse getAccount( @PathVariable String accountId)
    {
        return accountService.getAccount(accountId);
    }

    @GetMapping("/customer/{customerId}")
    public List<AccountResponse> getCustomerAccounts(@PathVariable Long customerId)
    {
        return accountService.getCustomerAccounts(customerId);
    }
}
