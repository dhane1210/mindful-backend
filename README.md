# Mindful — Backend Service

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?style=flat-square&logo=redis&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=flat-square&logo=apachemaven&logoColor=white)

## Overview

Mindful is a full-stack mental wellbeing and community platform designed to facilitate communication, professional engagement, appointment management, and AI-assisted text analysis.

The backend is built using Java and Spring Boot, following a modular monolith architecture with Spring Modulith. It provides REST APIs, authentication, authorization, business logic, database persistence, and integration with independent real-time communication and natural language processing services.

## Core Features

### Authentication and Account Management

- JWT-based authentication
- Role-based access control for patients, doctors, and administrators
- Doctor registration and administrator approval
- Resource ownership and membership authorization
- Doctor profiles and ranking

### Community Management

- Community creation and membership management
- Community posts and blogs
- Nested comments and reactions
- Anonymous content publishing
- Protected media uploads
- Persistent community messaging
- Community video meeting management

### Appointment Management

- Hospital directory management
- Doctor-hospital affiliations
- Doctor availability scheduling
- Patient appointment booking
- Appointment lifecycle management
- Transactional booking and concurrency protection

### AI-Assisted Text Analysis

- Integration with an independent MentalBERT inference service
- Post and blog text classification
- Persistent NLP analysis results
- Caller-owned analysis history
- Prediction validation and upstream failure handling

NLP classifications are intended for informational and wellbeing purposes, not clinical diagnosis.

## System Architecture

```mermaid
flowchart TD
    Client["React + TypeScript"]
    Proxy["Nginx Reverse Proxy"]

    Client --> Proxy

    Proxy --> Backend["Spring Boot Backend"]
    Proxy --> Chat["Socket.IO Chat Service"]
    Proxy --> Signaling["WebRTC Signaling Service"]

    Chat --> Backend
    Signaling --> Backend

    Backend --> MySQL[("MySQL")]
    Backend --> Redis[("Redis Cache")]
    Backend --> NLP["MentalBERT NLP Service"]
```

The application separates core business logic from real-time communication and machine learning inference while maintaining a modular backend and centralized authorization.

## Modular Monolith Architecture

The backend consists of six business modules within a single Spring Boot application.

| Module | Responsibility |
|---|---|
| `accounts` | Authentication, account management, doctor profiles and ranking |
| `scheduling` | Hospitals, doctor affiliations, availability and appointments |
| `community` | Membership, posts, blogs, comments, chat and meetings |
| `assessments` | Assessment processing and persistence |
| `analysis` | NLP service integration and result management |
| `doctorportal` | Doctor statistics, member rosters and available-doctor queries |

### Module Dependencies

```mermaid
flowchart TD
    DoctorPortal --> Accounts
    DoctorPortal --> Scheduling
    DoctorPortal --> Community
    Scheduling --> Accounts
    Community --> Accounts
    Assessments --> Accounts
    Analysis --> Accounts
    Analysis --> Community
```

Each module encapsulates its internal repositories, entities, services and HTTP adapters. Cross-module communication uses explicitly exposed Java APIs and immutable projections.

Module boundaries and dependency cycles are verified through automated architecture tests.

## Technology Stack

| Category | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot |
| Architecture | Spring Modulith |
| Security | Spring Security, JWT |
| Persistence | Spring Data JPA, Hibernate |
| Database | MySQL |
| Database migrations | Flyway |
| Caching | Redis |
| Build tool | Maven |
| Testing | JUnit 5, MockMvc, Testcontainers |
| Containerization | Docker, Docker Compose |
| Task automation | Go Task |

## Engineering Highlights

- **Modular architecture:** Explicit business module boundaries and controlled cross-module dependencies.
- **Database integrity:** Version-controlled Flyway migrations and relational foreign key constraints.
- **Concurrency management:** Transactional appointment booking and protection against conflicting reservations.
- **Caching:** Optional Redis-backed hospital directory caching with cache invalidation.
- **Authorization:** Role-based access control combined with resource ownership and community membership checks.
- **Service integration:** HTTP-based communication with the MentalBERT inference service.
- **Data privacy:** Caller-scoped NLP results and restricted access to sensitive information.
- **Integration testing:** MySQL-backed tests using disposable Testcontainers environments.
- **Developer experience:** Reproducible local environments using Docker Compose and Taskfile automation.

