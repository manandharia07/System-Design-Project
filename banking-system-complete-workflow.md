# Banking System - Complete Workflow & Architecture Documentation

## 🏗️ System Architecture Overview

Your banking system is a **microservices-based architecture** implementing the **Saga Orchestration Pattern** for distributed transactions. It consists of 4 main services, 3 PostgreSQL databases, Apache Kafka for event-driven communication, Redis for rate limiting, and a modern web UI.

---

## 📊 Architecture Diagram

```mermaid
graph TB
    subgraph "Client Layer"
        UI[Demo UI<br/>Port 3000]
    end
    
    subgraph "API Layer"
        GW[API Gateway<br/>Port 8085<br/>JWT Auth + Rate Limiting]
    end
    
    subgraph "Service Layer"
        ORCH[Orchestrator Service<br/>Port 8080<br/>Saga Coordinator]
        ACC[Account Service<br/>Port 8081<br/>Balance Management]
        TXN[Transaction Service<br/>Port 8082<br/>Audit Log]
    end
    
    subgraph "Data Layer"
        DB1[(PostgreSQL<br/>orchestrator_db<br/>Port 5432)]
        DB2[(PostgreSQL<br/>account_db<br/>Port 5433)]
        DB3[(PostgreSQL<br/>transaction_db<br/>Port 5434)]
        REDIS[(Redis<br/>Port 6379)]
    end
    
    subgraph "Messaging Layer"
        KAFKA[Apache Kafka<br/>Port 9092]
        ZK[Zookeeper<br/>Port 2181]
    end
    
    UI -->|HTTP| GW
    GW -->|Route| ORCH
    GW -->|Route| ACC
    GW -->|Route| TXN
    GW -.->|Rate Limit| REDIS
    
    ORCH -->|REST| ACC
    ORCH <-->|Events| KAFKA
    ACC <-->|Events| KAFKA
    TXN <-->|Events| KAFKA
    
    ORCH -->|JPA| DB1
    ACC -->|JPA| DB2
    TXN -->|JPA| DB3
    
    KAFKA -->|Depends| ZK
```

---

## 🎯 Service Details

### 1️⃣ API Gateway (Port 8085)

**Purpose**: Single entry point for all client requests

**Key Features**:
- JWT Authentication (optional for demo)
- Rate Limiting (Redis-based)
- Request Routing
- CORS Handling

**Technology**: Spring Cloud Gateway

**Workflow**:
1. Receives all HTTP requests from frontend
2. Validates JWT token (if present)
3. Extracts user info and adds to headers (`X-User-Email`, `X-User-Account-Id`)
4. Routes to appropriate microservice
5. Returns response to client

**Routes**:
- `/api/auth/*` → Account Service (no JWT required)
- `/api/accounts/*` → Orchestrator Service
- `/api/deposits/*` → Orchestrator Service
- `/api/transfers/*` → Orchestrator Service
- `/api/transactions/*` → Transaction Service

---

### 2️⃣ Account Service (Port 8081)

**Purpose**: Manages user accounts, authentication, and balance operations

**Database**: `account_db` (Port 5433)

**Key Components**:
- **AuthController**: Handles signup/login
- **AccountController**: Account CRUD operations
- **AccountService**: Business logic
- **AccountCommandListener**: Kafka command consumer
- **JwtUtil**: JWT token generation/validation

**Database Schema** (`account` table):
```sql
CREATE TABLE account (
    id BIGSERIAL PRIMARY KEY,
    owner_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    balance NUMERIC(19, 2) NOT NULL,
    version BIGINT,              -- Optimistic locking
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    last_login TIMESTAMP
);
```

**Kafka Topics (Consumer)**:
- `banking.commands.debit` → Process debit requests
- `banking.commands.credit` → Process credit requests
- `banking.commands.refund` → Process refund (compensation)

**Kafka Topics (Producer)**:
- `banking.replies.debit-approved`
- `banking.replies.debit-rejected`
- `banking.replies.credit-approved`
- `banking.replies.credit-rejected`
- `banking.replies.refund-approved`

**Key Workflows**:

#### Authentication Flow:
1. **Signup**: Create account → Hash password → Store in DB → Generate JWT → Return token
2. **Login**: Verify email → Check password → Update last_login → Generate JWT → Return token

