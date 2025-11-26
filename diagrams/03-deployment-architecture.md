# Deployment Architecture Diagram

This diagram shows the Docker container deployment architecture with all services and their dependencies.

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

## Container Details

### Infrastructure Services (3 containers)
| Service | Image | Port | Purpose |
|---------|-------|------|---------|
| Zookeeper | confluentinc/cp-zookeeper:7.5.0 | 2181 | Kafka coordination |
| Kafka | confluentinc/cp-kafka:7.5.0 | 9092, 29092 | Message broker |
| Redis | redis:7-alpine | 6379 | Rate limiting cache |

### Database Services (3 containers)
| Service | Image | Port | Database |
|---------|-------|------|----------|
| postgres-orchestrator | postgres:15-alpine | 5432 | orchestrator_db |
| postgres-account | postgres:15-alpine | 5433 | account_db |
| postgres-transaction | postgres:15-alpine | 5434 | transaction_db |

### Application Services (4 containers)
| Service | Technology | Port | Purpose |
|---------|-----------|------|---------|
| API Gateway | Spring Cloud Gateway | 8085 | Routing, rate limiting |
| Orchestrator | Spring Boot 3.2.0 | 8080 | Saga coordination |
| Account | Spring Boot 3.2.0 | 8081 | Account management |
| Transaction | Spring Boot 3.2.0 | 8082 | Transaction history |

### Setup Services (1 container)
| Service | Purpose |
|---------|---------|
| kafka-setup | Creates Kafka topics on startup |

## Docker Compose Configuration

```yaml
networks:
  banking-network:
    driver: bridge

volumes:
  postgres-orchestrator-data:
  postgres-account-data:
  postgres-transaction-data:
  redis-data:
```

## Startup Order

1. **Infrastructure**: Zookeeper → Kafka → Redis
2. **Databases**: All 3 PostgreSQL instances
3. **Kafka Setup**: Topic creation
4. **Application Services**: Account → Orchestrator → Transaction → API Gateway

## Health Checks

All services expose actuator health endpoints:
- Orchestrator: `http://localhost:8080/actuator/health`
- Account: `http://localhost:8081/actuator/health`
- Transaction: `http://localhost:8082/actuator/health`
- API Gateway: `http://localhost:8085/actuator/health`
