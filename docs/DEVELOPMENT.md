# Development Workflow

## Current checkout

Open `mindful/pom.xml` in IntelliJ and use JDK 17 for the project, Maven runner, and application configuration. From `mindful/`, use `bash ./mvnw test` or `bash ./mvnw spring-boot:run`. The current full-context test and app require MySQL. The app defaults to port 8080 and uses an uploads folder relative to its working directory.

## Planned local environment

Run MySQL in Compose and launch `MindfulApplication` from IntelliJ with `mindful/` as the working directory. Bind MySQL to a configurable loopback port. Use local environment settings for credentials and JWT signing material. Configure the NLP URL separately. Use synthetic data and a fresh database.

An optional Compose profile runs the Java 17 app image, connects by database service name, waits for MySQL health, and uses separate database and upload volumes. Pin the same MySQL image for development and integration tests. Add a separate local Prometheus and Grafana profile after module stabilization. Consider Redis only after measuring a suitable public read workload.

## Git

Use `develop` for integration and `main` for stable releases. Branch from develop for short tasks and target develop for their PRs. Target main for release PRs. Use focused imperative commits and require green CI on both targets when configured. See [AGENTS.md](../AGENTS.md) for approval and Git operation rules.
