# Testing Strategy

Existing tests use JUnit 5 and MockMvc for auth, blogs, communities, doctors, and posts, plus a full-context test. Some MVC slices exclude security configuration. Verify real access behavior through separate filter-chain integration checks.

## Planned automated checks

- Keep fast unit and controller checks in `*Test`. Run `bash ./mvnw test` from `mindful/`.
- Add `*IT` integration tests and wire them into `bash ./mvnw -B verify`. Use Testcontainers MySQL, Flyway, synthetic fixtures, and a local NLP stub for success and failure.
- Cover login and roles, booking and cancellation, community membership and uploads, and NLP responses. Assert response status and shape plus relevant persisted state.
- Build the schema from a fresh database, run Hibernate validation, and compare normalized physical metadata with the reviewed baseline. Verify preservation of foreign keys during module migration.
- Run Spring Modulith verification starting with the first extraction.

GitHub Actions will run Maven verification on JDK 17 for PRs targeting `develop` and `main` and pushes to those branches. Use Maven caching and retain reports on failure. The Java 17 runtime baseline remains pending. See [PLANS.md](../PLANS.md).