#### Command Processing:
1. **Debit Command**: 
   - Lock account (optimistic locking)
   - Check sufficient balance
   - If yes: Deduct amount → Publish `DebitApprovedEvent`
   - If no: Publish `DebitRejectedEvent` with reason
   
2. **Credit Command**:
   - Lock account
   - Add amount to balance
   - Publish `CreditApprovedEvent`
   
3. **Refund Command** (Compensation):
   - Lock account
   - Add refund amount back
   - Publish `RefundApprovedEvent`

**Optimistic Locking**: Uses `@Version` field to prevent concurrent update conflicts. Retries up to 3 times with 100ms backoff.

---

### 3️⃣ Orchestrator Service (Port 8080)

**Purpose**: Central coordinator for money transfer sagas

**Database**: `orchestrator_db` (Port 5432)

**Key Components**:
- **TransferController**: REST API for transfers
- **AccountController**: Proxies to Account Service
- **TransferOrchestrator**: Saga orchestration logic
- **SagaStateManager**: Manages saga state persistence
- **SagaReplyListener**: Kafka reply consumer
- **AccountServiceClient**: HTTP client for Account Service

**Database Schema** (`transfer_saga` table):
```sql
CREATE TABLE transfer_saga (
    transfer_id VARCHAR(255) PRIMARY KEY,
    from_account_id BIGINT NOT NULL,
    to_account_id BIGINT NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    status VARCHAR(50) NOT NULL,  -- Saga state
    error_message TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
```

**Saga States**:
1. `PENDING` - Initial state
2. `DEBIT_PENDING` - Waiting for debit approval
3. `DEBIT_APPROVED` - Debit successful
4. `CREDIT_PENDING` - Waiting for credit approval
5. `COMPLETED` - Transfer successful ✅
6. `COMPENSATING` - Rolling back
7. `FAILED` - Transfer failed ❌

**Kafka Topics (Producer)**:
- `banking.commands.debit`
- `banking.commands.credit`
- `banking.commands.refund`
- `banking.events.transfer-completed`
- `banking.events.transfer-failed`

**Kafka Topics (Consumer)**:
- `banking.replies.debit-approved`
- `banking.replies.debit-rejected`
- `banking.replies.credit-approved`
- `banking.replies.credit-rejected`
- `banking.replies.refund-approved`

---

### 4️⃣ Transaction Service (Port 8082)

**Purpose**: Immutable audit log for all transactions

**Database**: `transaction_db` (Port 5434)

**Key Components**:
- **TransactionController**: Query transaction history
- **TransactionService**: Record transactions
- **TransactionEventListener**: Kafka event consumer

**Database Schema** (`transaction` table):
```sql
CREATE TABLE transaction (
    id BIGSERIAL PRIMARY KEY,
    transfer_id VARCHAR(255) NOT NULL,
    account_id BIGINT NOT NULL,
    type VARCHAR(50) NOT NULL,      -- DEBIT, CREDIT, REFUND
    amount NUMERIC(19, 2) NOT NULL,
    status VARCHAR(50) NOT NULL,    -- APPROVED, REJECTED
    description TEXT,
    timestamp TIMESTAMP NOT NULL
);
```

**Kafka Topics (Consumer)**:
- `banking.replies.debit-approved`
- `banking.replies.debit-rejected`
- `banking.replies.credit-approved`
- `banking.replies.credit-rejected`
- `banking.replies.refund-approved`
- `banking.events.transfer-completed`
- `banking.events.transfer-failed`

**Key Feature**: All records are **immutable** - never updated or deleted, only inserted.

---

## 🔄 Complete Transfer Saga Workflow

### Successful Transfer Flow

