# Banking System - Architecture Diagrams

## Table of Contents
1. [System Overview](#system-overview)
2. [API Gateway Architecture](#api-gateway-architecture)
3. [Orchestrator Service Architecture](#orchestrator-service-architecture)
4. [Account Service Architecture](#account-service-architecture)
5. [Transaction Service Architecture](#transaction-service-architecture)
6. [Saga Pattern Flow](#saga-pattern-flow)
7. [Data Flow Diagram](#data-flow-diagram)
8. [Deployment Architecture](#deployment-architecture)

---

## System Overview

```mermaid
graph TB
    subgraph "Client Layer"
        UI[Web UI<br/>HTML/CSS/JS]
    end
    
    subgraph "API Layer"
        GW[API Gateway<br/>Port 8085<br/>Rate Limiting]
    end
    
    subgraph "Service Layer"
        ORCH[Orchestrator Service<br/>Port 8080<br/>Saga Coordinator]
        ACC[Account Service<br/>Port 8081<br/>Account Management]
        TXN[Transaction Service<br/>Port 8082<br/>Transaction History]
    end
    
    subgraph "Data Layer"
        DB1[(PostgreSQL<br/>Orchestrator DB<br/>Port 5432)]
        DB2[(PostgreSQL<br/>Account DB<br/>Port 5433)]
        DB3[(PostgreSQL<br/>Transaction DB<br/>Port 5434)]
        REDIS[(Redis<br/>Rate Limiter<br/>Port 6379)]
    end
    
    subgraph "Messaging Layer"
        ZK[Zookeeper<br/>Port 2181]
        KAFKA[Kafka Broker<br/>Port 9092]
    end
    
    UI -->|HTTP/REST| GW
    GW -->|Rate Limited| ORCH
    GW -->|Rate Limited| ACC
    GW -->|Rate Limited| TXN
    GW -.->|Token Bucket| REDIS
    
    ORCH --> DB1
    ACC --> DB2
    TXN --> DB3
    
    ORCH -->|Publish Commands| KAFKA
    ACC -->|Consume Commands| KAFKA
    ACC -->|Publish Events| KAFKA
    ORCH -->|Consume Events| KAFKA
    TXN -->|Consume Events| KAFKA
    
    KAFKA --> ZK
    
    style UI fill:#e1f5ff
    style GW fill:#fff4e6
    style ORCH fill:#f3e5f5
    style ACC fill:#e8f5e9
    style TXN fill:#fce4ec
    style REDIS fill:#ffebee
    style KAFKA fill:#fff9c4
```

---

## API Gateway Architecture

```mermaid
graph TB
    subgraph "API Gateway - Port 8085"
        direction TB
        
        subgraph "Routing Layer"
            ROUTES[Spring Cloud Gateway<br/>Route Definitions]
        end
        
        subgraph "Security Layer"
            CORS[CORS Filter<br/>Origin Validation]
            JWT[JWT Validation<br/>Optional]
        end
        
        subgraph "Rate Limiting"
            RL[Request Rate Limiter<br/>Redis Token Bucket]
            CONFIG[Rate Limit Config<br/>• Transfers: 10/sec<br/>• Deposits: 10/sec<br/>• Accounts: 20/sec]
        end
        
        subgraph "Routes"
            R1["/api/transfers/**"<br/>→ Orchestrator<br/>Rate Limited]
            R2["/api/deposits/**"<br/>→ Orchestrator<br/>Rate Limited]
            R3["/api/accounts/**"<br/>→ Orchestrator<br/>Rate Limited]
            R4["/api/auth/**"<br/>→ Account Service<br/>Public]
            R5["/api/transactions/**"<br/>→ Transaction Service<br/>Rate Limited]
        end
    end
    
    CLIENT[Client Requests] --> CORS
    CORS --> JWT
    JWT --> ROUTES
    ROUTES --> RL
    RL -.->|Check Tokens| REDIS[(Redis)]
    RL --> R1
    RL --> R2
    RL --> R3
    RL --> R4
    RL --> R5
    
    R1 -->|Forward| ORCH[Orchestrator<br/>8080]
    R2 -->|Forward| ORCH
    R3 -->|Forward| ORCH
    R4 -->|Forward| ACC[Account<br/>8081]
    R5 -->|Forward| TXN[Transaction<br/>8082]
    
    style CORS fill:#ffcdd2
    style JWT fill:#f8bbd0
    style RL fill:#e1bee7
    style REDIS fill:#ffebee
```

---

## Orchestrator Service Architecture

```mermaid
graph TB
    subgraph "Orchestrator Service - Port 8080"
        direction TB
        
        subgraph "REST Controllers"
            TC[Transfer Controller<br/>POST /api/transfers<br/>GET /api/transfers/:id]
            AC[Account Controller<br/>GET /api/accounts/:id]
            DC[Deposit Controller<br/>POST /api/deposits]
        end
        
        subgraph "Business Logic"
            TO[Transfer Orchestrator<br/>Saga Coordinator]
            SM[Saga State Manager<br/>State Persistence]
            ASC[Account Service Client<br/>WebClient]
        end
        
        subgraph "Kafka Listeners"
            SRL[Saga Reply Listener<br/>• Debit Approved/Rejected<br/>• Credit Approved/Rejected<br/>• Refund Approved]
        end
        
        subgraph "Kafka Producers"
            KP[Kafka Producer<br/>• Debit Commands<br/>• Credit Commands<br/>• Refund Commands]
        end
        
        subgraph "Data Layer"
            REPO[Transfer Saga Repository<br/>JPA]
        end
    end
    
    REQ[HTTP Requests] --> TC
    REQ --> AC
    REQ --> DC
    
    TC --> TO
    AC --> ASC
    DC --> ASC
    
    TO --> SM
    TO --> KP
    SM --> REPO
    REPO --> DB[(PostgreSQL<br/>Orchestrator DB)]
    
    KP -->|Publish| KAFKA[Kafka Topics<br/>banking.commands.*]
    KAFKA -->|Subscribe| SRL
    SRL --> TO
    
    ASC -->|HTTP| ACCSVC[Account Service]
    
    style TC fill:#e3f2fd
    style TO fill:#f3e5f5
    style SM fill:#fce4ec
    style KP fill:#fff9c4
    style SRL fill:#fff9c4
```

---

## Account Service Architecture

```mermaid
graph TB
    subgraph "Account Service - Port 8081"
        direction TB
        
        subgraph "REST Controllers"
            AUTHC[Auth Controller<br/>POST /api/auth/signup<br/>POST /api/auth/login]
            ACCC[Account Controller<br/>GET /api/accounts/:id<br/>POST /api/deposits]
        end
        
        subgraph "Business Logic"
            AS[Account Service<br/>• Create Account<br/>• Deposit<br/>• Debit/Credit<br/>• Refund]
            JWTU[JWT Util<br/>Token Generation<br/>Token Validation]
        end
        
        subgraph "Kafka Listeners"
            ACL[Account Command Listener<br/>• Debit Command<br/>• Credit Command<br/>• Refund Command<br/>Manual Acknowledgment]
        end
        
        subgraph "Kafka Producers"
            KP[Kafka Producer<br/>• Debit Approved/Rejected<br/>• Credit Approved/Rejected<br/>• Refund Approved]
        end
        
        subgraph "Data Layer"
            REPO[Account Repository<br/>JPA]
            ENT[Account Entity<br/>• accountId<br/>• ownerName<br/>• email<br/>• password<br/>• balance]
        end
    end
    
    REQ[HTTP Requests] --> AUTHC
    REQ --> ACCC
    
    AUTHC --> AS
    AUTHC --> JWTU
    ACCC --> AS
    
    AS --> REPO
    REPO --> ENT
    ENT --> DB[(PostgreSQL<br/>Account DB)]
    
    KAFKA1[Kafka Topics<br/>banking.commands.*] -->|Subscribe| ACL
    ACL --> AS
    AS --> KP
    KP -->|Publish| KAFKA2[Kafka Topics<br/>banking.replies.*]
    
    style AUTHC fill:#e8f5e9
    style AS fill:#c8e6c9
    style ACL fill:#fff9c4
    style KP fill:#fff9c4
    style JWTU fill:#f8bbd0
```

---

## Transaction Service Architecture

```mermaid
graph TB
    subgraph "Transaction Service - Port 8082"
        direction TB
        
        subgraph "REST Controllers"
            TXC[Transaction Controller<br/>GET /api/transactions/account/:id<br/>GET /api/transactions/:id]
        end
        
        subgraph "Business Logic"
            TS[Transaction Service<br/>• Record Deposit<br/>• Record Transfer<br/>• Get History]
        end
        
        subgraph "Kafka Listeners"
            TEL[Transaction Event Listener<br/>• Transfer Completed<br/>• Transfer Failed]
        end
        
        subgraph "Data Layer"
            REPO[Transaction Repository<br/>JPA]
            ENT[Transaction Entity<br/>• transactionId<br/>• accountId<br/>• amount<br/>• type<br/>• transferId<br/>• timestamp]
        end
    end
    
    REQ[HTTP Requests] --> TXC
    TXC --> TS
    TS --> REPO
    REPO --> ENT
    ENT --> DB[(PostgreSQL<br/>Transaction DB)]
    
    KAFKA[Kafka Topics<br/>banking.events.*] -->|Subscribe| TEL
    TEL --> TS
    
    style TXC fill:#fce4ec
    style TS fill:#f8bbd0
    style TEL fill:#fff9c4
```

---

## Saga Pattern Flow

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

---

## Data Flow Diagram

```mermaid
graph LR
    subgraph "User Actions"
        U1[Signup/Login]
        U2[Check Balance]
        U3[Deposit Money]
        U4[Transfer Money]
        U5[View History]
    end
    
    subgraph "API Gateway"
        GW[Rate Limiting<br/>CORS<br/>Routing]
    end
    
    subgraph "Services"
        ACC[Account<br/>Service]
        ORCH[Orchestrator<br/>Service]
        TXN[Transaction<br/>Service]
    end
    
    subgraph "Event Bus"
        KAFKA[Kafka Topics]
    end
    
    subgraph "Persistence"
        DB1[(Account DB)]
        DB2[(Orchestrator DB)]
        DB3[(Transaction DB)]
    end
    
    U1 -->|JWT Auth| GW
    U2 -->|GET| GW
    U3 -->|POST| GW
    U4 -->|POST| GW
    U5 -->|GET| GW
    
    GW -->|Auth| ACC
    GW -->|Queries| ACC
    GW -->|Queries| ORCH
    GW -->|Queries| TXN
    
    ORCH <-->|Commands/Events| KAFKA
    ACC <-->|Commands/Events| KAFKA
    TXN <-->|Events| KAFKA
    
    ACC --> DB1
    ORCH --> DB2
    TXN --> DB3
    
    style U1 fill:#e1f5ff
    style U2 fill:#e1f5ff
    style U3 fill:#e1f5ff
    style U4 fill:#e1f5ff
    style U5 fill:#e1f5ff
    style GW fill:#fff4e6
    style KAFKA fill:#fff9c4
```

---

## Deployment Architecture

```mermaid
graph TB
    subgraph "Docker Network: banking-network"
        direction TB
        
        subgraph "Infrastructure Services"
            ZK[Zookeeper<br/>confluentinc/cp-zookeeper:7.5.0<br/>Port: 2181]
            KAFKA[Kafka Broker<br/>confluentinc/cp-kafka:7.5.0<br/>Ports: 9092, 29092]
            REDIS[Redis<br/>redis:7-alpine<br/>Port: 6379]
        end
        
        subgraph "Database Services"
            DB1[PostgreSQL<br/>postgres:15-alpine<br/>orchestrator_db<br/>Port: 5432]
            DB2[PostgreSQL<br/>postgres:15-alpine<br/>account_db<br/>Port: 5433]
            DB3[PostgreSQL<br/>postgres:15-alpine<br/>transaction_db<br/>Port: 5434]
        end
        
        subgraph "Application Services"
            ORCH[Orchestrator Service<br/>Custom Image<br/>Port: 8080<br/>Spring Boot 3.2.0<br/>Java 17]
            ACC[Account Service<br/>Custom Image<br/>Port: 8081<br/>Spring Boot 3.2.0<br/>Java 17]
            TXN[Transaction Service<br/>Custom Image<br/>Port: 8082<br/>Spring Boot 3.2.0<br/>Java 17]
            GW[API Gateway<br/>Custom Image<br/>Port: 8085<br/>Spring Cloud Gateway]
        end
        
        subgraph "Setup Services"
            SETUP[Kafka Setup<br/>Topic Creation<br/>One-time Init]
        end
    end
    
    subgraph "External Access"
        UI[Web UI<br/>Static Files<br/>HTML/CSS/JS]
    end
    
    KAFKA --> ZK
    SETUP --> KAFKA
    
    GW --> REDIS
    GW --> ORCH
    GW --> ACC
    GW --> TXN
    
    ORCH --> DB1
    ORCH --> KAFKA
    ORCH --> ACC
    
    ACC --> DB2
    ACC --> KAFKA
    
    TXN --> DB3
    TXN --> KAFKA
    
    UI -->|HTTP| GW
    
    style ZK fill:#e0f2f1
    style KAFKA fill:#fff9c4
    style REDIS fill:#ffebee
    style DB1 fill:#e3f2fd
    style DB2 fill:#e8f5e9
    style DB3 fill:#fce4ec
    style ORCH fill:#f3e5f5
    style ACC fill:#e8f5e9
    style TXN fill:#fce4ec
    style GW fill:#fff4e6
```

---

## Component Details

### API Gateway (Port 8085)
- **Technology**: Spring Cloud Gateway
- **Dependencies**: Redis (rate limiting)
- **Routes**:
  - `/api/transfers/**` → Orchestrator (10 req/sec)
  - `/api/deposits/**` → Orchestrator (10 req/sec)
  - `/api/accounts/**` → Orchestrator (20 req/sec)
  - `/api/auth/**` → Account Service (no limit)
  - `/api/transactions/**` → Transaction Service (20 req/sec)

### Orchestrator Service (Port 8080)
- **Technology**: Spring Boot 3.2.0
- **Database**: PostgreSQL (orchestrator_db)
- **Responsibilities**:
  - Saga orchestration
  - Transfer coordination
  - State management
- **Kafka Topics**:
  - Publishes: `banking.commands.*`
  - Subscribes: `banking.replies.*`

### Account Service (Port 8081)
- **Technology**: Spring Boot 3.2.0
- **Database**: PostgreSQL (account_db)
- **Responsibilities**:
  - Account management
  - Authentication (JWT)
  - Balance operations
- **Kafka Topics**:
  - Subscribes: `banking.commands.*`
  - Publishes: `banking.replies.*`

### Transaction Service (Port 8082)
- **Technology**: Spring Boot 3.2.0
- **Database**: PostgreSQL (transaction_db)
- **Responsibilities**:
  - Transaction history
  - Event recording
- **Kafka Topics**:
  - Subscribes: `banking.events.*`

---

## Kafka Topics

### Command Topics
- `banking.commands.debit` - Debit account commands
- `banking.commands.credit` - Credit account commands
- `banking.commands.refund` - Refund commands

### Reply Topics
- `banking.replies.debit-approved` - Debit successful
- `banking.replies.debit-rejected` - Debit failed
- `banking.replies.credit-approved` - Credit successful
- `banking.replies.credit-rejected` - Credit failed
- `banking.replies.refund-approved` - Refund successful

### Event Topics
- `banking.events.transfer-completed` - Transfer successful
- `banking.events.transfer-failed` - Transfer failed

---

## Security Architecture

```mermaid
graph TB
    subgraph "Security Layers"
        direction TB
        
        L1[Layer 1: CORS<br/>Origin Validation<br/>Allowed: localhost, file://]
        L2[Layer 2: Rate Limiting<br/>Redis Token Bucket<br/>Per-endpoint limits]
        L3[Layer 3: JWT Authentication<br/>Token validation<br/>Account ID extraction]
        L4[Layer 4: Authorization<br/>User can only access<br/>own resources]
        L5[Layer 5: Database<br/>Environment variables<br/>Connection pooling]
    end
    
    REQ[Client Request] --> L1
    L1 --> L2
    L2 --> L3
    L3 --> L4
    L4 --> L5
    L5 --> RES[Protected Resource]
    
    style L1 fill:#ffcdd2
    style L2 fill:#f8bbd0
    style L3 fill:#e1bee7
    style L4 fill:#d1c4e9
    style L5 fill:#c5cae9
```

---

## Technology Stack

### Backend
- **Framework**: Spring Boot 3.2.0
- **Language**: Java 17
- **API Gateway**: Spring Cloud Gateway 2023.0.0
- **Database**: PostgreSQL 15
- **Cache**: Redis 7
- **Message Broker**: Apache Kafka 7.5.0
- **Build Tool**: Maven 3.9

### Frontend
- **HTML5/CSS3/JavaScript**
- **No framework** - Pure vanilla JS
- **Google Fonts**: Inter

### DevOps
- **Containerization**: Docker
- **Orchestration**: Docker Compose
- **Service Discovery**: Zookeeper

---

## Performance Characteristics

- **Startup Time**: ~20 seconds
- **API Response**: <100ms (avg)
- **Saga Completion**: 2-3 seconds
- **Database Connections**: 10 max per service
- **Kafka Partitions**: 3 per topic
- **Rate Limits**:
  - Transfers: 10/sec, burst 10
  - Deposits: 10/sec, burst 10
  - Accounts: 20/sec, burst 30
