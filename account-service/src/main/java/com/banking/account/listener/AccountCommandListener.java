// AccountCommandListener.java
package com.banking.account.listener;

import com.banking.account.service.AccountService;
import com.banking.common.events.CreditCommand;
import com.banking.common.events.DebitCommand;
import com.banking.common.events.RefundCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AccountCommandListener {

    private final AccountService accountService;

    @KafkaListener(topics = "banking.commands.debit", groupId = "account-service-group")
    public void handleDebitCommand(DebitCommand command, Acknowledgment ack) {
        try {
            log.info("Received debit command for account {} transfer {}",
                    command.getAccountId(), command.getTransferId());

            accountService.processDebitCommand(command);
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error handling debit command: {}", e.getMessage(), e);
            // In production, send to DLQ after retries
        }
    }

    @KafkaListener(topics = "banking.commands.credit", groupId = "account-service-group")
    public void handleCreditCommand(CreditCommand command, Acknowledgment ack) {
        try {
            log.info("Received credit command for account {} transfer {}",
                    command.getAccountId(), command.getTransferId());

            accountService.processCreditCommand(command);
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error handling credit command: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "banking.commands.refund", groupId = "account-service-group")
    public void handleRefundCommand(RefundCommand command, Acknowledgment ack) {
        try {
            log.info("Received refund command for account {} transfer {}",
                    command.getAccountId(), command.getTransferId());

            accountService.processRefundCommand(command);
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error handling refund command: {}", e.getMessage(), e);
        }
    }
}
