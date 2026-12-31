# Java Payment System

A Java 21 RESTful payment API built to demonstrate object-oriented programming, backend development, software testing, database persistence, and containerisation.

The application simulates payment processing and supports payment management, cancellations, and refunds. It uses Javalin for HTTP endpoints, SQLite for persistence, Docker for containerisation, and GitHub Actions for continuous integration.

**Live Deployment:** https://java-payment-system.onrender.com

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend application development |
| Maven | Dependency management and build automation |
| Javalin 6 | REST API development |
| JUnit 5 | Automated testing |
| SQLite | Relational database |
| JDBC | Database connectivity |
| Docker | Application containerisation |
| Docker Compose | Container orchestration |
| GitHub Actions | Continuous integration |
| Render | Cloud deployment |
| Git and GitHub | Version control and project hosting |

## Features

### Payment Management
- Create and manage payment records.
- Store payment IDs, amounts, payment methods, and statuses.
- Support credit card, debit card, and EFT payment methods.
- Retrieve payments using their payment IDs.
- Retrieve payments by status.
- Prevent duplicate payment IDs.

### Payment Processing
- Simulated payment processing through a payment processor abstraction.
- Support successful and failed payment outcomes.
- Validate payment details and processing results.
- Prevent processing payments that are not in the pending state.

### Payment Lifecycle
- Cancel payments that are still pending.
- Refund successful payments.
- Prevent invalid or duplicate refund operations.
- Update payment records when their status changes.

### Data Persistence
- SQLite database integration using JDBC.
- In-memory repository for testing and alternative storage.
- Repository operations for saving, retrieving, and updating payments.

### API
- RESTful HTTP endpoints developed with Javalin.
- JSON request and response handling.
- HTTP status codes and error responses.
- Health-check endpoint for deployment monitoring.

## Testing

The project uses JUnit 5 to test payment models, business logic, repositories, database connectivity, and API behaviour.

The latest confirmed full test run:

| Result | Count |
|---|---:|
| Tests run | 82 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build status | SUCCESS |

Run the test suite:

```bash
mvn clean verify
```

## Test-Driven Development

Development follows the Red-Green-Refactor cycle:

1. **RED** — Write a test and confirm that it fails for the expected reason.
2. **GREEN** — Implement the minimum code required to pass the test.
3. **REFACTOR** — Improve the implementation while keeping the tests passing.

## Getting Started

### Prerequisites

Install the following:

- Java Development Kit (JDK) 21
- Apache Maven 3.9+
- Git
- Docker Engine and Docker Compose (for containerised execution)

### Clone the Repository

```bash
git clone https://github.com/Lebo-Moropene/java-payment-system.git
cd java-payment-system
```

### Run Tests

```bash
mvn clean verify
```

### Build the Application

```bash
mvn clean package
```

### Run the Application Locally

```bash
java -jar target/java-payment-system-1.0-SNAPSHOT.jar
```

The application listens on port `7000`.

Check application health:

```bash
curl http://localhost:7000/health
```

Expected response:

```json
{
  "status": "UP"
}
```

## Docker

Build the Docker image:

```bash
docker build -t java-payment-system:1.0 .
```

Run the container:

```bash
docker run -d \
  --name payment-api \
  -p 7000:7000 \
  -v payment-data:/app/data \
  java-payment-system:1.0
```

Check the running container:

```bash
docker ps
```

Test the containerised application:

```bash
curl http://localhost:7000/health
```

## Docker Compose

Start the application:

```bash
docker compose up -d --build
```

Check container status:

```bash
docker compose ps
```

View application logs:

```bash
docker compose logs -f payment-api
```

Stop the application:

```bash
docker compose down
```

The named Docker volume is used to retain SQLite data between container restarts. Avoid removing the volume when you want to preserve your local test records.

## Continuous Integration

GitHub Actions automatically runs the Maven verification and builds the Docker image when changes are pushed to the `main` branch or a pull request targets `main`.

The pipeline includes:

1. Checking out the repository.
2. Setting up Java 21.
3. Configuring Maven dependency caching.
4. Running `mvn clean verify`.
5. Building the Docker image.

## Cloud Deployment

The application is deployed on Render.

**Live API:** https://java-payment-system.onrender.com

Health endpoint:

```text
GET /health
```

Expected response:

```json
{"status":"UP"}
```

**Deployment note:** The current Render deployment uses SQLite on an ephemeral filesystem. It is suitable for demonstrating the deployed API, but payment records are not guaranteed to survive service restarts or redeployments. Durable cloud database storage is a planned improvement.

## Project Architecture

The application follows a layered design:

- **API layer:** Handles HTTP requests and responses.
- **Service layer:** Implements payment business rules and processing.
- **Repository layer:** Handles payment storage and retrieval.
- **Database layer:** Manages SQLite connectivity.
- **Model layer:** Represents payments, payment methods, and payment statuses.

## Planned Improvements

- Migrate cloud persistence to PostgreSQL.
- Explore Spring Boot for enterprise Java backend development.
- Introduce authentication and role-based authorisation.
- Improve API documentation with OpenAPI/Swagger.
- Expand integration and security testing.
- Improve deployment configuration and monitoring.
- Explore additional payment-processing integrations.

## Project Disclaimer

This project is an educational backend development project. Payment processing is simulated; it does not connect to real banks, card networks, or payment gateways, and it does not process actual financial transactions.

## Author

**Lebo Moropene**

- GitHub: [Lebo-Moropene](https://github.com/Lebo-Moropene)
- Repository: [Java Payment System](https://github.com/Lebo-Moropene/java-payment-system)

---

*Built as a practical Java backend engineering project, with an emphasis on clean code, automated testing, persistence, and deployment.*