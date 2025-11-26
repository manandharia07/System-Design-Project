// SagaReplyListener.java
package com.banking.orchestrator.listener;

import com.banking.common.events.*;
import com.banking.orchestrator.service.TransferOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SagaReplyListener {

    private final TransferOrchestrator transferOrchestrator;

    @KafkaListener(topics = "banking.replies.debit-approved", groupId = "orchestrator-service-group")
    public void handleDebitApproved(DebitApprovedEvent event, Acknowledgment ack) {
        try {
            log.info("Received debit approved event for transfer: {}", event.getTransferId());
            transferOrchestrator.handleDebitApproved(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing debit approved event: {}", e.getMessage(), e);
            // Don't acknowledge on error - message will be redelivered
        }
    }

    @KafkaListener(topics = "banking.replies.debit-rejected", groupId = "orchestrator-service-group")
    public void handleDebitRejected(DebitRejectedEvent event, Acknowledgment ack) {
        try {
            log.info("Received debit rejected event for transfer: {}", event.getTransferId());
            transferOrchestrator.handleDebitRejected(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing debit rejected event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.replies.credit-approved", groupId = "orchestrator-service-group")
    public void handleCreditApproved(CreditApprovedEvent event, Acknowledgment ack) {
        try {
            log.info("Received credit approved event for transfer: {}", event.getTransferId());
            transferOrchestrator.handleCreditApproved(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing credit approved event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.replies.credit-rejected", groupId = "orchestrator-service-group")
    public void handleCreditRejected(CreditRejectedEvent event, Acknowledgment ack) {
        try {
            log.info("Received credit rejected event for transfer: {}", event.getTransferId());
            transferOrchestrator.handleCreditRejected(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing credit rejected event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.replies.refund-approved", groupId = "orchestrator-service-group")
    public void handleRefundApproved(RefundApprovedEvent event, Acknowledgment ack) {
        try {
            log.info("Received refund approved event for transfer: {}", event.getTransferId());
            transferOrchestrator.handleRefundApproved(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing refund approved event: {}", e.getMessage(), e);
        }
    }
}
