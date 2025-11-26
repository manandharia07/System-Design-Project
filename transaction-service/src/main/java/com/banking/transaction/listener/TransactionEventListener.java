// TransactionEventListener.java
package com.banking.transaction.listener;

import com.banking.common.events.*;
import com.banking.transaction.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventListener {

    private final TransactionService transactionService;

    @KafkaListener(topics = "banking.replies.debit-approved", groupId = "transaction-service-group")
    public void handleDebitApproved(DebitApprovedEvent event, Acknowledgment ack) {
        try {
            log.info("Recording debit approved for account {} transfer {}",
                    event.getAccountId(), event.getTransferId());

            transactionService.recordDebitApproved(
                    event.getTransferId(),
                    event.getAccountId(),
                    event.getAmount()
            );
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error recording debit approved: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.replies.debit-rejected", groupId = "transaction-service-group")
    public void handleDebitRejected(DebitRejectedEvent event, Acknowledgment ack) {
        try {
            log.info("Recording debit rejected for account {} transfer {}",
                    event.getAccountId(), event.getTransferId());

            transactionService.recordDebitRejected(
                    event.getTransferId(),
                    event.getAccountId(),
                    event.getAmount(),
                    event.getReason()
            );
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error recording debit rejected: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.replies.credit-approved", groupId = "transaction-service-group")
    public void handleCreditApproved(CreditApprovedEvent event, Acknowledgment ack) {
        try {
            log.info("Recording credit approved for account {} transfer {}",
                    event.getAccountId(), event.getTransferId());

            transactionService.recordCreditApproved(
                    event.getTransferId(),
                    event.getAccountId(),
                    event.getAmount()
            );
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error recording credit approved: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.replies.credit-rejected", groupId = "transaction-service-group")
    public void handleCreditRejected(CreditRejectedEvent event, Acknowledgment ack) {
        try {
            log.info("Recording credit rejected for account {} transfer {}",
                    event.getAccountId(), event.getTransferId());

            transactionService.recordCreditRejected(
                    event.getTransferId(),
                    event.getAccountId(),
                    event.getAmount(),
                    event.getReason()
            );
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error recording credit rejected: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.replies.refund-approved", groupId = "transaction-service-group")
    public void handleRefundApproved(RefundApprovedEvent event, Acknowledgment ack) {
        try {
            log.info("Recording refund for account {} transfer {}",
                    event.getAccountId(), event.getTransferId());

            transactionService.recordRefund(
                    event.getTransferId(),
                    event.getAccountId(),
                    event.getAmount()
            );
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error recording refund: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.events.transfer-completed", groupId = "transaction-service-group")
    public void handleTransferCompleted(TransferCompletedEvent event, Acknowledgment ack) {
        try {
            log.info("Recording transfer completed: {}", event.getTransferId());

            transactionService.recordTransferCompleted(
                    event.getTransferId(),
                    event.getFromAccountId(),
                    event.getToAccountId(),
                    event.getAmount()
            );
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error recording transfer completed: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.events.transfer-failed", groupId = "transaction-service-group")
    public void handleTransferFailed(TransferFailedEvent event, Acknowledgment ack) {
        try {
            log.info("Recording transfer failed: {}", event.getTransferId());

            transactionService.recordTransferFailed(
                    event.getTransferId(),
                    event.getFromAccountId(),
                    event.getToAccountId(),
                    event.getAmount(),
                    event.getReason()
            );
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error recording transfer failed: {}", e.getMessage(), e);
        }
    }
}
