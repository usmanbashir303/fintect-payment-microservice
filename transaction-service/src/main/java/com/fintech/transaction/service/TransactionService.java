package com.fintech.transaction.service;

import com.fintech.transaction.dto.PaymentEvent;
import com.fintech.transaction.dto.TransactionDTO;
import com.fintech.transaction.dto.TransactionRequest;
import com.fintech.transaction.exception.TransactionNotFoundException;
import com.fintech.transaction.messaging.PaymentEventPublisher;
import com.fintech.transaction.model.Transaction;
import com.fintech.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountServiceClient accountServiceClient;
    private final PaymentEventPublisher eventPublisher;

    @Transactional
    public TransactionDTO processTransaction(TransactionRequest request, String token) {
        log.info("Processing transaction from {} to {}", request.getFromAccount(), request.getToAccount());

        // Create transaction record
        Transaction transaction = Transaction.builder()
                .transactionReference(generateTransactionReference())
                .fromAccount(request.getFromAccount())
                .toAccount(request.getToAccount())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .type(request.getType())
                .status(Transaction.TransactionStatus.PENDING)
                .description(request.getDescription())
                .build();

        transaction = transactionRepository.save(transaction);

        try {
            // Validate accounts
            if (!accountServiceClient.validateAccount(request.getFromAccount(), token)) {
                throw new RuntimeException("Invalid source account");
            }

            if (!accountServiceClient.validateAccount(request.getToAccount(), token)) {
                throw new RuntimeException("Invalid destination account");
            }

            // Update transaction status to PROCESSING
            transaction.setStatus(Transaction.TransactionStatus.PROCESSING);
            transaction = transactionRepository.save(transaction);

            // Process payment: Debit source account
            accountServiceClient.debitAccount(request.getFromAccount(), request.getAmount(), token);

            // Credit destination account
            accountServiceClient.creditAccount(request.getToAccount(), request.getAmount(), token);

            // Mark as completed
            transaction.setStatus(Transaction.TransactionStatus.COMPLETED);
            transaction = transactionRepository.save(transaction);

            log.info("Transaction completed successfully: {}", transaction.getTransactionReference());

            // Publish async events
            publishPaymentEvents(transaction);

        } catch (Exception e) {
            log.error("Transaction failed: {}", e.getMessage());
            transaction.setStatus(Transaction.TransactionStatus.FAILED);
            transaction.setErrorMessage(e.getMessage());
            transaction = transactionRepository.save(transaction);

            // Attempt to reverse any partial transactions if needed
            // In production, implement proper compensation logic

            throw new RuntimeException("Transaction failed: " + e.getMessage());
        }

        return mapToDTO(transaction);
    }

    @Transactional(readOnly = true)
    public TransactionDTO getTransaction(String transactionReference) {
        log.info("Fetching transaction: {}", transactionReference);
        Transaction transaction = transactionRepository.findByTransactionReference(transactionReference)
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found: " + transactionReference));
        return mapToDTO(transaction);
    }

    @Transactional(readOnly = true)
    public List<TransactionDTO> getAccountTransactions(String accountNumber) {
        log.info("Fetching transactions for account: {}", accountNumber);
        return transactionRepository.findByAccountNumber(accountNumber).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private void publishPaymentEvents(Transaction transaction) {
        PaymentEvent event = PaymentEvent.builder()
                .transactionReference(transaction.getTransactionReference())
                .fromAccount(transaction.getFromAccount())
                .toAccount(transaction.getToAccount())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .type(transaction.getType())
                .status(transaction.getStatus())
                .description(transaction.getDescription())
                .timestamp(LocalDateTime.now())
                .build();

        // Publish to notification queue (for email/SMS)
        eventPublisher.publishNotificationEvent(event);

        // Publish to ledger queue (for accounting)
        eventPublisher.publishLedgerEvent(event);
    }

    private String generateTransactionReference() {
        return "TXN-" + UUID.randomUUID().toString().toUpperCase().substring(0, 13);
    }

    private TransactionDTO mapToDTO(Transaction transaction) {
        return TransactionDTO.builder()
                .id(transaction.getId())
                .transactionReference(transaction.getTransactionReference())
                .fromAccount(transaction.getFromAccount())
                .toAccount(transaction.getToAccount())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .type(transaction.getType())
                .status(transaction.getStatus())
                .description(transaction.getDescription())
                .createdAt(transaction.getCreatedAt())
                .updatedAt(transaction.getUpdatedAt())
                .build();
    }
}
