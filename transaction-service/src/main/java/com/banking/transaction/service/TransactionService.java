// TransactionService.java
package com.banking.transaction.service;

import com.banking.common.enums.TransactionStatus;
import com.banking.common.enums.TransactionType;
import com.banking.transaction.entity.Transaction;
import com.banking.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;

    @Transactional
    public void recordDebitApproved(String transferId, Long accountId, BigDecimal amount) {
        Transaction transaction = Transaction.builder()
                .transferId(transferId)
                .accountId(accountId)
                .type(TransactionType.DEBIT)
                .amount(amount)
                .status(TransactionStatus.APPROVED)
                .description("Debit approved for transfer " + transferId)
                .build();

        transactionRepository.save(transaction);
        log.info("Recorded debit transaction for account {} transfer {}", accountId, transferId);
    }

    @Transactional
    public void recordDebitRejected(String transferId, Long accountId, BigDecimal amount, String reason) {
        Transaction transaction = Transaction.builder()
                .transferId(transferId)
                .accountId(accountId)
                .type(TransactionType.DEBIT)
                .amount(amount)
                .status(TransactionStatus.REJECTED)
                .description("Debit rejected: " + reason)
                .build();

        transactionRepository.save(transaction);
        log.info("Recorded rejected debit for account {} transfer {}", accountId, transferId);
    }

    @Transactional
    public void recordCreditApproved(String transferId, Long accountId, BigDecimal amount) {
        Transaction transaction = Transaction.builder()
                .transferId(transferId)
                .accountId(accountId)
                .type(TransactionType.CREDIT)
                .amount(amount)
                .status(TransactionStatus.APPROVED)
                .description("Credit approved for transfer " + transferId)
                .build();

        transactionRepository.save(transaction);
        log.info("Recorded credit transaction for account {} transfer {}", accountId, transferId);
    }

    @Transactional
    public void recordCreditRejected(String transferId, Long accountId, BigDecimal amount, String reason) {
        Transaction transaction = Transaction.builder()
                .transferId(transferId)
                .accountId(accountId)
                .type(TransactionType.CREDIT)
                .amount(amount)
                .status(TransactionStatus.REJECTED)
                .description("Credit rejected: " + reason)
                .build();

        transactionRepository.save(transaction);
        log.info("Recorded rejected credit for account {} transfer {}", accountId, transferId);
    }

    @Transactional
    public void recordRefund(String transferId, Long accountId, BigDecimal amount) {
        Transaction transaction = Transaction.builder()
                .transferId(transferId)
                .accountId(accountId)
                .type(TransactionType.REFUND)
                .amount(amount)
                .status(TransactionStatus.APPROVED)
                .description("Refund processed for failed transfer " + transferId)
                .build();

        transactionRepository.save(transaction);
        log.info("Recorded refund transaction for account {} transfer {}", accountId, transferId);
    }

    @Transactional
    public void recordTransferCompleted(String transferId, Long fromAccountId, Long toAccountId, BigDecimal amount) {
        log.info("Transfer completed: {} from {} to {} amount {}",
                transferId, fromAccountId, toAccountId, amount);
        // Additional logging or notification can be added here
    }

    @Transactional
    public void recordTransferFailed(String transferId, Long fromAccountId, Long toAccountId, BigDecimal amount, String reason) {
        log.info("Transfer failed: {} from {} to {} amount {} - {}",
                transferId, fromAccountId, toAccountId, amount, reason);
        // Additional logging or notification can be added here
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactionsByAccount(Long accountId) {
        return transactionRepository.findByAccountIdOrderByTimestampDesc(accountId);
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactionsByTransferId(String transferId) {
        return transactionRepository.findByTransferIdOrderByTimestampDesc(transferId);
    }
}
