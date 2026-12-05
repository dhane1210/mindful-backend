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

## Flyway verification on disposable MySQL

Use a dedicated Compose project and a fresh database for each scenario. Start the app with the Java 17 and datasource settings above. On an empty database, check that Flyway applies V1, Hibernate validates the mappings, and `flyway_schema_history` contains one successful SQL record for version 1. Restart and confirm that the history and schema are identical. Existing startup loaders can write data during app startup.

From the repository root, capture the business schema of each disposable database and compare the output with `diff -u`. Capture the reference using the committed Task 2.5 app on a disposable database.

```bash
bash scripts/capture-mysql-schema.sh mindful-reference mindfuldb > reference.sql
bash scripts/capture-mysql-schema.sh mindful-flyway mindfuldb > migrated.sql
diff -u reference.sql migrated.sql
```

For checksum verification, copy V1 to a temporary directory, append `SELECT 1;` to the copy, and start the app against an already migrated disposable database with `--spring.flyway.locations=filesystem:/absolute/path/to/temporary-directory`. Expect a version 1 checksum mismatch. Start again with the packaged migration and verify that the original history still validates.

## Manual adoption of an existing database

1. Verify the server, database, and Flyway history state. Take a restorable backup and rehearse the procedure on a disposable restored copy. Stop application writers for the approved cutover.
2. Compare the target's physical schema with a freshly migrated V1 database, including table and column definitions, indexes, constraints, and collations. Review the historical NLP and appointment concerns in [Database](DATABASE.md). Stop for review if the schema differs or Flyway history already exists.
3. Use Flyway 10.10.0 with its MySQL module and Connector/J, pointed at the verified database. Supply the URL, user, and password privately. Run the explicit `flyway -baselineVersion=1 -baselineOnMigrate=false -cleanDisabled=true baseline` command. It records version 1 as a baseline without applying the V1 SQL. Keep automatic baselining disabled.
4. Check for one successful version 1 `BASELINE` record and compare schema and business data to the pre-baseline state before starting the application. Start with the standard application configuration and verify that Flyway reports no pending migration and Hibernate validation succeeds. Stop for investigation if any verification fails.

### Task 3.1 verification results

Java 17.0.21.1, Maven Wrapper 3.9.10, and disposable MySQL 8.0.44 passed `bash ./mvnw -B clean package` with 56 tests and zero failures, errors, or skips. The resolved tree added Flyway Core and Flyway MySQL 10.10.0, Jackson TOML 2.17.2, and Gson 2.10.1. Existing dependency versions matched Task 2.5.

Fresh startup created 18 application tables whose normalized DDL matched the committed Task 2.5 backend. Flyway recorded one successful SQL V1 entry. Restart preserved the schema and history, and the MySQL statement log recorded no schema-changing SQL from the app. An edited temporary V1 copy failed with a checksum mismatch before Hibernate startup. The original V1 then started successfully.

The nonempty disposable reference database refused startup without Flyway history. An explicit Flyway baseline at version 1 added a single successful `BASELINE` record and preserved the schema and existing hospital rows. The next startup reported no pending migrations and passed Hibernate validation.