## Project Structure

```text
mindful-backend/
├── docs/
│   ├── ARCHITECTURE.md
│   ├── DATABASE.md
│   ├── DEVELOPMENT.md
│   ├── SECURITY.md
│   └── TESTING.md
├── mindful/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/project/mindful/
│   │   │   │   ├── accounts/
│   │   │   │   ├── scheduling/
│   │   │   │   ├── community/
│   │   │   │   ├── assessments/
│   │   │   │   ├── analysis/
│   │   │   │   └── doctorportal/
│   │   │   └── resources/
│   │   └── test/
│   ├── Dockerfile
│   ├── Taskfile.yml
│   ├── mvnw
│   └── pom.xml
├── compose.yaml
├── compose.full-stack.yaml
├── .env.example
├── .gitignore
└── README.md
```

## Getting Started

### Prerequisites

- Git
- Java 17
- Docker Engine
- Docker Compose
- Go Task

Java 17 is required when running Maven directly on the host machine.

### 1. Clone the Repository

```bash
git clone https://github.com/dhane1210/mindful-backend.git

cd mindful-backend
```

### 2. Configure Environment Variables

```bash
cp .env.example .env
```

Configure the database credentials and application settings using the provided environment template.

Generate a JWT signing secret:

```bash
openssl rand -hex 32
```

Set the generated value as `JWT_SECRET` in the local `.env` file.

Never commit private environment files or application credentials.

### 3. Start the Backend

```bash
cd mindful

task build
task up
task status
```

The default standalone backend address is:

```text
http://localhost:8080
```

The NLP and real-time communication services are maintained in their respective repositories. Start the relevant services to use their associated functionality.

### Task Commands

| Command | Description |
|---|---|
| `task build` | Build the backend Docker image |
| `task up` | Start services and wait for readiness |
| `task down` | Stop services while preserving persistent data |
| `task restart` | Restart services |
| `task logs` | Display recent container logs |
| `task status` | Display container status |
| `task test` | Run the Maven verification suite |
| `task config` | Validate Docker Compose configuration |

Run these commands from the `mindful/` directory.

## Testing

The project uses JUnit 5, MockMvc, Spring Modulith architecture verification, and Testcontainers-based integration testing.

### Unit and Regression Tests

```bash
cd mindful

bash ./mvnw -B clean test
```

### Full Verification

```bash
bash ./mvnw -B clean verify
```

Full verification requires a running Docker engine. Integration tests create disposable MySQL containers, apply Flyway migrations, and validate the application schema.

### Architecture Verification

```bash
bash ./mvnw -B -Dtest=ModuleArchitectureTest test
```

This verifies module boundaries, declared dependencies, ownership of production classes, and architectural dependency cycles.

### Test Coverage Areas

- Authentication and authorization
- Community and content management
- Appointment scheduling
- Database schema validation
- Module architecture
- NLP service integration
- Administrator functionality

## Documentation

| Document | Description |
|---|---|
| [Architecture](docs/ARCHITECTURE.md) | Module structure and architectural boundaries |
| [Database](docs/DATABASE.md) | Database design and persistence |
| [Development](docs/DEVELOPMENT.md) | Local environment and development guide |
| [Security](docs/SECURITY.md) | Authentication, authorization and security design |
| [Testing](docs/TESTING.md) | Automated testing and verification |

## Related Repositories

| Repository | Description |
|---|---|
| [Mindful Frontend](https://github.com/dhane1210/mindful-frontend) | React and TypeScript application |
| [Mindful Realtime](https://github.com/dhane1210/mindful-realtime) | Socket.IO messaging and WebRTC signaling |
| [Mindful NLP Service](https://github.com/dhane1210/mindful-nlp-service) | MentalBERT text classification service |

## Author

**Dhanesha Manorathne**

[GitHub](https://github.com/dhane1210)

Mindful originated as a university final-year development project and incorporates full-stack development, software architecture, machine learning integration, and containerized application development.
