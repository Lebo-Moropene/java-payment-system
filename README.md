# PayFlow — Java Payment System

[![Java CI](https://github.com/Lebo-Moropene/java-payment-system/actions/workflows/ci.yml/badge.svg)](https://github.com/Lebo-Moropene/java-payment-system/actions/workflows/ci.yml)


![Java 21](https://img.shields.io/badge/Java_21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Javalin 6](https://img.shields.io/badge/Javalin_6-007396?style=for-the-badge)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![JUnit 5](https://img.shields.io/badge/JUnit_5-25A162?style=for-the-badge&logo=junit5&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)
![Render](https://img.shields.io/badge/Render-000000?style=for-the-badge&logo=render&logoColor=white)

A Java 21 payment application with a REST API, a small web interface, SQLite persistence, automated tests and Docker support.

**[Try the live app](https://java-payment-system.onrender.com)** (the first request may be slow while the free Render service wakes up)

> Payment processing is simulated. No real banks, cards or payment gateways are involved, so do not enter real financial details.

## What this project demonstrates

| Skill | Where to see it |
|---|---|
| REST API design | Resource-based endpoints with 200, 201, 400, 404 and 409 responses |
| Object-oriented design | Layered architecture, repository interface and injected payment processor |
| Business rules | Controlled payment status transitions |
| Testing | 83 JUnit 5 tests, developed with a Red-Green-Refactor approach |
| Databases | SQLite persistence with JDBC and prepared statements |
| DevOps | Multi-stage Docker build, GitHub Actions CI and deployment on Render |

## Contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Getting started](#getting-started)
- [API reference](#api-reference)
- [Testing and CI](#testing-and-ci)
- [Limitations](#limitations)
- [Roadmap](#roadmap)

## Features

- Create and process payments by credit card, debit card or EFT
- Retrieve payments by ID, list them all, or filter them by status
- Update, cancel and refund payments, with status rules enforced
- Store records in SQLite
- Create and browse payments in the web interface

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Web server and REST API | Javalin 6 |
| Database | SQLite via JDBC |
| Build | Maven |
| Testing | JUnit 5 |
| Delivery | Docker, Docker Compose, GitHub Actions, Render |

## Architecture

```mermaid
flowchart TD
    A[Web frontend] --> B[PaymentApi]
    B -->|create, update, cancel, refund| C[PaymentService]
    B -->|reads| E[PaymentRepository]
    C --> D[PaymentProcessor]
    C --> E
    E --> F[(SQLite)]
```

- `PaymentApi` handles HTTP requests, input validation and responses.
- `PaymentService` applies the business rules for changing payments.
- `PaymentProcessor` is an interface, so the processing logic can be swapped. The running app uses a stub that approves every payment.
- `PaymentRepository` has SQLite and in-memory implementations.

### Payment statuses

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> SUCCESSFUL
    PENDING --> FAILED
    PENDING --> CANCELLED
    SUCCESSFUL --> REFUNDED
```

New payments are processed immediately. In the running app they become `SUCCESSFUL`, so `FAILED` and `CANCELLED` are not reached through normal API use.

## Getting started

### Prerequisites

- Git
- JDK 21 or later and Maven 3.9 or later, or Docker

### Run locally

```bash
git clone https://github.com/Lebo-Moropene/java-payment-system.git
cd java-payment-system
mvn clean package
java -jar target/java-payment-system-1.0-SNAPSHOT.jar
```

Then open <http://localhost:7000>.

### Run with Docker

```bash
docker build -t payflow .
docker run --rm -p 7000:7000 payflow
```

Records are lost when this container is removed. To keep them, use Docker Compose, which expects an existing volume:

```bash
docker volume create payment-data   # first time only
docker compose up --build
```

Stop it with `docker compose down`.

### Configuration

| Environment variable | Default | Description |
|---|---|---|
| `PAYMENT_DATABASE_URL` | `jdbc:sqlite:payments.db` | SQLite JDBC connection URL. The Docker image uses `jdbc:sqlite:/app/data/payments.db`. |

The application listens on port 7000.

## API reference

| Method | Endpoint | Description | Success |
|---|---|---|---|
| GET | `/health` | Health check | 200 |
| GET | `/payments` | List all payments | 200 |
| GET | `/payments?status=SUCCESSFUL` | List payments with a status | 200 |
| GET | `/payments/{paymentId}` | Get one payment | 200 |
| POST | `/payments` | Create and process a payment | 201 |
| PUT | `/payments/{paymentId}` | Update amount and method | 200 |
| POST | `/payments/{paymentId}/cancel` | Cancel a pending payment | 200 |
| POST | `/payments/{paymentId}/refund` | Refund a successful payment | 200 |

### Create a payment

```bash
curl -i -X POST http://localhost:7000/payments \
  -H "Content-Type: application/json" \
  -d '{"paymentId":"PAY-2026-001","amount":"250.00","paymentMethod":"CREDIT_CARD"}'
```

Response (`201 Created`):

```json
{
  "paymentId": "PAY-2026-001",
  "amount": 250.00,
  "paymentMethod": "CREDIT_CARD",
  "status": "SUCCESSFUL"
}
```

| Field | Rules |
|---|---|
| `paymentId` | Required and unique |
| `amount` | Required, a number sent as a string, greater than zero |
| `paymentMethod` | `CREDIT_CARD`, `DEBIT_CARD` or `EFT` |

### Update or refund

```bash
curl -X PUT http://localhost:7000/payments/PAY-2026-001 \
  -H "Content-Type: application/json" \
  -d '{"amount":"300.00","paymentMethod":"EFT"}'

curl -X POST http://localhost:7000/payments/PAY-2026-001/refund
```

### Errors

Errors are returned as `{"error": "..."}`.

| Status | When |
|---|---|
| 400 | Invalid input, invalid status filter or duplicate payment ID |
| 404 | Payment not found |
| 409 | The payment's status does not allow a cancel or refund |

## Testing and CI

```bash
mvn clean verify
```

The JUnit 5 suite has 83 tests covering the payment model, service rules, both repositories, database connection and REST API.

GitHub Actions runs the tests and builds the Docker image on pushes and pull requests to `main`.

## Limitations

- There is no authentication, so anyone who can reach the API can read and change payments.
- `PUT` can change the amount and method of a payment that has already been processed.
- Render's free service has temporary storage, so records may be lost on restarts or redeployments.

## Roadmap

- Move cloud storage to PostgreSQL
- Add authentication and role-based authorisation
- Document the API with OpenAPI/Swagger
- Expand integration and security testing
- Explore Spring Boot

## Author

**Lebo Moropene** — [GitHub](https://github.com/Lebo-Moropene)