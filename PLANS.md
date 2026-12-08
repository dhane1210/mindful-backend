# Implementation Backlog

The approved plan is implemented one task at a time. Get explicit approval before each task, then stop for review. Commit, merge, and push only on explicit request. Start from the committed pre-module backend. Keep the interrupted relocation outside the baseline.

| Order | Task | Depends on | Acceptance |
| --- | --- | --- | --- |
| 0 | Planning documents | Approved scope | Nine documents agree on decisions and scope. Diff contains only documentation. |
| 1 | Java 17 baseline and MySQL Compose service | 0 | Existing suite runs against disposable MySQL. Record outcomes and establish a green baseline before module work. |
| 2 | Security assessment and critical remediation | Static review can start after 0 with approval. Runtime checks use 1. | Findings have evidence and severity. Confirmed critical issues are fixed and covered by regression checks. |
| 2.1 | Accounts and authentication | 1 | Close administrator provisioning, registration, and signing-key exposures. Verified with 39 passing tests on Java 17 and disposable MySQL 8.0.44. See [Task 2.1 verification](docs/SECURITY.md#task-21-verification). |
| 2.2 | Route and data authorization | 2.1 | Verified with 43 passing tests on Java 17 and disposable MySQL 8.0.44, up from the 39-test baseline. See [Task 2.2 frontend contract](docs/SECURITY.md#task-22-frontend-contract). |
| 2.3 | NLP and chat security | 2.2 | Verified with 50 passing tests on Java 17 and disposable MySQL 8.0.44, up from the 43-test baseline. See [Task 2.3 frontend contract](docs/SECURITY.md#task-23-frontend-contract). |
| 2.4 | Appointment and upload security | 2.3 | Verified with 52 passing tests on Java 17 and disposable MySQL 8.0.44. See [Task 2.4 frontend contract](docs/SECURITY.md#task-24-frontend-and-deployment-contract). |
| 2.5 | Full security regression verification | 2.4 | Verified with 56 passing tests, unchanged 18-table schema and resolved dependencies. See [Task 2.5 verification](docs/SECURITY.md#task-25-verification) and [release blockers](docs/SECURITY.md#release-blockers-and-deferred-verification). |
| 3.1 | Database verification and Flyway baseline | 2.5 | Verified on Java 17 and disposable MySQL 8.0.44 with 56 passing tests, identical 18-table business DDL, a restart with no schema changes, checksum rejection, and manual adoption. See [Flyway verification](docs/DEVELOPMENT.md#task-31-verification-results). |
| 3.2 | Synthetic demo data | 3.1 | Demo seeding is opt-in and repeatable on disposable MySQL. Maven and IntelliJ can use the demo database. See [Development](docs/DEVELOPMENT.md#synthetic-demo-environment). |
| 3.3 | Backend Dockerfile and Compose integration | 3.2 | Verified the opt-in non-root Java 17 container, MySQL readiness, persistent data and uploads, graceful shutdown, and host-run demo isolation. All 57 tests passed, including the live image status regression. See [Task 3.3 verification](docs/DEVELOPMENT.md#task-33-verification-results). |
| 4 | Testcontainers | 1 and 3.2 | Complete. Maven verification passes all 57 regression tests on Java 17 with disposable MySQL. |
| 5.1 | Spring Modulith setup and Accounts | 2 and 4 | Accounts is closed and verified. The 57 existing regressions pass. |
| 5.2 | Scheduling | 5.1 | Scheduling owns appointments, hospitals, affiliations, and availability queries. |
| 5.3 | Community | 5.2 | Community owns memberships, content, uploads, chat, and meetings. |
| 5.4 | Assessments | 5.3 | Assessments owns quiz processing and persistence. |
| 5.5 | Analysis | 5.4 | Analysis owns the Flask integration and NLP results. |
| 5.6 | Doctor Portal and final architecture verification | 5.5 | All business code belongs to the six verified closed modules. Regressions pass and the schema diff is zero. |
| 6 | Optional Redis pilot | 5.6 and a measured need | One cache demonstrates improvement, write freshness, and MySQL fallback. |
| 7.4 | Spring Boot and MentalBERT integration | Restored Java and NLP services | Verified real inference from host and container Java, signed MySQL results, owner-only reads, and recovery after stopping NLP. See [Task 7.4 verification](docs/DEVELOPMENT.md#task-74-verification). |
| 7 | Local metrics and tracing | 6 evaluated | Prometheus scrapes the backend, Grafana shows service metrics, and an NLP request produces inbound and outbound spans. |
| 8 | GitHub Actions | 7 | JDK 17 Maven verification runs on PRs and pushes targeting develop and main. Failed tests produce reports. |
| 9 | Final documentation | 8 | Setup, testing, demo, and architecture guides match the reviewer walkthrough. |
| Release gate | Public release review | Green required tasks and resolved critical findings | Review framework support and dependency vulnerabilities. Approve upgrades separately. Release through main. |

See [Development](docs/DEVELOPMENT.md), [Testing](docs/TESTING.md), and [Security](docs/SECURITY.md).

## Task 8.11.3 — Local restoration closure

The complete JDK 17 Maven build passed 30 fast tests, including the six-module architecture check, and 33 Failsafe integration tests with disposable MySQL. All 63 passed with no failures, errors, or skips.

The final Compose walkthrough verified Spring with a private MySQL and Redis network, authenticated patient and doctor workflows, and persisted MentalBERT results. Local portfolio verification is complete. The public-release gate remains separate. See [Security](docs/SECURITY.md#release-blockers-and-deferred-verification).

## Task 8.12 — Administrator workspace

The Accounts module provides an administrator-only directory and pending-doctor decisions with atomic status transitions. Existing community and clinical-data authorization remains in force. The Compose backend accepts one-time administrator provisioning settings at runtime.

JDK 17 verification passed 30 fast and architecture tests and 35 MySQL integration tests. Real HTTP tests confirmed 403 for nonadministrators and 409 for stale decisions. An isolated Docker browser walkthrough verified that administrator sign-in still works after disabling bootstrap and replacing the Spring container.

## Task 8.13 — Static and mock data cleanup

Normal startup leaves the database free of fabricated business records.
Flyway V2 allows missing doctor license and specialty details and preserves
existing rows. The unused quiz analyzer was removed. The explicit demo
profile remains available.

All 30 fast and architecture tests and 36 MySQL integration tests passed.
Isolated Docker verification confirmed clean startup and the administrator
hospital, doctor availability, and patient booking workflow.
