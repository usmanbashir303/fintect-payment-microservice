package com.fintech.transaction.controller;

import com.fintech.transaction.dto.TransactionDTO;
import com.fintech.transaction.dto.TransactionRequest;
import com.fintech.transaction.service.TransactionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<TransactionDTO> createTransaction(
            @Valid @RequestBody TransactionRequest request,
            HttpServletRequest httpRequest) {

        String token = (String) httpRequest.getAttribute("jwt");
        TransactionDTO transaction = transactionService.processTransaction(request, token);
        return new ResponseEntity<>(transaction, HttpStatus.CREATED);
    }

    @GetMapping("/{transactionReference}")
    public ResponseEntity<TransactionDTO> getTransaction(@PathVariable String transactionReference) {
        TransactionDTO transaction = transactionService.getTransaction(transactionReference);
        return ResponseEntity.ok(transaction);
    }

    @GetMapping("/account/{accountNumber}")
    public ResponseEntity<List<TransactionDTO>> getAccountTransactions(@PathVariable String accountNumber) {
        List<TransactionDTO> transactions = transactionService.getAccountTransactions(accountNumber);
        return ResponseEntity.ok(transactions);
    }
}
