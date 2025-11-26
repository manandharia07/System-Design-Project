// AccountService.java
package com.banking.account.service;

import com.banking.account.entity.Account;
import com.banking.account.repository.AccountRepository;
import com.banking.account.dto.*;
import com.banking.account.util.JwtUtil;
import com.banking.common.events.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private static final String DEBIT_APPROVED_TOPIC = "banking.replies.debit-approved";
    private static final String DEBIT_REJECTED_TOPIC = "banking.replies.debit-rejected";
    private static final String CREDIT_APPROVED_TOPIC = "banking.replies.credit-approved";
    private static final String CREDIT_REJECTED_TOPIC = "banking.replies.credit-rejected";
    private static final String REFUND_APPROVED_TOPIC = "banking.replies.refund-approved";

    @Transactional
    public Account createAccount(String ownerName) {
        Account account = Account.builder()
                .ownerName(ownerName)
                .balance(BigDecimal.ZERO)
                .build();

        Account saved = accountRepository.save(account);
        log.info("Created account: {} for {}", saved.getId(), ownerName);
        return saved;
    }

    @Transactional(readOnly = true)
    public Account getAccount(Long accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found: " + accountId));
    }

    @Transactional(readOnly = true)
    public java.util.List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    @Transactional
    @Retryable(
            retryFor = {ObjectOptimisticLockingFailureException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 100)
    )
    public void processDebitCommand(DebitCommand command) {
        log.info("Processing debit command for account {} amount {}",
                command.getAccountId(), command.getAmount());

        try {
            Account account = accountRepository.findByIdWithLock(command.getAccountId())
                    .orElseThrow(() -> new RuntimeException("Account not found: " + command.getAccountId()));

            // Validate sufficient balance
            if (account.getBalance().compareTo(command.getAmount()) < 0) {
                String detailedError = String.format(
                    "Insufficient balance. Account %d has balance $%s but transfer requires $%s",
                    command.getAccountId(),
                    account.getBalance().toPlainString(),
                    command.getAmount().toPlainString()
                );
                
                log.warn("Insufficient balance for account {}. Required: {}, Available: {}",
                        command.getAccountId(), command.getAmount(), account.getBalance());

                publishDebitRejected(command, detailedError);
                return;
            }

            // Debit the amount
            BigDecimal newBalance = account.getBalance().subtract(command.getAmount());
            account.setBalance(newBalance);
            accountRepository.save(account);

            log.info("Debited {} from account {}. New balance: {}",
                    command.getAmount(), command.getAccountId(), newBalance);

            publishDebitApproved(command, newBalance);

        } catch (Exception e) {
            log.error("Error processing debit command: {}", e.getMessage(), e);
            publishDebitRejected(command, "Error: " + e.getMessage());
        }
    }

    @Transactional
    @Retryable(
            retryFor = {ObjectOptimisticLockingFailureException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 100)
    )
    public void processCreditCommand(CreditCommand command) {
        log.info("Processing credit command for account {} amount {}",
                command.getAccountId(), command.getAmount());

        try {
            Account account = accountRepository.findByIdWithLock(command.getAccountId())
                    .orElseThrow(() -> new RuntimeException("Account not found: " + command.getAccountId()));

            // Credit the amount
            BigDecimal newBalance = account.getBalance().add(command.getAmount());
            account.setBalance(newBalance);
            accountRepository.save(account);

            log.info("Credited {} to account {}. New balance: {}",
                    command.getAmount(), command.getAccountId(), newBalance);

            publishCreditApproved(command, newBalance);

        } catch (Exception e) {
            log.error("Error processing credit command: {}", e.getMessage(), e);
            publishCreditRejected(command, "Error: " + e.getMessage());
        }
    }

    @Transactional
    @Retryable(
            retryFor = {ObjectOptimisticLockingFailureException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 100)
    )
    public void processRefundCommand(RefundCommand command) {
        log.info("Processing refund command for account {} amount {}",
                command.getAccountId(), command.getAmount());

        try {
            Account account = accountRepository.findByIdWithLock(command.getAccountId())
                    .orElseThrow(() -> new RuntimeException("Account not found: " + command.getAccountId()));

            // Refund (credit back) the amount
            BigDecimal newBalance = account.getBalance().add(command.getAmount());
            account.setBalance(newBalance);
            accountRepository.save(account);

            log.info("Refunded {} to account {}. New balance: {}",
                    command.getAmount(), command.getAccountId(), newBalance);

            publishRefundApproved(command, newBalance);

        } catch (Exception e) {
            log.error("Error processing refund command: {}", e.getMessage(), e);
            // Refunds should not fail - critical for saga compensation
        }
    }

    @Transactional
    public void deposit(Long accountId, BigDecimal amount) {
        log.info("Processing deposit for account {} amount {}", accountId, amount);

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found: " + accountId));

        BigDecimal newBalance = account.getBalance().add(amount);
        account.setBalance(newBalance);
        accountRepository.save(account);

        log.info("Deposited {} to account {}. New balance: {}", amount, accountId, newBalance);
    }

    private void publishDebitApproved(DebitCommand command, BigDecimal newBalance) {
        DebitApprovedEvent event = DebitApprovedEvent.builder()
                .transferId(command.getTransferId())
                .accountId(command.getAccountId())
                .amount(command.getAmount())
                .newBalance(newBalance)
                .correlationId(command.getCorrelationId())
                .build();

        kafkaTemplate.send(DEBIT_APPROVED_TOPIC, command.getTransferId(), event);
        log.info("Published debit approved event for transfer: {}", command.getTransferId());
    }

    private void publishDebitRejected(DebitCommand command, String reason) {
        DebitRejectedEvent event = DebitRejectedEvent.builder()
                .transferId(command.getTransferId())
                .accountId(command.getAccountId())
                .amount(command.getAmount())
                .reason(reason)
                .correlationId(command.getCorrelationId())
                .build();

        kafkaTemplate.send(DEBIT_REJECTED_TOPIC, command.getTransferId(), event);
        log.info("Published debit rejected event for transfer: {}", command.getTransferId());
    }

    private void publishCreditApproved(CreditCommand command, BigDecimal newBalance) {
        CreditApprovedEvent event = CreditApprovedEvent.builder()
                .transferId(command.getTransferId())
                .accountId(command.getAccountId())
                .amount(command.getAmount())
                .newBalance(newBalance)
                .correlationId(command.getCorrelationId())
                .build();

        kafkaTemplate.send(CREDIT_APPROVED_TOPIC, command.getTransferId(), event);
        log.info("Published credit approved event for transfer: {}", command.getTransferId());
    }

    private void publishCreditRejected(CreditCommand command, String reason) {
        CreditRejectedEvent event = CreditRejectedEvent.builder()
                .transferId(command.getTransferId())
                .accountId(command.getAccountId())
                .amount(command.getAmount())
                .reason(reason)
                .correlationId(command.getCorrelationId())
                .build();

        kafkaTemplate.send(CREDIT_REJECTED_TOPIC, command.getTransferId(), event);
        log.info("Published credit rejected event for transfer: {}", command.getTransferId());
    }

    private void publishRefundApproved(RefundCommand command, BigDecimal newBalance) {
        RefundApprovedEvent event = RefundApprovedEvent.builder()
                .transferId(command.getTransferId())
                .accountId(command.getAccountId())
                .amount(command.getAmount())
                .newBalance(newBalance)
                .correlationId(command.getCorrelationId())
                .build();

        kafkaTemplate.send(REFUND_APPROVED_TOPIC, command.getTransferId(), event);
        log.info("Published refund approved event for transfer: {}", command.getTransferId());
    }
    
    // Authentication Methods
    
    @Transactional
    public AuthResponse signup(SignupRequest request) {
        log.info("Processing signup for email: {}", request.getEmail());
        
        // Check if email already exists
        if (accountRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Email already registered: " + request.getEmail());
        }
        
        // Validate initial deposit
        if (request.getInitialDeposit() == null || request.getInitialDeposit().compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Initial deposit must be >= 0");
        }
        
        // Create account with hashed password
        Account account = Account.builder()
                .ownerName(request.getOwnerName())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .balance(request.getInitialDeposit())
                .build();
        
        Account saved = accountRepository.save(account);
        log.info("Created account: {} for {}", saved.getId(), request.getEmail());
        
        // Generate JWT token
        String token = jwtUtil.generateToken(saved.getId(), saved.getEmail(), saved.getOwnerName());
        
        return AuthResponse.builder()
                .accountId(saved.getId())
                .ownerName(saved.getOwnerName())
                .email(saved.getEmail())
                .balance(saved.getBalance())
                .token(token)
                .build();
    }
    
    @Transactional
    public AuthResponse login(LoginRequest request) {
        log.info("Processing login for email: {}", request.getEmail());
        
        // Find account by email
        Account account = accountRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password"));
        
        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), account.getPasswordHash())) {
            log.warn("Failed login attempt for email: {}", request.getEmail());
            throw new RuntimeException("Invalid email or password");
        }
        
        // Update last login
        account.setLastLogin(LocalDateTime.now());
        accountRepository.save(account);
        
        log.info("Successful login for account: {}", account.getId());
        
        // Generate JWT token
        String token = jwtUtil.generateToken(account.getId(), account.getEmail(), account.getOwnerName());
        
        return AuthResponse.builder()
                .accountId(account.getId())
                .ownerName(account.getOwnerName())
                .email(account.getEmail())
                .balance(account.getBalance())
                .token(token)
                .build();
    }
}
