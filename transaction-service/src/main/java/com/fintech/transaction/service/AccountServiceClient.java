package com.fintech.transaction.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountServiceClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${services.account-service.url}")
    private String accountServiceUrl;

    public boolean validateAccount(String accountNumber, String token) {
        try {
            log.info("Validating account: {}", accountNumber);

            Map<String, Boolean> response = webClientBuilder.build()
                    .get()
                    .uri(accountServiceUrl + "/api/accounts/" + accountNumber + "/validate")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            boolean isValid = response != null && Boolean.TRUE.equals(response.get("valid"));
            log.info("Account {} validation result: {}", accountNumber, isValid);
            return isValid;

        } catch (Exception e) {
            log.error("Error validating account {}: {}", accountNumber, e.getMessage());
            return false;
        }
    }

    public void debitAccount(String accountNumber, BigDecimal amount, String token) {
        log.info("Debiting {} from account: {}", amount, accountNumber);

        webClientBuilder.build()
                .post()
                .uri(accountServiceUrl + "/api/accounts/" + accountNumber + "/debit")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("amount", amount))
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        log.info("Account debited successfully");
    }

    public void creditAccount(String accountNumber, BigDecimal amount, String token) {
        log.info("Crediting {} to account: {}", amount, accountNumber);

        webClientBuilder.build()
                .post()
                .uri(accountServiceUrl + "/api/accounts/" + accountNumber + "/credit")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("amount", amount))
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        log.info("Account credited successfully");
    }
}
