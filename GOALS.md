# Restoration Goals

Restore Mindful as a university portfolio backend that a reviewer can build, test, and demonstrate from a fresh checkout with Java 17, MySQL, and synthetic data.

- Preserve HTTP contracts and current workflows except documented fixes for confirmed bugs and security vulnerabilities.
- Keep one Spring Boot application and one MySQL database. Move toward six verified modules while preserving physical foreign keys, existing transactions, and synchronous calls.
- Reproduce the schema with Flyway and require zero unintended application schema changes. Approve database improvements separately.
- Before public release, require passing CI, remediation of confirmed critical security issues, and review of framework support and dependency vulnerabilities.

Redis and observability follow module stabilization. Redis requires a measured need. AWS, Kubernetes, and MLflow are outside the Spring Boot restoration scope. See [PLANS.md](PLANS.md).
