# 🏦 Banking Microservices Platform

> **Java 17 · Spring Boot 3.2 · Hibernate · MySQL · Apache Kafka · Docker · Kubernetes · AWS**

A production-grade, real-time banking backend built with microservices architecture.

---

## 📐 Architecture Overview

```
Client (React / Mobile)
        ↓
AWS ALB (Load Balancer)
        ↓
API Gateway  :8080   — JWT auth filter, routing, rate limiting
        ↓
┌─────────────────────────────────────────────────────────┐
│              Core Microservices                          │
│  user-auth  :8081   account  :8082   transaction :8083  │
│  payment    :8084   loan     :8085                       │
├─────────────────────────────────────────────────────────┤
│              Support Microservices                        │
│  notification :8086   fraud :8087   statement :8088      │
└─────────────────────────────────────────────────────────┘
        ↕  Apache Kafka (real-time event bus)
┌─────────────────────────────────────────────────────────┐
│  Infrastructure                                          │
│  Eureka :8761   Config :8888   Zipkin :9411              │
│  Prometheus :9090   Grafana :3000   Kafka-UI :8090       │
└─────────────────────────────────────────────────────────┘
        ↓
MySQL (per service) · Redis · AWS RDS · AWS S3
```

---

## 🗂️ Project Structure

```
banking-microservices/
├── pom.xml                          ← Parent Maven POM
├── docker-compose.yml               ← Run everything locally
├── Dockerfile                       ← Shared multi-stage Dockerfile
│
├── service-discovery/               ← Eureka Server          (port 8761)
├── config-server/                   ← Spring Cloud Config    (port 8888)
├── api-gateway/                     ← Spring Cloud Gateway   (port 8080)
│
├── user-auth-service/               ← JWT auth, KYC         (port 8081)
├── account-service/                 ← Savings/Current acc   (port 8082)
├── transaction-service/             ← Fund transfer, NEFT   (port 8083)
├── payment-service/                 ← UPI, Cards            (port 8084)
├── loan-service/                    ← Loans, EMI            (port 8085)
├── notification-service/            ← Email/SMS via AWS     (port 8086)
├── fraud-detection-service/         ← Real-time fraud       (port 8087)
├── statement-service/               ← PDF + AWS S3          (port 8088)
│
├── k8s/                             ← Kubernetes manifests
│   ├── base/                        ← Namespace, Ingress, Secrets
│   ├── infra/                       ← Eureka, Kafka, Redis deployments
│   └── services/                    ← All microservice deployments + HPA
│
├── monitoring/
│   └── prometheus.yml               ← Scrapes all /actuator/prometheus
│
└── .github/workflows/
    └── ci-cd.yml                    ← GitHub Actions → ECR → EKS
```

---

## 🚀 Quick Start (Local)

### Prerequisites
- Docker Desktop
- Java 17
- Maven 3.9+

### 1. Clone and Build
```bash
git clone https://github.com/your-org/banking-microservices.git
cd banking-microservices
mvn clean package -DskipTests
```

### 2. Start Everything
```bash
docker-compose up -d
```

Services start in order:
1. Zookeeper → Kafka
2. MySQL (x5) → Redis
3. service-discovery → config-server
4. All microservices
5. Prometheus → Grafana → Zipkin

### 3. Verify
| Dashboard | URL |
|-----------|-----|
| Eureka (Service Registry) | http://localhost:8761 |
| Kafka UI | http://localhost:8090 |
| Grafana (Monitoring) | http://localhost:3000 (admin/admin123) |
| Prometheus | http://localhost:9090 |
| Zipkin (Tracing) | http://localhost:9411 |
| API Gateway | http://localhost:8080 |

---

## 📡 API Reference

### Auth
```http
POST /api/auth/register     — New user registration
POST /api/auth/login        — Login, get JWT token
POST /api/auth/refresh      — Refresh access token
POST /api/auth/logout       — Invalidate session
```

### Accounts
```http
POST   /api/accounts                     — Open new account
GET    /api/accounts                     — List my accounts
GET    /api/accounts/{id}/balance        — Get balance
DELETE /api/accounts/{id}               — Close account
```

