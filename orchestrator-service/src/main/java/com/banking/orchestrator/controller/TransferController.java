// TransferController.java
package com.banking.orchestrator.controller;

import com.banking.orchestrator.dto.DepositRequest;
import com.banking.orchestrator.dto.TransferRequest;
import com.banking.orchestrator.dto.TransferResponse;
import com.banking.orchestrator.service.AccountServiceClient;
import com.banking.orchestrator.service.TransferOrchestrator;
import com.banking.orchestrator.util.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class TransferController {

    private final TransferOrchestrator transferOrchestrator;
    private final AccountServiceClient accountServiceClient;
    private final JwtUtil jwtUtil; // JWT utility injected

    @PostMapping("/transfers")
    public ResponseEntity<?> createTransfer(
            @Valid @RequestBody TransferRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        log.info("Received transfer request from {} to {} amount {}",
                request.getFromAccountId(), request.getToAccountId(), request.getAmount());

        // JWT validation
        Long authenticatedAccountId = extractAccountIdFromToken(authHeader);
        if (authenticatedAccountId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
        }
        // Authorization: can only transfer FROM own account
        if (!request.getFromAccountId().equals(authenticatedAccountId)) {
            log.warn("Authorization failed: User {} attempted to transfer from account {}",
                    authenticatedAccountId, request.getFromAccountId());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You can only transfer from your own account");
        }

        try {
            TransferResponse response = transferOrchestrator.initiateTransfer(request);
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
        } catch (IllegalArgumentException e) {
            log.error("Invalid transfer request: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error processing transfer: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process transfer", e);
        }
    }

    @GetMapping("/transfers/{transferId}")
    public ResponseEntity<TransferResponse> getTransfer(@PathVariable("transferId") String transferId) {
        log.info("Fetching transfer status: {}", transferId);

        try {
            TransferResponse response = transferOrchestrator.getTransferStatus(transferId);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.error("Transfer not found: {}", transferId);
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/deposits")
public ResponseEntity<?> deposit(@Valid @RequestBody DepositRequest request,
                                 @RequestHeader(value = "Authorization", required = false) String authHeader) {
    log.info("Received deposit request for account {} amount {}",
            request.getAccountId(), request.getAmount());
    // JWT validation
    Long authenticatedAccountId = extractAccountIdFromToken(authHeader);
    if (authenticatedAccountId == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
    }
    // Authorization: can only deposit to own account
    if (!request.getAccountId().equals(authenticatedAccountId)) {
        log.warn("Authorization failed: User {} attempted to deposit to account {}",
                authenticatedAccountId, request.getAccountId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You can only deposit to your own account");
    }
    try {
        accountServiceClient.deposit(request.getAccountId(), request.getAmount(), authHeader);
        return ResponseEntity.ok().build();
    } catch (org.springframework.web.reactive.function.client.WebClientResponseException e) {
        // Propagate exact status and body from downstream service
        log.error("Deposit downstream error: {}", e.getMessage());
        return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
    } catch (Exception e) {
        log.error("Unexpected error processing deposit: {}", e.getMessage(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error");
    }
}

    /**
     * Helper method to extract account ID from JWT token
     */
    private Long extractAccountIdFromToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        try {
            String token = authHeader.substring(7);
            return jwtUtil.extractAccountId(token);
        } catch (Exception e) {
            log.error("Error extracting account ID from token: {}", e.getMessage());
            return null;
        }
    }
}
