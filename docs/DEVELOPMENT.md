# Development Workflow

## Current checkout

Open `mindful/pom.xml` in IntelliJ and use JDK 17 for the project, Maven runner, and application configuration. From `mindful/`, use `bash ./mvnw test` or `bash ./mvnw spring-boot:run`. The current full-context test and app require MySQL. The app defaults to port 8080 and uses an uploads folder relative to its working directory.

## Local MySQL with Compose

Set `JAVA_HOME` to a JDK 17 installation and put its `bin` directory first on `PATH`. From `mindful/`, confirm that `bash ./mvnw -v` reports Java 17 and Maven 3.9.10.

Create a private root `.env` with `MYSQL_USER`, `MYSQL_PASSWORD`, and `MYSQL_ROOT_PASSWORD`. Set `MYSQL_PORT` if port 3306 is occupied. Git ignores `.env` and `.env.*` files. From the repository root, run `docker compose up -d --wait`. MySQL binds to loopback and initializes `mindfuldb`.

For Maven or IntelliJ, set `SPRING_DATASOURCE_URL` to `jdbc:mysql://127.0.0.1:<port>/mindfuldb?useSSL=false&serverTimezone=UTC`. Set `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` to the local MySQL application user's credentials and set `JWT_SECRET` to a locally generated value such as the output of `openssl rand -hex 32`. Compose reads the root `.env` for interpolation. Supply the Spring settings separately to the JVM process. Use `mindful/` as the IntelliJ run configuration's working directory. Configure the NLP URL separately as needed.

An optional Compose profile runs the Java 17 app image, connects by database service name, waits for MySQL health, and uses separate database and upload volumes. Pin the same MySQL image for development and integration tests. Add a separate local Prometheus and Grafana profile after module stabilization. Consider Redis only after measuring a suitable public read workload.

## Git

Use `develop` for integration and `main` for stable releases. Branch from develop for short tasks and target develop for their PRs. Target main for release PRs. Use focused imperative commits and require green CI on both targets when configured. See [AGENTS.md](../AGENTS.md) for approval and Git operation rules.
