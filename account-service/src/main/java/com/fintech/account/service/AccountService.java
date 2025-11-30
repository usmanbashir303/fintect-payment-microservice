package com.fintech.account.service;

import com.fintech.account.dto.AccountDTO;
import com.fintech.account.dto.CreateAccountRequest;
import com.fintech.account.exception.AccountNotFoundException;
import com.fintech.account.exception.InsufficientBalanceException;
import com.fintech.account.model.Account;
import com.fintech.account.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private static final SecureRandom random = new SecureRandom();

    @Transactional
    public AccountDTO createAccount(CreateAccountRequest request, Long userId) {
        log.info("Creating account for user: {}", userId);

        Account account = Account.builder()
                .accountNumber(generateAccountNumber())
                .userId(userId)
                .accountHolderName(request.getAccountHolderName())
                .balance(request.getInitialBalance())
                .status(Account.AccountStatus.ACTIVE)
                .type(request.getType())
                .currency(request.getCurrency())
                .build();

        Account savedAccount = accountRepository.save(account);
        log.info("Account created successfully: {}", savedAccount.getAccountNumber());

        return mapToDTO(savedAccount);
    }

    @Cacheable(value = "accounts", key = "#accountNumber")
    @Transactional(readOnly = true)
    public AccountDTO getAccountByNumber(String accountNumber) {
        log.info("Fetching account: {}", accountNumber);
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountNumber));
        return mapToDTO(account);
    }

    @Cacheable(value = "balances", key = "#accountNumber")
    @Transactional(readOnly = true)
    public BigDecimal getBalance(String accountNumber) {
        log.info("Fetching balance for account: {}", accountNumber);
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountNumber));
        return account.getBalance();
    }

    @Transactional(readOnly = true)
    public List<AccountDTO> getUserAccounts(Long userId) {
        log.info("Fetching accounts for user: {}", userId);
        return accountRepository.findActiveAccountsByUserId(userId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @CacheEvict(value = {"accounts", "balances"}, key = "#accountNumber")
    @Transactional
    public void debit(String accountNumber, BigDecimal amount) {
        log.info("Debiting {} from account: {}", amount, accountNumber);

        Account account = accountRepository.findByAccountNumberWithLock(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountNumber));

        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance in account: " + accountNumber);
        }

        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        log.info("Debit successful. New balance: {}", account.getBalance());
    }

    @CacheEvict(value = {"accounts", "balances"}, key = "#accountNumber")
    @Transactional
    public void credit(String accountNumber, BigDecimal amount) {
        log.info("Crediting {} to account: {}", amount, accountNumber);

        Account account = accountRepository.findByAccountNumberWithLock(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountNumber));

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        log.info("Credit successful. New balance: {}", account.getBalance());
    }

    @Transactional(readOnly = true)
    public boolean validateAccount(String accountNumber) {
        return accountRepository.existsByAccountNumber(accountNumber);
    }

    private String generateAccountNumber() {
        // Generate a 16-digit account number
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append(random.nextInt(10));
        }
        String accountNumber = sb.toString();

        // Ensure uniqueness
        if (accountRepository.existsByAccountNumber(accountNumber)) {
            return generateAccountNumber();
        }

        return accountNumber;
    }

    private AccountDTO mapToDTO(Account account) {
        return AccountDTO.builder()
                .id(account.getId())
                .accountNumber(account.getAccountNumber())
                .accountHolderName(account.getAccountHolderName())
                .balance(account.getBalance())
                .status(account.getStatus())
                .type(account.getType())
                .currency(account.getCurrency())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }
}
