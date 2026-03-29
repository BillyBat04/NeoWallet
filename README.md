# NeoWallet — Cloud-Native Digital Wallet Platform

> **Event-Driven Microservices System for Digital Wallet & Money Transfer**

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.13-green?logo=spring)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.0.0-green?logo=spring)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-7.6.0-black?logo=apachekafka)
![Keycloak](https://img.shields.io/badge/Keycloak-24.0-blue?logo=keycloak)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue?logo=postgresql)
![MongoDB](https://img.shields.io/badge/MongoDB-7-green?logo=mongodb)
![Terraform](https://img.shields.io/badge/Terraform-IaC-purple?logo=terraform)
![AWS](https://img.shields.io/badge/AWS-ECS%20Fargate-orange?logo=amazonaws)

---

## 📋 Table of Contents

- [Overview](#-overview)
- [System Architecture](#-system-architecture)
- [Design Patterns](#-design-patterns)
- [Kafka Event Flow (Saga)](#-kafka-event-flow-saga)
- [Quick Start (Local)](#-quick-start-local)
- [Technology Stack](#-technology-stack)
- [API Endpoints](#-api-endpoints)
- [Project Structure](#-project-structure)
- [Testing](#-testing)
- [Cloud Infrastructure (AWS)](#-cloud-infrastructure-aws)
- [CI/CD Pipeline](#-cicd-pipeline)

---

## 🎯 Overview

NeoWallet is a **cloud-native digital wallet platform** built using a microservices architecture. It supports account management, wallet operations, money transfers, and real-time notifications — all secured by Keycloak and driven by event choreography through Apache Kafka.

**Core Capabilities:**

- **Wallet Management**: Create wallets, manage balances, support for multiple user types (NORMAL, STUDENT, VIP)
- **Money Transfer**: Safe, Idempotent fund transfers with fee calculation based on user tier
- **Event-Driven Saga**: Choreography-based distributed transaction across wallet-service and transaction-service via Kafka
- **Outbox Pattern**: Guaranteed at-least-once message delivery without dual-write inconsistency
- **Identity & Security**: Keycloak 24.0 as the OAuth2/OIDC Identity Provider; all services validate JWT tokens
- **Smart Routing**: Spring Cloud Gateway with circuit breakers, retries, and fallbacks for all backend routes
- **KYC Flow**: Customer identity verification with status tracking (PENDING → VERIFIED → REJECTED)
- **Multi-Channel Notifications**: Email, SMS, and balance-change alerts persisted in MongoDB


---

## 🏗️ System Architecture

NeoWallet follows a **microservices architecture** with 5 services behind a single API Gateway:

```
┌──────────────────────────────────────────────────────────────┐
│                    Client (REST API)                         │
│              Postman / curl / any HTTP client                │
└────────────────────────────┬─────────────────────────────────┘
                             │
                             ▼
┌──────────────────────────────────────────────────────────────┐
│                  API Gateway  (:8000)                        │
│  - Keycloak JWT Validation (OAuth2 Resource Server)          │
│  - Inject X-User-Id header from JWT sub claim                │
│  - Circuit Breaker (Resilience4j) + Retry per route          │
│  - Fallback endpoints for graceful degradation               │
│  - Redis-backed rate limiting                                │
└──────┬──────────────────┬─────────────────┬──────────────────┘
       │                  │                 │
  ┌────▼────┐        ┌────▼────┐       ┌────▼─────────┐
  │Customer │        │ Wallet  │       │ Transaction  │
  │Service  │        │ Service │       │  Service     │
  │ :8081   │        │  :8082  │       │   :8083      │
  │PostgreSQL│       │PostgreSQL│      │ PostgreSQL   │
  │         │        │  Redis  │       │              │
  └─────────┘        └────┬────┘       └──────┬───────┘
                          │                   │
              ────────────Kafka───────────────
                          │                   │
                     ┌────▼───────────────────▼────┐
                     │     Notification Service     │
                     │           :8084              │
                     │          MongoDB             │
                     └──────────────────────────────┘

┌──────────────────────────────────────────────────────────────┐
│              Identity Provider  (:8080)                      │
│               Keycloak 24.0 — neowallet realm                │
│            (JWT issuer for all services)                     │
└──────────────────────────────────────────────────────────────┘
```

**Service Responsibilities:**

| Service | Port | Database | Responsibility |
|---------|------|----------|----------------|
| **api-gateway** | 8000 | Redis | JWT auth, routing, circuit breakers, fallbacks |
| **customer-service** | 8081 | PostgreSQL (customer_db) | Customer registration, profile, KYC |
| **wallet-service** | 8082 | PostgreSQL (wallet_db) + Redis | Wallet CRUD, fund transfer, fee calculation, Outbox |
| **transaction-service** | 8083 | PostgreSQL (transaction_db) | Transaction records, saga compensation, Outbox |
| **notification-service** | 8084 | MongoDB (notification_db) | Consume events, dispatch multi-channel notifications |
| **Keycloak** | 8080 | PostgreSQL (identity_db) | OAuth2/OIDC identity provider |

---

## 🧩 Design Patterns

### 1. Strategy Pattern — Fee Calculation

Fee rates differ by user type. The `FeeCalculationStrategy` interface is implemented per tier, and `FeeStrategyFactory` resolves the correct strategy at runtime.

```
FeeCalculationStrategy (interface)
    ├── NormalUserFeeStrategy  → 2% fee
    ├── StudentUserFeeStrategy → 1% fee
    └── VipUserFeeStrategy     → 0% fee

FeeStrategyFactory → resolves by UserType enum
```

### 2. Outbox Pattern — Guaranteed Message Delivery

Prevents the dual-write problem: instead of writing to the database *and* publishing to Kafka in the same transaction, services write an `OutboxEvent` row atomically with the business data. A scheduled `OutboxEventPublisher` (every 3 seconds) polls `PENDING` events, sends them to Kafka, then marks them `PUBLISHED` or `FAILED`.

```
Business TX: Update Wallet + write OutboxEvent(status=PENDING)  ← atomic
                │
                └─→ @Scheduled OutboxEventPublisher (every 3s)
                        ├── kafkaTemplate.send(topic, payload)
                        ├── mark PUBLISHED
                        └── mark FAILED on error
```

### 3. Saga Choreography Pattern — Distributed Transfer

No central orchestrator. Services communicate through Kafka events and react independently:

```
Transaction-Service publishes → transfer.requested
        │
        ▼
Wallet-Service consumes → processes debit/credit
        │
        ├── success → publishes wallet.transfer.succeeded
        └── failure → publishes wallet.transfer.failed
                │
                ▼
        Transaction-Service consumes → updates record status
                │
                └── publishes transaction.completed
                        │
                        ▼
                Notification-Service consumes → sends notifications
```

### 4. Builder Pattern

All DTOs (request/response) use Lombok `@Builder` for clean, immutable object construction.

---

## 📨 Kafka Event Flow (Saga)

| Topic | Producer | Consumer | Purpose |
|-------|----------|----------|---------|
| `transfer.requested` | transaction-service (Outbox) | wallet-service | Initiate wallet debit/credit |
| `wallet.transfer.succeeded` | wallet-service (Outbox) | transaction-service | Mark transaction SUCCESS |
| `wallet.transfer.failed` | wallet-service (Outbox) | transaction-service | Mark transaction FAILED (compensation) |
| `transaction.completed` | transaction-service (Outbox) | notification-service | Trigger post-transfer notifications |

**Outbox guarantee**: All events are written inside a DB transaction via `OutboxEvent` — Kafka delivery is decoupled from the business write.

---

## 🚀 Quick Start (Local)

### Prerequisites

- **Docker Desktop** 24.0+
- **Java** 21+
- **Gradle** (wrapper included: `./gradlew`)

### 1. Start Infrastructure

```bash
# Start Keycloak, PostgreSQL (×4), MongoDB, Redis, Kafka, Zookeeper
docker-compose up -d

# Verify all containers are healthy (30–60 seconds)
docker-compose ps
```

### 2. Run Services

```bash
# Run all services (each in a separate terminal or use & to background)
./gradlew :api-gateway:bootRun
./gradlew :customer-service:bootRun
./gradlew :wallet-service:bootRun
./gradlew :transaction-service:bootRun
./gradlew :notification-service:bootRun
```

### 3. Access URLs

| Service | URL | Purpose |
|---------|-----|---------|
| **API Gateway** | http://localhost:8000 | Single entry point for all APIs |
| **Keycloak Admin** | http://localhost:8080 | Identity management (admin / admin_secret) |
| **Customer Service** | http://localhost:8081 | (direct, for debug) |
| **Wallet Service** | http://localhost:8082 | (direct, for debug) |
| **Transaction Service** | http://localhost:8083 | (direct, for debug) |
| **Notification Service** | http://localhost:8084 | (direct, for debug) |

### 4. Obtain a JWT Token

```bash
# Get access token from Keycloak (replace credentials as needed)
curl -X POST http://localhost:8080/realms/neowallet/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=neowallet-client&grant_type=password&username=user@example.com&password=secret"
```

Use the `access_token` from the response as `Authorization: Bearer <token>` on all gateway requests.

---

## 🛠️ Technology Stack

### Backend

| Technology | Version | Purpose |
|------------|---------|---------|
| **Java** | 21 (LTS) | Programming language |
| **Spring Boot** | 3.5.13 | Microservices framework |
| **Spring Cloud Gateway** | 2025.0.0 | Reactive API Gateway (WebFlux) |
| **Spring Cloud Resilience4j** | 2025.0.0 | Circuit breakers for backend routes |
| **Spring Security OAuth2** | - | JWT Resource Server (all services) |
| **Spring Data JPA** | - | ORM for PostgreSQL (customer, wallet, transaction) |
| **Spring Data MongoDB** | - | Document store for notification logs |
| **Spring Data Redis** | - | Idempotency keys, rate limiting (reactive in gateway) |
| **Spring Kafka** | - | Kafka producers and consumers |
| **Flyway** | - | Database schema versioning & migrations |
| **Lombok** | 1.18.38 | Boilerplate reduction |
| **Jackson** | 2.20.0 | JSON serialization/deserialization |

### Infrastructure

| Technology | Version | Purpose |
|------------|---------|---------|
| **Keycloak** | 24.0 | OAuth2/OIDC Identity Provider, JWT issuer |
| **PostgreSQL** | 16-alpine | Relational DB — per-service isolation |
| **MongoDB** | 7-jammy | Notification log storage |
| **Redis** | 7-alpine | Idempotency, rate limiting |
| **Apache Kafka** | 7.6.0 (Confluent) | Async event streaming (Saga choreography) |
| **Docker Compose** | - | Local development orchestration |

### Cloud & DevOps (AWS Free Tier Blueprint)

| Technology | Purpose |
|------------|---------|
| **Terraform** | Infrastructure as Code (VPC, ECS, RDS, ElastiCache, ECR, ALB) |
| **Amazon ECS Fargate** | Serverless container hosting (256 CPU / 512MB per task) |
| **Amazon ECR** | Docker image registry (one repo per service) |
| **Amazon RDS PostgreSQL** | Managed DB (`db.t3.micro`, single-AZ — `multi_az` pre-configured for Production) |
| **Amazon ElastiCache Redis** | Managed Redis (`cache.t3.micro`) |
| **Application Load Balancer** | Public HTTPS entry point → api-gateway |
| **GitHub Actions** | CI/CD: test → ECR push → ECS rolling deploy |

---

## 📡 API Endpoints

All requests go through the API Gateway at `http://localhost:8000`. A valid Keycloak JWT (`Authorization: Bearer <token>`) is required for all endpoints. The gateway injects the `X-User-Id` header (from the JWT `sub` claim) for downstream services.

### Customer Service — `/api/v1/customers`

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/customers` | Register a new customer |
| `GET` | `/api/v1/customers/me` | Get current user's profile |
| `GET` | `/api/v1/customers/{id}` | Get customer by ID |
| `PATCH` | `/api/v1/customers/{id}/kyc` | Submit KYC information |
| `DELETE` | `/api/v1/customers/{id}` | Deactivate customer account |

### Wallet Service — `/api/v1/wallets`

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/wallets` | Create a new wallet |
| `GET` | `/api/v1/wallets/{id}` | Get wallet details |
| `PATCH` | `/api/v1/wallets/{id}/deactivate` | Deactivate wallet |
| `POST` | `/api/v1/wallets/transfer` | Initiate fund transfer (triggers Saga) |

### Transaction Service — `/api/v1/transactions`

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/transactions` | Create a transfer record (requires `X-Idempotency-Key` header) |
| `GET` | `/api/v1/transactions/{id}` | Get transaction by ID |

### Notification Service — `/api/v1/notifications`

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/v1/notifications` | List all notification logs |

### Fallback Endpoints (Gateway)

| Path | Trigger | Response |
|------|---------|----------|
| `/fallback/customer` | customer-service circuit open | 503 with message |
| `/fallback/wallet` | wallet-service circuit open | 503 with message |
| `/fallback/transaction` | transaction-service circuit open | 503 with message |

---

## 📁 Project Structure

```
NeoWallet/
├── api-gateway/                   # Spring Cloud Gateway (reactive, WebFlux) — :8000
│   └── src/main/java/
│       ├── config/
│       │   ├── GatewayConfig.java        # Route definitions + circuit breakers
│       │   └── SecurityConfig.java       # JWT validation config
│       ├── filter/
│       │   └── AuthenticationFilter.java # Extracts sub → X-User-Id header
│       └── controller/
│           └── FallbackController.java   # Graceful 503 fallback responses
│
├── customer-service/               # Customer management — :8081
│   └── src/main/java/
│       ├── entity/Customer.java          # Customer entity (KycStatus, CustomerStatus)
│       ├── service/CustomerServiceImpl.java
│       └── controller/CustomerController.java
│
├── wallet-service/                 # Wallet & transfer core — :8082
│   └── src/main/java/
│       ├── entity/Wallet.java            # Wallet entity (balance, UserType, WalletStatus)
│       ├── entity/OutboxEvent.java       # Outbox pattern entity
│       ├── strategy/                     # Strategy Pattern — fee calculation
│       │   ├── FeeCalculationStrategy.java      # Interface
│       │   ├── FeeStrategyFactory.java          # Factory
│       │   └── impl/
│       │       ├── NormalUserFeeStrategy.java   # 2% fee
│       │       ├── StudentUserFeeStrategy.java  # 1% fee
│       │       └── VipUserFeeStrategy.java      # 0% fee
│       ├── kafka/
│       │   ├── TransferRequestedConsumer.java   # Consumes transfer.requested
│       │   └── OutboxEventPublisher.java        # @Scheduled Outbox poller (3s)
│       └── controller/WalletController.java
│
├── transaction-service/            # Transaction record & Saga — :8083
│   └── src/main/java/
│       ├── entity/TransactionRecord.java        # Transaction entity
│       ├── entity/OutboxEvent.java              # Outbox pattern entity
│       ├── kafka/
│       │   ├── WalletTransferResultConsumer.java # Consumes succeeded/failed events
│       │   └── OutboxEventPublisher.java         # @Scheduled Outbox poller (3s)
│       └── controller/TransactionController.java
│
├── notification-service/           # Notification dispatch — :8084
│   └── src/main/java/
│       ├── document/NotificationLog.java        # MongoDB document
│       ├── provider/                            # Notification channels
│       │   ├── NotificationProvider.java        # Interface
│       │   ├── EmailNotificationProvider.java
│       │   ├── SmsNotificationProvider.java
│       │   └── BalanceChangeNotificationProvider.java
│       ├── kafka/
│       │   └── TransactionCompletedConsumer.java # Consumes transaction.completed
│       └── service/NotificationServiceImpl.java  # Dispatches to all providers
│
├── keycloak/
│   └── neowallet-realm.json        # Pre-configured Keycloak realm (import on startup)
│
├── terraform/                      # AWS Infrastructure as Code
│   ├── main.tf                     # Provider + locals (service map)
│   ├── variables.tf                # Input variables (region, db creds, etc.)
│   ├── networking.tf               # VPC, public/private subnets, NAT Gateway
│   ├── security_groups.tf          # ALB, ECS, RDS, Redis, Kafka security groups
│   ├── ecr.tf                      # ECR repos (one per service) + lifecycle policy
│   ├── rds.tf                      # RDS PostgreSQL (db.t3.micro, Free Tier)
│   ├── elasticache.tf              # ElastiCache Redis (cache.t3.micro, Free Tier)
│   ├── alb.tf                      # Application Load Balancer + target group
│   ├── ecs.tf                      # ECS cluster, IAM role, task defs, Fargate services
│   └── outputs.tf                  # ALB DNS, ECR URIs, RDS/Redis endpoints
│
├── .github/
│   └── workflows/
│       └── deploy.yml              # CI/CD: test → ECR push → ECS rolling deploy
│
├── docker-compose.yml              # Full local environment
├── build.gradle                    # Root Gradle multi-project config
├── gradle.properties               # Versions (Spring Boot 3.5.13, Java 21, etc.)
└── settings.gradle                 # Subproject declarations
```

---

## 🧪 Testing

Unit tests are written with **JUnit 5 + Mockito** in a pure unit-test style (no Spring application context loading).

### Run All Tests

```bash
./gradlew test
```

### Test Coverage per Service

| Service | Test Classes |
|---------|-------------|
| **api-gateway** | `AuthenticationFilterTest`, `FallbackControllerTest` |
| **customer-service** | `CustomerServiceImplTest`, `CustomerControllerTest` |
| **wallet-service** | `WalletServiceImplTest`, `WalletControllerTest`, `FeeStrategyTest`, `TransferRequestedConsumerTest`, `OutboxEventPublisherTest` |
| **transaction-service** | `TransactionServiceImplTest`, `TransactionControllerTest`, `WalletTransferResultConsumerTest`, `OutboxEventPublisherTest` |
| **notification-service** | `NotificationServiceImplTest`, `NotificationProviderTest`, `NotificationControllerTest`, `TransactionCompletedConsumerTest` |

---

## ☁️ Cloud Infrastructure (AWS)

The `terraform/` directory contains a complete Infrastructure-as-Code blueprint following **Defense-in-Depth** principles. Designed to run on the **AWS Free Tier** for testing, with one-line changes to scale to Production.

### Architecture

```
Internet
    │
    ▼
Application Load Balancer (public subnet)
    │
    ▼
ECS Fargate — api-gateway (private subnet)
    │
    ├── ECS Fargate — customer-service  (private subnet)
    ├── ECS Fargate — wallet-service    (private subnet)
    ├── ECS Fargate — transaction-service (private subnet)
    └── ECS Fargate — notification-service (private subnet)

Private subnet also contains:
    ├── RDS PostgreSQL (db.t3.micro)
    └── ElastiCache Redis (cache.t3.micro)

ECR: 5 repositories (one per service)
NAT Gateway: Private subnet outbound access
```

### Key Design Decisions

| Decision | Free Tier | Production |
|----------|-----------|------------|
| RDS instance | `db.t3.micro`, single-AZ | Uncomment `multi_az = true` |
| ElastiCache | `cache.t3.micro`, 1 node | Scale cluster mode + replicas |
| ECS task size | 256 CPU / 512 MB | Increase `cpu` & `memory` per workload |
| ECS desired count | 1 per service | Increase + enable Auto Scaling |

### Provision Infrastructure

```bash
cd terraform

# Initialize providers
terraform init

# Preview changes
terraform plan -var="db_password=YOUR_DB_PASS" \
               -var="redis_auth_token=YOUR_REDIS_TOKEN" \
               -var="keycloak_admin_password=YOUR_KC_PASS"

# Apply
terraform apply -var="db_password=YOUR_DB_PASS" \
                -var="redis_auth_token=YOUR_REDIS_TOKEN" \
                -var="keycloak_admin_password=YOUR_KC_PASS"
```

### Outputs

After `terraform apply`, the following values are printed:

| Output | Description |
|--------|-------------|
| `alb_dns_name` | Public URL to access the API |
| `ecr_repository_urls` | ECR push targets per service |
| `rds_endpoint` | PostgreSQL host for Spring Boot |
| `redis_endpoint` | ElastiCache host for Spring Boot |
| `ecs_cluster_name` | Used in the GitHub Actions deploy step |

---

## 🔄 CI/CD Pipeline

Automated via **GitHub Actions** (`.github/workflows/deploy.yml`) on every push to `main`.

### Pipeline Stages

```
Push to main
    │
    ▼
[1] Unit Tests
    ./gradlew test
    │
    ▼ (on success)
[2] Build & Push to ECR  (matrix: 5 services in parallel)
    docker build -f <service>/Dockerfile
    docker push <ecr-uri>:<commit-sha>
    │
    ▼ (on success)
[3] Deploy to ECS  (matrix: 5 services in parallel)
    Download current task definition
    Render new task definition with updated image tag
    aws-actions/amazon-ecs-deploy-task-definition
    wait-for-service-stability: true  ← Zero-Downtime Rolling Update
```

### Required GitHub Secrets

| Secret | Description |
|--------|-------------|
| `AWS_ACCESS_KEY_ID` | IAM user with ECR push + ECS deploy permissions |
| `AWS_SECRET_ACCESS_KEY` | Corresponding secret key |

---

## 🔐 Security

- **Zero credentials in code**: All secrets passed via environment variables or Terraform variables (sensitive = true)
- **Network isolation**: Databases live in private subnets — no public IP, no direct internet access
- **Least-privilege security groups**: RDS only accepts port 5432 from ECS security group; Redis only accepts 6379 from ECS
- **JWT validation**: Every service independently validates the Bearer token against the Keycloak JWKS endpoint — no shared secrets between services
- **X-User-Id injection**: The gateway is the only component that reads the JWT; downstream services trust the `X-User-Id` header
- **Idempotency**: Transfer requests require `X-Idempotency-Key` header to prevent duplicate transactions

---

## 📄 License

This project is for educational and portfolio purposes.
