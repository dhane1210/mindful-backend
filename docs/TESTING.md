# Testing Strategy

Existing tests use JUnit 5 and MockMvc for auth, blogs, communities, doctors, and posts, plus a full-context test. Some MVC slices exclude security configuration. Verify real access behavior through separate filter-chain integration checks.

## Java 17 baseline

Use the JDK and datasource settings in [Development](DEVELOPMENT.md). Start MySQL under a dedicated disposable project from the repository root with `docker compose -p mindful-java17-verify --env-file .env.verify up -d --wait`. Use fresh credentials and a free loopback port in the ignored `.env.verify`. The full-context test runs startup loaders that write to MySQL. It requires a fresh disposable database for baseline verification. The existing suite requires no separate NLP service.

From `mindful/`, run `bash ./mvnw -B test-compile` and `bash ./mvnw -B clean package`. Check the results in `target/surefire-reports/` and the JAR in `target/`. After verification, use `docker compose -p mindful-java17-verify --env-file .env.verify down --volumes` from the root to remove that disposable project's database. Use the same dedicated project name for startup and cleanup.

Verified on OpenJDK 17.0.21.1 with Maven Wrapper 3.9.10 and MySQL 8.0.44. Both commands passed. Surefire reported 30 tests with zero failures, errors, or skips, including `MindfulApplicationTests`. Maven produced `mindful/target/mindful-0.0.1-SNAPSHOT.jar`.

## Planned automated checks

- Keep fast unit and controller checks in `*Test`. Run `bash ./mvnw test` from `mindful/`.
- Add `*IT` integration tests and wire them into `bash ./mvnw -B verify`. Use Testcontainers MySQL, Flyway, synthetic fixtures, and a local NLP stub for success and failure.
- Cover login and roles, booking and cancellation, community membership and uploads, and NLP responses. Assert response status and shape plus relevant persisted state.
- Build the schema from a fresh database, run Hibernate validation, and compare normalized physical metadata with the reviewed baseline. Verify preservation of foreign keys during module migration.
- Run Spring Modulith verification starting with the first extraction.

GitHub Actions will run Maven verification on JDK 17 for PRs targeting `develop` and `main` and pushes to those branches. Use Maven caching and retain reports on failure. See [PLANS.md](../PLANS.md).