### Transactions
```http
POST /api/transactions/fund-transfer    — Transfer (within bank)
POST /api/transactions/neft            — NEFT (external bank)
GET  /api/transactions/history/{acct}  — Transaction history
GET  /api/transactions/{ref}           — Get by reference
```

### Payments
```http
POST /api/payments/upi     — UPI payment
POST /api/payments/card    — Card payment
GET  /api/payments         — Payment history
```

---

## 🔑 Authentication Flow

```
1. POST /api/auth/login
   → Returns: { accessToken, refreshToken, expiresIn: 900 }

2. All protected API calls:
   Header: Authorization: Bearer <accessToken>

3. Token refresh (before 15-min expiry):
   POST /api/auth/refresh  { refreshToken }

4. Gateway validates JWT, injects X-User-Id header into downstream calls
```

---

## 🌊 Real-time Event Flow (Kafka Topics)

| Topic | Producer | Consumers |
|-------|----------|-----------|
| `transactions` | transaction-service | fraud-detection, statement-service |
| `fraud-alerts` | fraud-detection | notification-service |
| `notifications` | all services | notification-service |
| `audit-logs` | all services | statement-service |
| `user-registered` | user-auth | notification-service |
| `account-updates` | account-service | notification-service |
| `payment-events` | payment-service | transaction-service |

---

## ☁️ AWS Deployment (EKS)

### Prerequisites
```bash
aws configure   # set your credentials
eksctl create cluster --name banking-eks-cluster --region ap-south-1 --nodes 3
aws ecr create-repository --repository-name banking/user-auth-service --region ap-south-1
# (repeat for each service)
```

### Deploy
```bash
kubectl apply -f k8s/base/
kubectl apply -f k8s/infra/
kubectl apply -f k8s/services/
kubectl get pods -n banking
```

### GitHub Actions Secrets Required
```
AWS_ACCOUNT_ID
AWS_ACCESS_KEY_ID
AWS_SECRET_ACCESS_KEY
```

---

## 🔒 Security Features

- JWT access tokens (15 min) + refresh tokens (7 days) in Redis
- Account lock after 5 failed login attempts (30 min lockout)
- Idempotency keys on all transactions (prevents duplicate transfers)
- Circuit breaker (Resilience4j) on all inter-service calls
- Real-time fraud detection with 5 rule checks + risk scoring
- Optimistic locking (`@Version`) on Account entity for concurrent balance updates
- AWS IAM roles for EKS pods (no hardcoded AWS keys in production)

---

## 🗄️ Database Design

Each microservice owns its own MySQL database:

| Service | Database | Key Tables |
|---------|----------|------------|
| user-auth | banking_users | users |
| account | banking_accounts | accounts |
| transaction | banking_transactions | transactions |
| payment | banking_payments | payments |
| loan | banking_loans | loans, emi_schedule |

Flyway handles all migrations from `src/main/resources/db/migration/`.

---

## 📊 Monitoring

- **Prometheus** scrapes `/actuator/prometheus` from all services every 15s
- **Grafana** dashboards: JVM metrics, HTTP request rates, DB connection pools
- **Zipkin** distributed tracing — trace a request across all 5 services
- **CloudWatch** for AWS-level metrics and alarms (production)

---

## 🛠️ Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 17 |
| Framework | Spring Boot 3.2 |
| ORM | Hibernate 6 / Spring Data JPA |
| Database | MySQL 8.0 (per service) |
| Caching | Redis 7 |
| Messaging | Apache Kafka 3.5 |
| Service Discovery | Netflix Eureka |
| API Gateway | Spring Cloud Gateway |
| Circuit Breaker | Resilience4j |
| Tracing | Zipkin + Micrometer |
| Monitoring | Prometheus + Grafana |
| Containers | Docker |
| Orchestration | Kubernetes (AWS EKS) |
| CI/CD | GitHub Actions |
| Cloud | AWS (EKS, RDS, S3, SES, SNS, MSK) |
| Security | Spring Security + JWT |
