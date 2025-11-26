// TransferOrchestrator.java
package com.banking.orchestrator.service;

import com.banking.common.enums.SagaStatus;
import com.banking.common.events.*;
import com.banking.orchestrator.dto.TransferRequest;
import com.banking.orchestrator.dto.TransferResponse;
import com.banking.orchestrator.entity.TransferSaga;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransferOrchestrator {

    private final SagaStateManager sagaStateManager;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String DEBIT_COMMAND_TOPIC = "banking.commands.debit";
    private static final String CREDIT_COMMAND_TOPIC = "banking.commands.credit";
    private static final String REFUND_COMMAND_TOPIC = "banking.commands.refund";
    private static final String TRANSFER_COMPLETED_TOPIC = "banking.events.transfer-completed";
    private static final String TRANSFER_FAILED_TOPIC = "banking.events.transfer-failed";

    @Transactional
    public TransferResponse initiateTransfer(TransferRequest request) {
        // Validation
        if (request.getFromAccountId().equals(request.getToAccountId())) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        String transferId = UUID.randomUUID().toString();
        String correlationId = UUID.randomUUID().toString();

        log.info("Initiating transfer saga: {} from account {} to {} amount {}",
                transferId, request.getFromAccountId(), request.getToAccountId(), request.getAmount());

        // Create saga state
        TransferSaga saga = sagaStateManager.createSaga(
                transferId,
                request.getFromAccountId(),
                request.getToAccountId(),
                request.getAmount()
        );

        // Start saga - send debit command
        sendDebitCommand(transferId, request.getFromAccountId(), request.getAmount(), correlationId);
        sagaStateManager.updateSagaStatus(transferId, SagaStatus.DEBIT_PENDING, "Debit command sent");

        return mapToResponse(saga);
    }

    @Transactional
    public void handleDebitApproved(DebitApprovedEvent event) {
        log.info("Debit approved for transfer: {}", event.getTransferId());

        TransferSaga saga = sagaStateManager.getSaga(event.getTransferId());

        if (saga.getStatus() == SagaStatus.DEBIT_PENDING) {
            sagaStateManager.updateSagaStatus(
                    event.getTransferId(),
                    SagaStatus.DEBIT_APPROVED,
                    "Debit approved, proceeding to credit"
            );

            // Send credit command
            sendCreditCommand(
                    event.getTransferId(),
                    saga.getToAccountId(),
                    saga.getAmount(),
                    event.getCorrelationId()
            );

            sagaStateManager.updateSagaStatus(
                    event.getTransferId(),
                    SagaStatus.CREDIT_PENDING,
                    "Credit command sent"
            );
        }
    }

    @Transactional
    public void handleDebitRejected(DebitRejectedEvent event) {
        String errorMessage = "Debit rejected: " + event.getReason();
        
        // Log detailed error information prominently
        log.error("========================================");
        log.error("TRANSFER FAILED - Debit Rejected");
        log.error("Transfer ID: {}", event.getTransferId());
        log.error("Account ID: {}", event.getAccountId());
        log.error("Reason: {}", event.getReason());
        log.error("========================================");

        sagaStateManager.updateSagaStatus(
                event.getTransferId(),
                SagaStatus.FAILED,
                errorMessage
        );

        publishTransferFailed(event.getTransferId(), event.getReason());
    }

    @Transactional
    public void handleCreditApproved(CreditApprovedEvent event) {
        log.info("Credit approved for transfer: {}", event.getTransferId());

        sagaStateManager.updateSagaStatus(
                event.getTransferId(),
                SagaStatus.COMPLETED,
                "Transfer completed successfully"
        );

        publishTransferCompleted(event.getTransferId());
    }

    @Transactional
    public void handleCreditRejected(CreditRejectedEvent event) {
        log.error("Credit rejected for transfer: {} - {}", event.getTransferId(), event.getReason());

        TransferSaga saga = sagaStateManager.getSaga(event.getTransferId());

        // Compensate - refund the debited amount
        sagaStateManager.updateSagaStatus(
                event.getTransferId(),
                SagaStatus.COMPENSATING,
                "Credit failed, initiating refund"
        );

        sendRefundCommand(
                event.getTransferId(),
                saga.getFromAccountId(),
                saga.getAmount(),
                event.getCorrelationId()
        );
    }

    @Transactional
    public void handleRefundApproved(RefundApprovedEvent event) {
        log.info("Refund completed for transfer: {}", event.getTransferId());

        sagaStateManager.updateSagaStatus(
                event.getTransferId(),
                SagaStatus.FAILED,
                "Transfer failed, refund completed"
        );

        publishTransferFailed(event.getTransferId(), "Credit failed, refund completed");
    }

    public TransferResponse getTransferStatus(String transferId) {
        TransferSaga saga = sagaStateManager.getSaga(transferId);
        return mapToResponse(saga);
    }

    private void sendDebitCommand(String transferId, Long accountId, java.math.BigDecimal amount, String correlationId) {
        DebitCommand command = DebitCommand.builder()
                .transferId(transferId)
                .accountId(accountId)
                .amount(amount)
                .correlationId(correlationId)
                .build();

        kafkaTemplate.send(DEBIT_COMMAND_TOPIC, transferId, command);
        log.info("Sent debit command for transfer: {}", transferId);
    }

    private void sendCreditCommand(String transferId, Long accountId, java.math.BigDecimal amount, String correlationId) {
        CreditCommand command = CreditCommand.builder()
                .transferId(transferId)
                .accountId(accountId)
                .amount(amount)
                .correlationId(correlationId)
                .build();

        kafkaTemplate.send(CREDIT_COMMAND_TOPIC, transferId, command);
        log.info("Sent credit command for transfer: {}", transferId);
    }

    private void sendRefundCommand(String transferId, Long accountId, java.math.BigDecimal amount, String correlationId) {
        RefundCommand command = RefundCommand.builder()
                .transferId(transferId)
                .accountId(accountId)
                .amount(amount)
                .correlationId(correlationId)
                .build();

        kafkaTemplate.send(REFUND_COMMAND_TOPIC, transferId, command);
        log.info("Sent refund command for transfer: {}", transferId);
    }

    private void publishTransferCompleted(String transferId) {
        TransferSaga saga = sagaStateManager.getSaga(transferId);

        TransferCompletedEvent event = TransferCompletedEvent.builder()
                .transferId(transferId)
                .fromAccountId(saga.getFromAccountId())
                .toAccountId(saga.getToAccountId())
                .amount(saga.getAmount())
                .correlationId(UUID.randomUUID().toString())
                .build();

        kafkaTemplate.send(TRANSFER_COMPLETED_TOPIC, transferId, event);
        log.info("Published transfer completed event for: {}", transferId);
    }

    private void publishTransferFailed(String transferId, String reason) {
        TransferSaga saga = sagaStateManager.getSaga(transferId);

        TransferFailedEvent event = TransferFailedEvent.builder()
                .transferId(transferId)
                .fromAccountId(saga.getFromAccountId())
                .toAccountId(saga.getToAccountId())
                .amount(saga.getAmount())
                .reason(reason)
                .correlationId(UUID.randomUUID().toString())
                .build();

        kafkaTemplate.send(TRANSFER_FAILED_TOPIC, transferId, event);
        log.info("Published transfer failed event for: {}", transferId);
    }

    private TransferResponse mapToResponse(TransferSaga saga) {
        return TransferResponse.builder()
                .transferId(saga.getTransferId())
                .fromAccountId(saga.getFromAccountId())
                .toAccountId(saga.getToAccountId())
                .amount(saga.getAmount())
                .status(saga.getStatus())
                .errorMessage(saga.getErrorMessage())
                .createdAt(saga.getCreatedAt())
                .build();
    }
}
