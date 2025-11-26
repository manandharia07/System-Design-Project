# Architecture Diagrams - Summary

## Created Files

All architecture diagrams have been successfully created and saved in your project folder.

### Main Documentation
📄 **ARCHITECTURE.md** (Root folder)
- Complete architecture documentation
- 8 detailed Mermaid diagrams
- Component descriptions
- Technology stack details
- Performance characteristics

### Diagram Files (diagrams/ folder)

1. **01-system-overview.md**
   - High-level system architecture
   - All layers and components
   - Service interactions

2. **02-saga-pattern-flow.md**
   - Sequence diagram for money transfers
   - Saga orchestration steps
   - Success and failure flows
   - Kafka topic details

3. **03-deployment-architecture.md**
   - Docker container deployment
   - 11 containers configuration
   - Network topology
   - Port mappings

4. **README.md** (Index)
   - Quick reference guide
   - Links to all diagrams
   - Viewing instructions

## File Locations

```
Saga_project/
├── ARCHITECTURE.md                    # Main documentation
└── diagrams/
    ├── README.md                      # Index
    ├── 01-system-overview.md          # System architecture
    ├── 02-saga-pattern-flow.md        # Saga pattern
    └── 03-deployment-architecture.md  # Deployment
```

## Diagrams Included

### 1. System Overview
- Client Layer (Web UI)
- API Layer (API Gateway with rate limiting)
- Service Layer (3 microservices)
- Data Layer (PostgreSQL + Redis)
- Messaging Layer (Kafka + Zookeeper)

### 2. API Gateway Architecture
- Routing layer
- Security (CORS, JWT)
- Rate limiting with Redis
- Route configurations

### 3. Orchestrator Service Architecture
- REST controllers
- Saga orchestration logic
- Kafka listeners and producers
- State management

### 4. Account Service Architecture
- Authentication (JWT)
- Account management
- Kafka command listeners
- Balance operations

### 5. Transaction Service Architecture
- Transaction recording
- History retrieval
- Event listeners

### 6. Saga Pattern Flow
- Complete transfer sequence
- Success scenario
- Failure scenario with compensation
- Kafka message flow

### 7. Data Flow Diagram
- User actions
- API Gateway routing
- Service interactions
- Event bus communication

### 8. Deployment Architecture
- Docker containers (11 total)
- Network configuration
- Service dependencies
- Startup order

## How to View

### In VS Code
1. Install "Markdown Preview Mermaid Support" extension
2. Open any diagram file
3. Press `Ctrl+Shift+V` to preview

### In GitHub
- Mermaid diagrams render automatically

### Online
- Copy diagram code
- Visit https://mermaid.live/
- Paste and view

## Quick Stats

- **Total Diagrams**: 8
- **Total Files**: 5 (1 main + 4 in diagrams/)
- **Services Documented**: 4 microservices
- **Containers**: 11 total
- **Kafka Topics**: 8 topics
- **Databases**: 3 PostgreSQL instances
