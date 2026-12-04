package com.banking.system.controller;

import com.banking.system.dto.TransactionRequest;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.service.TransactionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

private final TransactionService transactionService;

public TransactionController(TransactionService transactionService) {
this.transactionService = transactionService;
}


@PostMapping("/deposit")
public ResponseEntity<TransactionResponse> deposit(@Valid @RequestBody TransactionRequest request) {

TransactionResponse response = transactionService.deposit(request);
return ResponseEntity
.status(HttpStatus.CREATED)
.body(response);
}


@PostMapping("/withdrawal")
public ResponseEntity<TransactionResponse> withdraw(@Valid @RequestBody TransactionRequest request) {
    
TransactionResponse response = transactionService.withdraw(request);
return ResponseEntity
.status(HttpStatus.CREATED)
.body(response);
}


@PostMapping("/transfer")
public ResponseEntity<TransactionResponse> transfer(@Valid @RequestBody TransactionRequest request) {
    TransactionResponse response = transactionService.transfer(request);
    return ResponseEntity
           .status(HttpStatus.CREATED)
                .body(response);
}

}
