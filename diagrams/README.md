# Banking System - Architecture Diagrams Index

This directory contains detailed architecture diagrams for the banking microservices system.

## Available Diagrams

### 1. System Overview
**File**: [01-system-overview.md](01-system-overview.md)

Shows the complete system architecture with all layers:
- Client Layer (Web UI)
- API Layer (API Gateway)
- Service Layer (3 microservices)
- Data Layer (PostgreSQL + Redis)
- Messaging Layer (Kafka + Zookeeper)

### 2. Saga Pattern Flow
**File**: [02-saga-pattern-flow.md](02-saga-pattern-flow.md)

Sequence diagram showing:
- Complete money transfer flow
- Saga orchestration steps
- Success and failure scenarios
- Kafka topic interactions
- Compensation logic

### 3. Deployment Architecture
**File**: [03-deployment-architecture.md](03-deployment-architecture.md)

Docker deployment details:
- 11 containers configuration
- Network topology
- Port mappings
- Service dependencies
- Startup order

### 4. Complete Architecture Documentation
**File**: [../ARCHITECTURE.md](../ARCHITECTURE.md)

Comprehensive documentation including:
- All 8 detailed diagrams
- API Gateway architecture
- Individual microservice architectures
- Data flow diagrams
- Security architecture
- Technology stack details

## Viewing the Diagrams

### In VS Code
1. Install the "Markdown Preview Mermaid Support" extension
2. Open any `.md` file
3. Press `Ctrl+Shift+V` (or `Cmd+Shift+V` on Mac) to preview

### In GitHub
Mermaid diagrams render automatically when viewing `.md` files

### Online Mermaid Editor
1. Copy the mermaid code block
2. Visit https://mermaid.live/
3. Paste and view/edit

## Quick Reference

### Service Ports
- API Gateway: 8085
- Orchestrator: 8080
- Account Service: 8081
- Transaction Service: 8082

### Database Ports
- Orchestrator DB: 5432
- Account DB: 5433
- Transaction DB: 5434

### Infrastructure Ports
- Kafka: 9092
- Zookeeper: 2181
- Redis: 6379

## Architecture Highlights

✅ **Microservices**: 4 independent services  
✅ **Event-Driven**: Kafka-based messaging  
✅ **Saga Pattern**: Distributed transaction coordination  
✅ **Rate Limiting**: Redis token bucket  
✅ **Security**: JWT authentication, CORS, authorization  
✅ **Scalability**: Containerized deployment  

## Related Documentation

- [Main README](../README.md) - Project overview and setup
- [Error Analysis](../error_analysis_report.md) - Identified issues
- [Fixes Walkthrough](../fixes_walkthrough.md) - Applied solutions
- [Project Running](../project_running.md) - Current status
