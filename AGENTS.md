# Repository Guidelines

## Project Structure

The Java 17 Spring Boot backend is a single Maven module in `mindful/`. Production code lives under `mindful/src/main/java/com/project/mindful/`. Put HTTP endpoints in `controllers`, business logic in `services`, persistence interfaces in `repositories`, JPA entities in `models`, and API payloads in `dtos`. Spring configuration classes live in `config`, and application properties live in `mindful/src/main/resources/`. Tests mirror the production package tree in `mindful/src/test/java/`. The root `uploads/` contains existing images. At runtime, file storage resolves `uploads/` relative to the application's working directory.

## Build, Test, and Run

Run these commands from `mindful/` with JDK 17.

- `bash ./mvnw package` compiles the backend, runs fast tests, and builds the JAR in `target/`.
- `bash ./mvnw test` runs fast tests.
- `bash ./mvnw verify` runs the complete suite and requires Docker.
- `bash ./mvnw spring-boot:run` starts the API on port 8080 with the default configuration.

Configure a local MySQL `mindfuldb` database for application startup. Override datasource credentials and JWT secrets locally and keep them out of commits. The NLP endpoint expects a separate service at `http://localhost:5001/predict` by default.

## Coding Style

Use four spaces for Java indentation, PascalCase for types, and lower camelCase for methods and fields. Follow existing role suffixes such as `Controller`, `Service`, `Repository`, and `Dto`. Match surrounding formatting and keep request handling in controllers and business rules in services.

## Testing

Use JUnit 5 and follow the controller tests' `@WebMvcTest`, MockMvc, and Mockito patterns. Name controller tests after the class under test, such as `PostControllerTest`, and run a focused class with `bash ./mvnw -Dtest=PostControllerTest test`. Cover relevant success and failure responses when changing endpoint behavior. `MindfulApplicationIT` loads the full Spring context with Testcontainers MySQL. The Maven build defines no coverage threshold.

## Commits and Pull Requests

Use short-lived task branches from `develop`. Use `main` for stable releases. Open task PRs into `develop` and release PRs into `main`. Use short imperative commit subjects, and record behavior changes, linked issues, tests, and schema impact in each PR. Require green CI on PRs targeting either branch once CI is in place.

## Clean Code Standards

- Give classes and methods one clear responsibility. Use descriptive names and explicit control flow. Reuse existing behavior before adding abstractions.
- Prefer constructor injection and immutable values at module boundaries. Keep HTTP mapping in controllers, business rules in services, and persistence inside the owning module.
- Preserve error behavior and transaction boundaries during refactors. Document confirmed bug and security fixes and cover their changed behavior with focused tests.

## Task Approval

Implement one backlog task at a time after explicit user approval. Stop for review after completing it. Obtain separate approval for the next task, framework upgrades, and database improvements. Commit, merge, or push only when explicitly requested. See [PLANS.md](PLANS.md).
