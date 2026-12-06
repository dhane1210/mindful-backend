# Testing Strategy

Existing tests use JUnit 5 and MockMvc for auth, blogs, communities, doctors, and posts, plus full-context integration tests. Some MVC slices exclude security configuration. Verify real access behavior through separate filter-chain integration checks.

## Run the tests

From `mindful/` with JDK 17:

| Command | Tests | Reports |
| --- | --- | --- |
| `bash ./mvnw -B clean test` | Surefire runs 29 regression tests and the Accounts architecture test. | `target/surefire-reports/` |
| `bash ./mvnw -B clean verify` | Surefire runs the fast tests and Failsafe runs the 28 `*IT` tests. | `target/surefire-reports/` and `target/failsafe-reports/` |

Use `bash ./mvnw -Dtest=PostControllerTest test` for one fast class or `bash ./mvnw -Dit.test=MindfulApplicationIT verify` to select one integration class during verification.

Full verification requires a running Docker engine accessible to your user. Testcontainers starts a fresh MySQL 8.0.44 container per integration test class and Spring closes it after the class. Spring supplies the container's connection details to Flyway and the application. Flyway applies the existing migrations and Hibernate validates the schema. The suite supplies its own test signing key and NLP stub. If Docker is unavailable, integration tests fail. Fast tests need neither Docker nor MySQL.

## Planned automated checks

- Cover login and roles, booking and cancellation, community membership and uploads, and NLP responses. Assert response status and shape plus relevant persisted state.
- Build the schema from a fresh database, run Hibernate validation, and compare normalized physical metadata with the reviewed baseline. Verify preservation of foreign keys during module migration.
- Expand Spring Modulith verification as each module is extracted. The fast suite already verifies Accounts and tracks its remaining legacy dependencies.

GitHub Actions will run Maven verification on JDK 17 for PRs targeting `develop` and `main` and pushes to those branches. Use Maven caching and retain reports on failure. See [PLANS.md](../PLANS.md).
