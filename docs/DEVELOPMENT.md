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

## Synthetic demo environment

Use Java 17 and start the standalone demo MySQL service from the repository root. It uses the `mindful-demo` Compose project, its own named volume, and host port 3307 unless you set `DEMO_MYSQL_PORT`. The MySQL image provisions the `mindful_demo` database account against the demo catalog.

```bash
cp demo.env.example .env.demo
```

Fill in the blank values in the ignored `.env.demo` file using private secrets. Use `openssl rand -hex 32` for `JWT_SECRET`. Use distinct demo passwords with at least 16 characters after trimming and at most 72 UTF-8 bytes. Use shell-compatible values or quotes because the Maven commands source this file. Then run:

```bash
docker compose --env-file .env.demo -f compose.demo.yaml -p mindful-demo up -d --wait

set -a
source ./.env.demo
set +a
export SPRING_PROFILES_ACTIVE=demo MINDFUL_DEMO_ENABLED=true
export SPRING_DATASOURCE_USERNAME=mindful_demo
export SPRING_DATASOURCE_PASSWORD="$DEMO_MYSQL_PASSWORD"
export SPRING_DATASOURCE_URL="jdbc:mysql://127.0.0.1:${DEMO_MYSQL_PORT:-3307}/mindful_demo?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
(cd mindful && bash ./mvnw spring-boot:run)
```

For IntelliJ, use JDK 17 and the `mindful/` working directory. Set the same Spring variables, `JWT_SECRET`, `MINDFUL_DEMO_USER_PASSWORD` and `MINDFUL_DEMO_DOCTOR_PASSWORD` in a private run configuration. Demo seeding requires both the profile and the explicit flag. Flyway must use the application datasource. Use the standard startup configuration for ordinary development.

Sign in at `POST /api/auth/login` with `rowan@mindful-demo.test` or `mira@mindful-demo.test` using the configured user password, or `doctor@mindful-demo.test` using the configured doctor password. Explore the Evening Reset Circle, its discussion and chat, and its check-in meeting. Rowan has a pending appointment at Silver Fern Clinic, and the doctor has a second open slot. The standard hospital loader still supplies three default hospitals on a fresh database. If you need an administrator, use the separate secure provisioning flow and disable it after its first successful startup.

Fixture data is installed once. Normal restarts preserve edits and stored passwords, including when the configured seed password values change. Changes to reserved identity fields can cause startup to report a collision. Start one backend for the first startup on a fresh demo volume so the existing hospital and optional administrator loaders can complete. The fixture lock covers demo seeding and needs two database connections. Runtime NLP requests still require a configured Flask service and valid result provenance.

### Reset the disposable demo database

Stop the backend, then inspect the demo project from the repository root:

```bash
docker compose --env-file .env.demo -f compose.demo.yaml -p mindful-demo ps -a
docker volume inspect mindful-demo_demo-mysql-data
```

Confirm that the project and volume are the disposable demo resources and that their contents can be discarded. Remove the demo database volume, recreate the service, and run the same backend startup commands:

```bash
docker compose --env-file .env.demo -f compose.demo.yaml -p mindful-demo down --volumes
docker compose --env-file .env.demo -f compose.demo.yaml -p mindful-demo up -d --wait
```

Resetting deletes all data in that demo database and refreshes appointment and meeting dates on the next seed. It also applies the current demo account passwords. Use the same Compose file and explicitly selected demo project for every reset.


### Task 3.2 verification results

Java 17 and disposable MySQL 8.0.44 passed the full Maven build with 56 tests and zero failures, errors, or skips. The normalized 18-table DDL, V1 file and recorded checksum, and resolved Maven dependency tree matched Task 3.1.

Default startup, the profile alone, and the opt-in flag alone inserted zero demo fixtures. The database guard rejected a wrong catalog and separate Flyway connection settings before migration. A late meeting insert failure rolled back the entire fixture graph, including scheduling and chat. A reserved identity collision stopped startup without appending fixtures. A successful retry seeded the expected records, and parallel seed attempts left one dataset and released the advisory lock.

The demo user, doctor, and separately provisioned administrator could sign in. The appointment, availability, chat, and meeting endpoints returned the seeded records. Restart preserved an edited post, unrelated hospital, generated IDs, scheduling dates, and password hashes, even with a changed seed password. Startup generated zero Flask requests and zero NLP results.