```mermaid
sequenceDiagram
    participant UI as Frontend
    participant GW as API Gateway
    participant ORCH as Orchestrator
    participant KAFKA as Kafka
    participant ACC as Account Service
    participant TXN as Transaction Service
    participant DB as Databases

    UI->>GW: POST /api/transfers<br/>{from: 1, to: 2, amount: 500}
    GW->>ORCH: Route request
    
    ORCH->>DB: Create Saga (PENDING)
    ORCH->>KAFKA: Publish DebitCommand
    ORCH->>DB: Update Saga (DEBIT_PENDING)
    ORCH->>UI: Return {transferId, status: PENDING}
    
    KAFKA->>ACC: DebitCommand
    ACC->>DB: Lock Account 1
    ACC->>DB: Check balance >= 500
    ACC->>DB: Debit 500 from Account 1
    ACC->>KAFKA: Publish DebitApprovedEvent
    ACC->>DB: Unlock Account 1
    
    KAFKA->>TXN: DebitApprovedEvent
    TXN->>DB: Record DEBIT transaction
    
    KAFKA->>ORCH: DebitApprovedEvent
    ORCH->>DB: Update Saga (DEBIT_APPROVED)
    ORCH->>KAFKA: Publish CreditCommand
    ORCH->>DB: Update Saga (CREDIT_PENDING)
    
    KAFKA->>ACC: CreditCommand
    ACC->>DB: Lock Account 2
    ACC->>DB: Credit 500 to Account 2
    ACC->>KAFKA: Publish CreditApprovedEvent
    ACC->>DB: Unlock Account 2
    
    KAFKA->>TXN: CreditApprovedEvent
    TXN->>DB: Record CREDIT transaction
    
    KAFKA->>ORCH: CreditApprovedEvent
    ORCH->>DB: Update Saga (COMPLETED)
    ORCH->>KAFKA: Publish TransferCompletedEvent
    
    KAFKA->>TXN: TransferCompletedEvent
    TXN->>DB: Log completion
```

### Failed Transfer Flow (Insufficient Balance)

```mermaid
sequenceDiagram
    participant UI as Frontend
    participant GW as API Gateway
    participant ORCH as Orchestrator
    participant KAFKA as Kafka
    participant ACC as Account Service
    participant TXN as Transaction Service
    participant DB as Databases

    UI->>GW: POST /api/transfers<br/>{from: 1, to: 2, amount: 10000}
    GW->>ORCH: Route request
    
    ORCH->>DB: Create Saga (PENDING)
    ORCH->>KAFKA: Publish DebitCommand
    ORCH->>DB: Update Saga (DEBIT_PENDING)
    ORCH->>UI: Return {transferId, status: PENDING}
    
    KAFKA->>ACC: DebitCommand
    ACC->>DB: Lock Account 1
    ACC->>DB: Check balance < 10000 ❌
    ACC->>KAFKA: Publish DebitRejectedEvent<br/>(Insufficient balance)
    ACC->>DB: Unlock Account 1
    
    KAFKA->>TXN: DebitRejectedEvent
    TXN->>DB: Record REJECTED DEBIT
    
    KAFKA->>ORCH: DebitRejectedEvent
    ORCH->>DB: Update Saga (FAILED)
    ORCH->>KAFKA: Publish TransferFailedEvent
    
    KAFKA->>TXN: TransferFailedEvent
    TXN->>DB: Log failure
```

### Compensation Flow (Credit Fails)

```mermaid
sequenceDiagram
    participant ORCH as Orchestrator
    participant KAFKA as Kafka
    participant ACC as Account Service
    participant DB as Databases

    Note over ORCH: Debit succeeded,<br/>but credit failed
    
    KAFKA->>ORCH: CreditRejectedEvent
    ORCH->>DB: Update Saga (COMPENSATING)
    ORCH->>KAFKA: Publish RefundCommand
    
    KAFKA->>ACC: RefundCommand
    ACC->>DB: Lock Account 1
    ACC->>DB: Refund amount to Account 1
    ACC->>KAFKA: Publish RefundApprovedEvent
    ACC->>DB: Unlock Account 1
    
    KAFKA->>ORCH: RefundApprovedEvent
    ORCH->>DB: Update Saga (FAILED)
    ORCH->>KAFKA: Publish TransferFailedEvent
```

---

## 🔐 Authentication Workflow

