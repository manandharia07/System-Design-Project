# Mini-bank using Saga Orchestration System

A production-ready Banking System demonstrating **Saga Orchestration Pattern** with Apache Kafka for distributed transactions.

## Architecture Overview

This project implements a microservices-based banking system with centralized saga orchestration for money transfers:

- **Orchestrator Service**: Central coordinator for transfer sagas
- **Account Service**: Manages account balances with optimistic locking
- **Transaction Service**: Immutable transaction log
- **API Gateway**: Single entry point with Spring Cloud Gateway
- **Common Module**: Shared event models and enums

## Technology Stack

- Java 17
- Spring Boot 3.2+
- Spring Cloud 2023+
- Spring Kafka
- Spring Data JPA + Hibernate
- PostgreSQL (separate databases per service)
- Apache Kafka + Zookeeper
- Docker & Docker Compose
- Lombok
- Maven (multi-module)

## Saga Orchestration Flow

### Money Transfer Saga Steps:
1. **Debit Phase**: Orchestrator sends `DebitCommand` to Account Service
2. **Credit Phase**: On success, sends `CreditCommand` to Account Service
3. **Complete**: On success, sends `TransferCompletedEvent`
4. **Compensation**: On any failure, triggers `RefundCommand` to rollback

### Kafka Topics:
- **Commands**: `banking.commands.{debit,credit,refund}`
- **Replies**: `banking.replies.{debit,credit,refund}-{approved,rejected}`
- **Events**: `banking.events.transfer-{completed,failed}`

## Prerequisites

- Docker & Docker Compose
- Java 17 JDK
- Maven 3.8+
- 8GB+ RAM (for all services)

## Quick Start

### 1. Build the Project

```bash
mvn clean install

$env:JAVA_HOME="D:\Software\java"
>> mvn clean install
```

### 2. Start All Services

```bash
docker-compose up --build
```

Wait for all services to start (approximately 2-3 minutes). Check logs:

```bash
docker-compose logs -f orchestrator-service
```

### 3. Verify Services

```bash
# Check all services are running
docker-compose ps

# Expected output: All services should be "Up"
```

## API Testing

### Base URLs:
- **API Gateway**: http://localhost:8085
- **Orchestrator Service**: http://localhost:8080
- **Account Service**: http://localhost:8081
- **Transaction Service**: http://localhost:8082

### Test Scenarios

#### 1. Create Accounts

```bash
# Create Account 1
curl -X POST http://localhost:8085/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"ownerName": "Rahul Sharma"}'

# Response: {"accountId": 1, "ownerName": "Rahul Sharma", "balance": 0.0}

# Create Account 2
curl -X POST http://localhost:8085/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"ownerName": "Priya Patel"}'

# Response: {"accountId": 2, "ownerName": "Priya Patel", "balance": 0.0}
```

#### 2. Deposit Money

```bash
# Deposit 5000 to Account 1
curl -X POST http://localhost:8085/api/deposits \
  -H "Content-Type: application/json" \
  -d '{"accountId": 1, "amount": 5000.00}'

# Deposit 3000 to Account 2
curl -X POST http://localhost:8085/api/deposits \
  -H "Content-Type: application/json" \
  -d '{"accountId": 2, "amount": 3000.00}'
```

#### 3. Successful Transfer

```bash
# Transfer 500 from Account 1 to Account 2
curl -X POST http://localhost:8085/api/transfers \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountId": 1,
    "toAccountId": 2,
    "amount": 500.00
  }'

# Response: 
# {
#   "transferId": "uuid",
#   "fromAccountId": 1,
#   "toAccountId": 2,
#   "amount": 500.0,
#   "status": "PENDING"
# }
```

#### 4. Check Transfer Status

```bash
# Get transfer status (replace {transferId} with actual ID)
curl http://localhost:8085/api/transfers/{transferId}

# Response: {"status": "COMPLETED", ...}
```

#### 5. Failed Transfer (Insufficient Balance)

```bash
# Try to transfer 10000 from Account 1 (should fail)
curl -X POST http://localhost:8085/api/transfers \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountId": 1,
    "toAccountId": 2,
    "amount": 10000.00
  }'

# The saga will automatically handle failure and rollback
```

#### 6. View Account Details

```bash
# Check Account 1 balance
curl http://localhost:8085/api/accounts/1

# Response: {"accountId": 1, "ownerName": "Rahul Sharma", "balance": 4500.0}

# Check Account 2 balance
curl http://localhost:8085/api/accounts/2

# Response: {"accountId": 2, "ownerName": "Priya Patel", "balance": 3500.0}
```

#### 7. View Transaction History

```bash
# Get all transactions for Account 1
curl http://localhost:8085/api/transactions/account/1

# Response: List of all debits, credits, and refunds
```

## Saga Orchestration Details

### State Machine (TransferSaga Entity)

