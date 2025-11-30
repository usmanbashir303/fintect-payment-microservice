package com.fintech.account.controller;

import com.fintech.account.dto.AccountDTO;
import com.fintech.account.dto.CreateAccountRequest;
import com.fintech.account.model.User;
import com.fintech.account.repository.UserRepository;
import com.fintech.account.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final UserRepository userRepository;

    @PostMapping
    public ResponseEntity<AccountDTO> createAccount(
            @Valid @RequestBody CreateAccountRequest request,
            Authentication authentication) {

        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        AccountDTO account = accountService.createAccount(request, user.getId());
        return new ResponseEntity<>(account, HttpStatus.CREATED);
    }

    @GetMapping("/{accountNumber}")
    public ResponseEntity<AccountDTO> getAccount(@PathVariable String accountNumber) {
        AccountDTO account = accountService.getAccountByNumber(accountNumber);
        return ResponseEntity.ok(account);
    }

    @GetMapping("/{accountNumber}/balance")
    public ResponseEntity<Map<String, BigDecimal>> getBalance(@PathVariable String accountNumber) {
        BigDecimal balance = accountService.getBalance(accountNumber);
        return ResponseEntity.ok(Map.of("balance", balance));
    }

    @GetMapping("/my-accounts")
    public ResponseEntity<List<AccountDTO>> getMyAccounts(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<AccountDTO> accounts = accountService.getUserAccounts(user.getId());
        return ResponseEntity.ok(accounts);
    }

    @PostMapping("/{accountNumber}/debit")
    public ResponseEntity<Map<String, String>> debit(
            @PathVariable String accountNumber,
            @RequestBody Map<String, BigDecimal> request) {

        accountService.debit(accountNumber, request.get("amount"));
        return ResponseEntity.ok(Map.of("message", "Debit successful"));
    }

    @PostMapping("/{accountNumber}/credit")
    public ResponseEntity<Map<String, String>> credit(
            @PathVariable String accountNumber,
            @RequestBody Map<String, BigDecimal> request) {

        accountService.credit(accountNumber, request.get("amount"));
        return ResponseEntity.ok(Map.of("message", "Credit successful"));
    }

    @GetMapping("/{accountNumber}/validate")
    public ResponseEntity<Map<String, Boolean>> validateAccount(@PathVariable String accountNumber) {
        boolean isValid = accountService.validateAccount(accountNumber);
        return ResponseEntity.ok(Map.of("valid", isValid));
    }
}