```mermaid
sequenceDiagram
    participant UI as Frontend
    participant GW as API Gateway
    participant ACC as Account Service
    participant DB as account_db

    rect rgb(200, 220, 240)
        Note over UI,DB: Signup Flow
        UI->>GW: POST /api/auth/signup<br/>{name, email, password, deposit}
        GW->>ACC: Route (no JWT check)
        ACC->>DB: Check email exists?
        ACC->>DB: Hash password (BCrypt)
        ACC->>DB: INSERT account
        ACC->>ACC: Generate JWT token
        ACC->>UI: Return {accountId, token, balance}
        UI->>UI: Store JWT in localStorage
    end
    
    rect rgb(220, 240, 200)
        Note over UI,DB: Login Flow
        UI->>GW: POST /api/auth/login<br/>{email, password}
        GW->>ACC: Route (no JWT check)
        ACC->>DB: Find account by email
        ACC->>ACC: Verify password (BCrypt)
        ACC->>DB: Update last_login
        ACC->>ACC: Generate JWT token
        ACC->>UI: Return {accountId, token, balance}
        UI->>UI: Store JWT in localStorage
    end
    
    rect rgb(240, 220, 200)
        Note over UI,DB: Authenticated Request
        UI->>GW: GET /api/accounts/1<br/>Header: Authorization: Bearer {token}
        GW->>GW: Validate JWT
        GW->>GW: Extract accountId, email
        GW->>ACC: Add headers:<br/>X-User-Email<br/>X-User-Account-Id
        ACC->>DB: Query account
        ACC->>UI: Return account data
    end
```

---

## 📡 Kafka Topics & Events

### Command Topics (Orchestrator → Account Service)
| Topic | Purpose | Payload |
|-------|---------|---------|
| `banking.commands.debit` | Request to debit account | `{transferId, accountId, amount, correlationId}` |
| `banking.commands.credit` | Request to credit account | `{transferId, accountId, amount, correlationId}` |
| `banking.commands.refund` | Compensation refund | `{transferId, accountId, amount, correlationId}` |

### Reply Topics (Account Service → Orchestrator)
| Topic | Purpose | Payload |
|-------|---------|---------|
| `banking.replies.debit-approved` | Debit successful | `{transferId, accountId, amount, newBalance, correlationId}` |
| `banking.replies.debit-rejected` | Debit failed | `{transferId, accountId, amount, reason, correlationId}` |
| `banking.replies.credit-approved` | Credit successful | `{transferId, accountId, amount, newBalance, correlationId}` |
| `banking.replies.credit-rejected` | Credit failed | `{transferId, accountId, amount, reason, correlationId}` |
| `banking.replies.refund-approved` | Refund successful | `{transferId, accountId, amount, newBalance, correlationId}` |

### Event Topics (Orchestrator → Transaction Service)
| Topic | Purpose | Payload |
|-------|---------|---------|
| `banking.events.transfer-completed` | Transfer succeeded | `{transferId, fromAccountId, toAccountId, amount, correlationId}` |
| `banking.events.transfer-failed` | Transfer failed | `{transferId, fromAccountId, toAccountId, amount, reason, correlationId}` |

---

## 🗄️ Database Schemas

### orchestrator_db (Port 5432)
```sql
-- Saga state tracking
CREATE TABLE transfer_saga (
    transfer_id VARCHAR(255) PRIMARY KEY,
    from_account_id BIGINT NOT NULL,
    to_account_id BIGINT NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    status VARCHAR(50) NOT NULL,
    error_message TEXT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_saga_status ON transfer_saga(status);
CREATE INDEX idx_saga_created ON transfer_saga(created_at);
```

### account_db (Port 5433)
```sql
-- User accounts with optimistic locking
CREATE TABLE account (
    id BIGSERIAL PRIMARY KEY,
    owner_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    balance NUMERIC(19, 2) NOT NULL,
    version BIGINT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    last_login TIMESTAMP
);

CREATE INDEX idx_account_email ON account(email);
```

### transaction_db (Port 5434)
```sql
-- Immutable audit log
CREATE TABLE transaction (
    id BIGSERIAL PRIMARY KEY,
    transfer_id VARCHAR(255) NOT NULL,
    account_id BIGINT NOT NULL,
    type VARCHAR(50) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    status VARCHAR(50) NOT NULL,
    description TEXT,
    timestamp TIMESTAMP NOT NULL
);

CREATE INDEX idx_txn_account ON transaction(account_id);
CREATE INDEX idx_txn_transfer ON transaction(transfer_id);
CREATE INDEX idx_txn_timestamp ON transaction(timestamp);
```

