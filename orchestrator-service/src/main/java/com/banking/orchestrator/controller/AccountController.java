// AccountController.java
package com.banking.orchestrator.controller;

import com.banking.orchestrator.dto.AccountResponse;
import com.banking.orchestrator.dto.CreateAccountRequest;
import com.banking.orchestrator.service.AccountServiceClient;
import com.banking.orchestrator.util.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Slf4j
public class AccountController {

    private final AccountServiceClient accountServiceClient;
    private final JwtUtil jwtUtil;

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        log.info("Creating account for: {}", request.getOwnerName());

        try {
            AccountResponse response = accountServiceClient.createAccount(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            log.error("Error creating account: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to create account", e);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getAccount(
            @PathVariable("id") Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        log.info("Fetching account: {}", id);

        // Extract and validate JWT
        Long authenticatedAccountId = extractAccountIdFromToken(authHeader);
        if (authenticatedAccountId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Authentication required");
        }

        // Authorization check: user can only access their own account
        if (!id.equals(authenticatedAccountId)) {
            log.warn("Authorization failed: User {} attempted to access account {}", 
                    authenticatedAccountId, id);
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only access your own account");
        }

        try {
            // Forward auth header to downstream service (optional but safe)
            AccountResponse response = accountServiceClient.getAccount(id, authHeader);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Account not found: {}", id);
            return ResponseEntity.notFound().build();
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
            String token = authHeader.substring(7); // Remove "Bearer " prefix
            return jwtUtil.extractAccountId(token);
        } catch (Exception e) {
            log.error("Error extracting account ID from token: {}", e.getMessage());
            return null;
        }
    }
}
