package com.banking.account.controller;

import com.banking.account.entity.Account;
import com.banking.account.service.AccountService;
import com.banking.account.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
@Slf4j
public class AccountController {

    private final AccountService accountService;
    private final JwtUtil jwtUtil;

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@RequestBody CreateAccountRequest request) {
        log.info("Creating account for: {}", request.getOwnerName());

        Account account = accountService.createAccount(request.getOwnerName());

        AccountResponse response = AccountResponse.builder()
                .accountId(account.getId())
                .ownerName(account.getOwnerName())
                .balance(account.getBalance())
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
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
            Account account = accountService.getAccount(id);

            AccountResponse response = AccountResponse.builder()
                    .accountId(account.getId())
                    .ownerName(account.getOwnerName())
                    .balance(account.getBalance())
                    .build();

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.error("Account not found: {}", id);
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/deposit")
    public ResponseEntity<?> deposit(
            @PathVariable("id") Long id,
            @RequestBody Map<String, BigDecimal> request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        log.info("Depositing to account: {}", id);

        // Extract and validate JWT
        Long authenticatedAccountId = extractAccountIdFromToken(authHeader);
        if (authenticatedAccountId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Authentication required");
        }

        // Authorization check: user can only deposit to their own account
        if (!id.equals(authenticatedAccountId)) {
            log.warn("Authorization failed: User {} attempted to deposit to account {}", 
                    authenticatedAccountId, id);
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You can only deposit to your own account");
        }

        BigDecimal amount = request.get("amount");
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest().body("Invalid amount");
        }

        try {
            accountService.deposit(id, amount);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            log.error("Error depositing to account: {}", e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    // New endpoint to list all accounts (debugging)
    @GetMapping
    public ResponseEntity<List<Account>> listAccounts() {
        log.info("Listing all accounts (debug endpoint)");
        List<Account> accounts = accountService.getAllAccounts();
        return ResponseEntity.ok(accounts);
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

    // ✅ DTOs as inner classes
    @lombok.Data
    public static class CreateAccountRequest {
        private String ownerName;
    }

    @lombok.Data
    @lombok.Builder
    public static class AccountResponse {

        private Long accountId;
        private String ownerName;
        private BigDecimal balance;
    }
}
