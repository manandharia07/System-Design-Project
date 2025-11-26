// AccountServiceClient.java
package com.banking.orchestrator.service;

import com.banking.orchestrator.dto.AccountResponse;
import com.banking.orchestrator.dto.CreateAccountRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountServiceClient {

    @Value("${account-service.url}")
    private String accountServiceUrl;

    private final WebClient.Builder webClientBuilder;

    public AccountResponse createAccount(CreateAccountRequest request) {
        log.info("Creating account for: {}", request.getOwnerName());
        WebClient webClient = webClientBuilder.baseUrl(accountServiceUrl).build();
        return webClient.post()
                .uri("/accounts")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(AccountResponse.class)
                .block();
    }

    // Existing method kept for backward compatibility – calls the new method without auth header
    public AccountResponse getAccount(Long accountId) {
        return getAccount(accountId, null);
    }

    // New method that forwards Authorization header if provided
    public AccountResponse getAccount(Long accountId, String authHeader) {
        log.info("Fetching account: {}", accountId);
        WebClient webClient = webClientBuilder.baseUrl(accountServiceUrl).build();
        WebClient.RequestHeadersSpec<?> request = webClient.get()
                .uri("/accounts/{id}", accountId);
        if (authHeader != null) {
            request = request.header(HttpHeaders.AUTHORIZATION, authHeader);
        }
        return request.retrieve()
                .bodyToMono(AccountResponse.class)
                .block();
    }

    // Existing method kept – calls new method without auth header
    public void deposit(Long accountId, BigDecimal amount) {
        deposit(accountId, amount, null);
    }

    // New method that forwards Authorization header if provided
    public void deposit(Long accountId, BigDecimal amount, String authHeader) {
        log.info("Depositing {} to account {}", amount, accountId);
        WebClient webClient = webClientBuilder.baseUrl(accountServiceUrl).build();
        WebClient.RequestHeadersSpec<?> request = webClient.post()
                .uri("/accounts/{id}/deposit", accountId)
                .bodyValue(Map.of("amount", amount));
        if (authHeader != null) {
            request = request.header(HttpHeaders.AUTHORIZATION, authHeader);
        }
        request.retrieve()
                .bodyToMono(Void.class)
                .block();
    }
}
