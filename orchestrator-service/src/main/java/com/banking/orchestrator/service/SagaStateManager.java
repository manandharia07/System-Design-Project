// SagaStateManager.java
package com.banking.orchestrator.service;

import com.banking.common.enums.SagaStatus;
import com.banking.orchestrator.entity.TransferSaga;
import com.banking.orchestrator.repository.TransferSagaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class SagaStateManager {

    private final TransferSagaRepository sagaRepository;

    @Transactional
    public TransferSaga createSaga(String transferId, Long fromAccountId, Long toAccountId, BigDecimal amount) {
        TransferSaga saga = TransferSaga.builder()
                .transferId(transferId)
                .fromAccountId(fromAccountId)
                .toAccountId(toAccountId)
                .amount(amount)
                .status(SagaStatus.PENDING)
                .currentStep("Saga initiated")
                .retryCount(0)
                .build();

        return sagaRepository.save(saga);
    }

    @Transactional
    public void updateSagaStatus(String transferId, SagaStatus status, String step) {
        TransferSaga saga = sagaRepository.findByTransferId(transferId)
                .orElseThrow(() -> new RuntimeException("Saga not found: " + transferId));

        saga.setStatus(status);
        saga.setCurrentStep(step);

        if (status == SagaStatus.FAILED || status == SagaStatus.COMPENSATING) {
            saga.setErrorMessage(step);
        }

        sagaRepository.save(saga);
        log.info("Updated saga {} to status {} - {}", transferId, status, step);
    }

    @Transactional(readOnly = true)
    public TransferSaga getSaga(String transferId) {
        return sagaRepository.findByTransferId(transferId)
                .orElseThrow(() -> new RuntimeException("Saga not found: " + transferId));
    }
}