States:
- `PENDING`: Saga initiated
- `DEBIT_PENDING`: Waiting for debit approval
- `DEBIT_APPROVED`: Debit successful, proceeding to credit
- `CREDIT_PENDING`: Waiting for credit approval
- `COMPLETED`: Transfer successful
- `COMPENSATING`: Rolling back due to failure
- `FAILED`: Saga failed after compensation

### Compensation Logic

If any step fails:
1. Orchestrator detects failure (e.g., `DebitRejectedEvent`)
2. Triggers compensating transaction (`RefundCommand`)
3. Account Service processes refund
4. Saga marked as `FAILED`

## Monitoring & Debugging

### View Logs

```bash
# All services
docker-compose logs -f

# Specific service
docker-compose logs -f orchestrator-service
docker-compose logs -f account-service
docker-compose logs -f kafka
```

### Access Kafka Topics

```bash
# Enter Kafka container
docker exec -it kafka bash

# List topics
kafka-topics --list --bootstrap-server localhost:29092

# Consume messages from a topic
kafka-console-consumer --bootstrap-server localhost:29092 \
  --topic banking.commands.debit \
  --from-beginning
```

### Access PostgreSQL

```bash
# Orchestrator DB
docker exec -it postgres-orchestrator psql -U postgres -d orchestrator_db

# Account DB
docker exec -it postgres-account psql -U postgres -d account_db

# Transaction DB
docker exec -it postgres-transaction psql -U postgres -d transaction_db

# Query saga state
SELECT * FROM transfer_saga ORDER BY created_at DESC;

# Query accounts
SELECT * FROM account;

# Query transactions
SELECT * FROM transaction ORDER BY timestamp DESC;
```

## Advanced Testing Scenarios

### Concurrent Transfers

```bash
# Terminal 1
curl -X POST http://localhost:8085/api/transfers \
  -H "Content-Type: application/json" \
  -d '{"fromAccountId": 1, "toAccountId": 2, "amount": 100.00}'

# Terminal 2 (immediately)
curl -X POST http://localhost:8085/api/transfers \
  -H "Content-Type: application/json" \
  -d '{"fromAccountId": 1, "toAccountId": 2, "amount": 200.00}'

# Both should succeed due to optimistic locking
```

### Edge Cases

```bash
# Same account transfer (should fail validation)
curl -X POST http://localhost:8085/api/transfers \
  -H "Content-Type: application/json" \
  -d '{"fromAccountId": 1, "toAccountId": 1, "amount": 100.00}'

# Negative amount (should fail validation)
curl -X POST http://localhost:8085/api/transfers \
  -H "Content-Type: application/json" \
  -d '{"fromAccountId": 1, "toAccountId": 2, "amount": -100.00}'

# Zero amount (should fail validation)
curl -X POST http://localhost:8085/api/transfers \
  -H "Content-Type: application/json" \
  -d '{"fromAccountId": 1, "toAccountId": 2, "amount": 0.00}'
```

## Stopping Services

```bash
# Stop all services
docker-compose down

# Stop and remove volumes (clean slate)
docker-compose down -v
```

## Project Structure

```
banking-saga-orchestration/
├── common/                    # Shared events and enums
├── orchestrator-service/      # Saga orchestrator (port 8080)
├── account-service/           # Account management (port 8081)
├── transaction-service/       # Transaction log (port 8082)
├── api-gateway/              # API Gateway (port 8085)
├── docker-compose.yml        # Complete infrastructure setup
└── pom.xml                   # Root Maven configuration
```

## Key Features

✅ **Saga Orchestration**: Centralized coordinator with state machine  
✅ **Eventual Consistency**: Async messaging with Kafka  
✅ **Compensation**: Automatic rollback on failures  
✅ **Optimistic Locking**: Prevents concurrent update conflicts  
✅ **Idempotency**: Safe to retry operations  
✅ **Dead Letter Queues**: Configured for failed messages  
✅ **Transactional Outbox**: Ensures message delivery  
✅ **API Gateway**: Single entry point for all APIs  
✅ **Health Checks**: Spring Boot Actuator endpoints  
✅ **Immutable Audit Log**: Complete transaction history  

## Production Considerations

- **Circuit Breakers**: Add Resilience4j for service-to-service calls
- **Distributed Tracing**: Add Sleuth/Zipkin for request tracing
- **Rate Limiting**: Add rate limiting at API Gateway
- **Authentication**: Add OAuth2/JWT for security
- **Monitoring**: Add Prometheus + Grafana for metrics
- **Kafka Partitioning**: Partition by accountId for ordering
- **Database Indexing**: Add indexes on frequently queried columns
- **Connection Pooling**: Configure HikariCP properly

## Troubleshooting

### Services won't start
```bash
# Check Docker resources
docker system df

# Clean up
docker system prune -a
docker volume prune
```

### Kafka connection issues
```bash
# Restart Kafka
docker-compose restart kafka zookeeper
```

### Database connection issues
```bash
# Restart specific database
docker-compose restart postgres-account
```

## License

MIT License - Free for educational and commercial use

## Author

Created for MTech System Design Project  
Demonstrates enterprise-grade microservices patterns with saga orchestration
