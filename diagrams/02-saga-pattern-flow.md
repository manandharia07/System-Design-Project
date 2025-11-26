# Saga Pattern Flow Diagram

This diagram illustrates the complete flow of a money transfer using the Saga orchestration pattern.

```mermaid
sequenceDiagram
    participant UI as Web UI
    participant GW as API Gateway
    participant ORCH as Orchestrator
    participant KAFKA as Kafka
    participant ACC as Account Service
    participant TXN as Transaction Service
    participant DB as Databases
    
    UI->>GW: POST /api/transfers
    GW->>GW: Check Rate Limit
    GW->>ORCH: Forward Request
    
    ORCH->>DB: Create Saga (PENDING)
    ORCH->>KAFKA: Publish DebitCommand
    
    KAFKA->>ACC: Consume DebitCommand
    ACC->>DB: Check Balance
    
    alt Sufficient Balance
        ACC->>DB: Debit Account
        ACC->>KAFKA: Publish DebitApproved
        KAFKA->>ORCH: Consume DebitApproved
        ORCH->>DB: Update Saga (DEBITED)
        ORCH->>KAFKA: Publish CreditCommand
        
        KAFKA->>ACC: Consume CreditCommand
        ACC->>DB: Credit Account
        ACC->>KAFKA: Publish CreditApproved
        KAFKA->>ORCH: Consume CreditApproved
        ORCH->>DB: Update Saga (COMPLETED)
        ORCH->>KAFKA: Publish TransferCompleted
        
        KAFKA->>TXN: Consume TransferCompleted
        TXN->>DB: Record Transaction
        
        ORCH->>UI: Return Success
    else Insufficient Balance
        ACC->>KAFKA: Publish DebitRejected
        KAFKA->>ORCH: Consume DebitRejected
        ORCH->>DB: Update Saga (FAILED)
        ORCH->>KAFKA: Publish TransferFailed
        ORCH->>UI: Return Failure
    end
```

## Saga States

1. **PENDING**: Transfer initiated, waiting for debit
2. **DEBITED**: Source account debited, waiting for credit
3. **COMPLETED**: Both debit and credit successful
4. **FAILED**: Transfer failed (insufficient balance or error)
5. **COMPENSATING**: Refund in progress (if credit fails after debit)

## Kafka Topics Used

### Commands (Orchestrator → Account Service)
- `banking.commands.debit`
- `banking.commands.credit`
- `banking.commands.refund`

### Replies (Account Service → Orchestrator)
- `banking.replies.debit-approved`
- `banking.replies.debit-rejected`
- `banking.replies.credit-approved`
- `banking.replies.credit-rejected`
- `banking.replies.refund-approved`

### Events (Orchestrator → Transaction Service)
- `banking.events.transfer-completed`
- `banking.events.transfer-failed`

## Compensation Logic

If credit fails after successful debit:
1. Orchestrator publishes `RefundCommand`
2. Account Service credits back the source account
3. Saga state updated to `FAILED`
4. `TransferFailed` event published
