# Repository Guidelines

## Project Structure

The Java 17 Spring Boot backend is a single Maven module in `mindful/`. Production code lives under `mindful/src/main/java/com/project/mindful/`. Put HTTP endpoints in `controllers`, business logic in `services`, persistence interfaces in `repositories`, JPA entities in `models`, and API payloads in `dtos`. Spring configuration classes live in `config`, and application properties live in `mindful/src/main/resources/`. Tests mirror the production package tree in `mindful/src/test/java/`. The root `uploads/` contains existing images. At runtime, file storage resolves `uploads/` relative to the application's working directory.

## Build, Test, and Run

Run these commands from `mindful/` with JDK 17.

- `bash mvnw package` compiles the backend, runs tests, and builds the JAR in `target/`.
- `bash mvnw test` runs the full test suite.
- `bash mvnw spring-boot:run` starts the API on port 8080 with the default configuration.

Configure a local MySQL `mindfuldb` database for application startup and the full-context test. Override datasource credentials and JWT secrets locally and keep them out of commits. The NLP endpoint expects a separate service at `http://localhost:5001/predict` by default.

## Coding Style

Use four spaces for Java indentation, PascalCase for types, and lower camelCase for methods and fields. Follow existing role suffixes such as `Controller`, `Service`, `Repository`, and `Dto`. Match surrounding formatting and keep request handling in controllers and business rules in services.

## Testing

Use JUnit 5 and follow the controller tests' `@WebMvcTest`, MockMvc, and Mockito patterns. Name controller tests after the class under test, such as `PostControllerTest`, and run a focused class with `bash mvnw -Dtest=PostControllerTest test`. Cover relevant success and failure responses when changing endpoint behavior. `MindfulApplicationTests` loads the full Spring context. The Maven build defines no coverage threshold.

## Commits and Pull Requests

Recent commits use short, plain-language subjects. Keep each subject specific to the change. In pull requests, summarize the behavior and affected endpoints, link an issue when available, and report the tests run. Include example requests and responses when the API contract changes.
