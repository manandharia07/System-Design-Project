// TransactionController.java
package com.banking.transaction.controller;

import com.banking.transaction.entity.Transaction;
import com.banking.transaction.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Slf4j
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<Transaction>> getTransactionsByAccount(@PathVariable("accountId") Long accountId) {
        log.info("Fetching transactions for account: {}", accountId);

        List<Transaction> transactions = transactionService.getTransactionsByAccount(accountId);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/transfer/{transferId}")
    public ResponseEntity<List<Transaction>> getTransactionsByTransfer(@PathVariable("transferId") String transferId) {
        log.info("Fetching transactions for transfer: {}", transferId);

        List<Transaction> transactions = transactionService.getTransactionsByTransferId(transferId);
        return ResponseEntity.ok(transactions);
    }
}
