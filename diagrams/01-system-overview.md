# System Overview Diagram

This diagram shows the high-level architecture of the banking system with all components and their interactions.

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

## Components

### Client Layer
- **Web UI**: Static HTML/CSS/JavaScript frontend

### API Layer
- **API Gateway**: Routes requests, enforces rate limits, handles CORS

### Service Layer
- **Orchestrator Service**: Coordinates distributed transactions using Saga pattern
- **Account Service**: Manages accounts, authentication, and balance operations
- **Transaction Service**: Records and retrieves transaction history

### Data Layer
- **3 PostgreSQL Databases**: Separate database per service
- **Redis**: Token bucket for rate limiting

### Messaging Layer
- **Kafka**: Event-driven communication between services
- **Zookeeper**: Kafka cluster coordination
