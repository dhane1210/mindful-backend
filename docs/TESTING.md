# Testing Strategy

Mindful uses automated regression tests, Spring MVC tests, architecture verification, and database-backed integration tests.

## Testing Technologies

- JUnit 5
- Spring Boot Test
- MockMvc
- Spring Modulith
- Testcontainers
- Maven Surefire
- Maven Failsafe

## Running Tests

Run the following commands from the `mindful/` directory using Java 17.

| Command | Description |
|---|---|
| `bash ./mvnw -B clean test` | Run fast regression and architecture tests |
| `bash ./mvnw -B clean verify` | Run the complete verification suite |
| `bash ./mvnw -Dtest=PostControllerTest test` | Run a selected test class |
| `bash ./mvnw -Dit.test=MindfulApplicationIT verify` | Run a selected integration test class |

## Integration Testing

Full verification requires a running Docker engine accessible to the current user.

Testcontainers provisions disposable MySQL 8.0.44 database containers for integration testing.

The integration environment verifies:

- Flyway database migration execution
- Hibernate schema validation
- Database persistence and relational constraints
- Authentication and authorization
- Application service behavior
- Integration with external service contracts

The integration suite supplies its own test configuration and NLP stub. It does not require access to the application's existing database.

## Architecture Testing

```bash
bash ./mvnw -B -Dtest=ModuleArchitectureTest test
```

Architecture tests verify the six Spring Modulith business modules, their declared dependencies, module boundaries, production class ownership, and dependency cycles.

## Test Reports

| Test runner | Report directory |
|---|---|
| Maven Surefire | `target/surefire-reports/` |
| Maven Failsafe | `target/failsafe-reports/` |

## Task Automation

The complete verification suite can also be executed using:

```bash
task test
```

Run this command from the `mindful/` directory.