---

## 🚀 Running the System

### Start All Services (Docker)
```bash
cd "d:\Mtech Nirma University\System Design\Project\calude"
docker-compose up -d
```

### Start Frontend
```bash
cd "d:\Mtech Nirma University\System Design\Project\calude\demo-ui"
python -m http.server 3000
```

### Access Points
- **Frontend**: http://localhost:3000/login.html
- **API Gateway**: http://localhost:8085
- **Orchestrator**: http://localhost:8080
- **Account Service**: http://localhost:8081
- **Transaction Service**: http://localhost:8082

### Database Connections
- **orchestrator_db**: `localhost:5432` (user: postgres, pass: postgres)
- **account_db**: `localhost:5433` (user: postgres, pass: postgres)
- **transaction_db**: `localhost:5434` (user: postgres, pass: postgres)

---

## 🔍 Key Design Patterns

### 1. Saga Orchestration Pattern
- **Centralized coordinator** (Orchestrator Service)
- **State machine** for saga lifecycle
- **Compensation logic** for rollback
- **Event-driven** communication

### 2. Event Sourcing (Partial)
- Transaction Service maintains **immutable audit log**
- All events are recorded for traceability

### 3. Optimistic Locking
- Account Service uses `@Version` field
- Prevents lost updates in concurrent scenarios
- Automatic retry with exponential backoff

### 4. CQRS (Partial)
- **Commands**: Debit, Credit, Refund
- **Queries**: Get account, Get transactions
- Separate read/write concerns

### 5. API Gateway Pattern
- Single entry point
- Authentication/Authorization
- Rate limiting
- Request routing

---

## 🛡️ Resilience Features

### Retry Mechanism
- Account Service retries on optimistic locking failures
- Kafka consumers with manual acknowledgment
- Configurable retry policies

### Idempotency
- Transfer IDs are UUIDs (unique)
- Saga state prevents duplicate processing
- Transaction log is append-only

### Compensation
- Automatic refund on credit failure
- Saga state tracking for recovery
- Dead letter queues (configured but not shown)

### Health Checks
All services expose Spring Boot Actuator endpoints:
- `/actuator/health`
- `/actuator/info`
- `/actuator/metrics`

---

## 📊 Monitoring Queries

### Check Saga Status
```sql
-- Connect to orchestrator_db (port 5432)
SELECT 
    transfer_id,
    from_account_id,
    to_account_id,
    amount,
    status,
    error_message,
    created_at
FROM transfer_saga
ORDER BY created_at DESC
LIMIT 10;
```

### Check Account Balances
```sql
-- Connect to account_db (port 5433)
SELECT 
    id,
    owner_name,
    email,
    balance,
    last_login
FROM account
ORDER BY id;
```

### Check Transaction History
```sql
-- Connect to transaction_db (port 5434)
SELECT 
    id,
    transfer_id,
    account_id,
    type,
    amount,
    status,
    description,
    timestamp
FROM transaction
ORDER BY timestamp DESC
LIMIT 20;
```

### Audit Specific Transfer
```sql
-- Get all events for a transfer
SELECT * FROM transaction 
WHERE transfer_id = 'your-transfer-id'
ORDER BY timestamp;
```

---

## 🎯 Summary

Your banking system is a **production-grade microservices architecture** with:

✅ **4 Microservices**: API Gateway, Orchestrator, Account, Transaction  
✅ **3 PostgreSQL Databases**: Separate per service  
✅ **Apache Kafka**: Event-driven communication with 13 event types  
✅ **Saga Orchestration**: Distributed transaction management  
✅ **JWT Authentication**: Secure user authentication  
✅ **Optimistic Locking**: Concurrent update protection  
✅ **Immutable Audit Log**: Complete transaction history  
✅ **Compensation Logic**: Automatic rollback on failures  
✅ **Rate Limiting**: Redis-based request throttling  
✅ **Modern UI**: HTML/CSS/JavaScript frontend  

This architecture demonstrates enterprise-level patterns for building scalable, resilient distributed systems! 🚀
