# Implementation Backlog

The approved plan is implemented one task at a time. Get explicit approval before each task, then stop for review. Commit, merge, and push only on explicit request. Start from the committed pre-module backend. Keep the interrupted relocation outside the baseline.

| Order | Task | Depends on | Acceptance |
| --- | --- | --- | --- |
| 0 | Planning documents | Approved scope | Nine documents agree on decisions and scope. Diff contains only documentation. |
| 1 | Java 17 baseline and MySQL Compose service | 0 | Existing suite runs against disposable MySQL. Record outcomes and establish a green baseline before module work. |
| 2 | Security assessment and critical remediation | Static review can start after 0 with approval. Runtime checks use 1. | Findings have evidence and severity. Confirmed critical issues are fixed and covered by regression checks. |
| 3 | ERD verification, Flyway V1, demo seed, and app image | 1 | Fresh MySQL boots with 18 application tables. The normalized schema matches the baseline. Synthetic seeding is repeatable. IntelliJ and Compose workflows start. |
| 4 | Testcontainers and CI | 1 and 3 | A clean runner completes Maven verification. PRs targeting develop and main receive checks. Failed tests produce reports. |
| 5 | Six-module migration | 2 and green 4 | Modulith verification runs from the first extraction. Contract checks pass apart from documented fixes. Schema diff is zero apart from separately approved migrations. |
| 6 | Local metrics and tracing | 5 | Prometheus scrapes the backend, Grafana shows service metrics, and an NLP request produces inbound and outbound spans. |
| 7 | Optional Redis pilot | 5 and a measured need | One cache demonstrates improvement, write freshness, and MySQL fallback. |
| Release gate | Public release review | Green required tasks and resolved critical findings | Review framework support and dependency vulnerabilities. Approve upgrades separately. Release through main. |

See [Development](docs/DEVELOPMENT.md), [Testing](docs/TESTING.md), and [Security](docs/SECURITY.md).
