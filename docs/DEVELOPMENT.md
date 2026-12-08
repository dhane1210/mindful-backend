# Development Workflow

## Current checkout

Open `mindful/pom.xml` in IntelliJ and use JDK 17 for the project, Maven runner, and application configuration. From `mindful/`, run `bash ./mvnw test` for fast checks or `bash ./mvnw verify` for the full suite. Full verification requires Docker and starts its own MySQL 8.0.44 containers. See [Testing](TESTING.md) for commands and reports. For local application development, start MySQL separately and use `bash ./mvnw spring-boot:run`. The app defaults to port 8080 and uses an uploads folder relative to its working directory.

## Local MySQL with Compose

Set `JAVA_HOME` to a JDK 17 installation and put its `bin` directory first on `PATH`. From `mindful/`, confirm that `bash ./mvnw -v` reports Java 17 and Maven 3.9.10.

Create a private root `.env` with `MYSQL_USER`, `MYSQL_PASSWORD`, and `MYSQL_ROOT_PASSWORD`. Set `MYSQL_PORT` if port 3306 is occupied. Git ignores `.env` and `.env.*` files. From the repository root, run `docker compose up -d --wait`. MySQL binds to loopback and initializes `mindfuldb`.

For Maven or IntelliJ, set `SPRING_DATASOURCE_URL` to `jdbc:mysql://127.0.0.1:<port>/mindfuldb?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`. Use these JDBC options for the local Compose database. Set `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` to the local MySQL application user's credentials and set `JWT_SECRET` to a locally generated value such as the output of `openssl rand -hex 32`. Compose reads the root `.env` for interpolation. Supply the Spring settings separately to the JVM process. Use `mindful/` as the IntelliJ run configuration's working directory. Configure the NLP URL separately as needed.

### Optional backend container

Add `JWT_SECRET` to the private root `.env` when running the backend container. Use a stable 32-byte hexadecimal key generated with `openssl rand -hex 32`. The MySQL-only workflow needs no JWT setting. Keep environment files private and avoid sharing expanded `docker compose config` output or container environment dumps.

Run these commands from the repository root:

```bash
docker network inspect mindful-network >/dev/null 2>&1 || docker network create mindful-network
docker compose --profile backend build --pull backend
docker compose --profile backend up -d --wait
docker compose --profile backend ps
curl -fsS http://127.0.0.1:8080/api/hospitals
docker compose --profile backend logs --tail=100 backend mysql
docker compose --profile backend down
```

Use `BACKEND_PORT` to change the loopback port if IntelliJ or another service already uses 8080. The backend connects to `mysql:3306` inside Compose regardless of `MYSQL_PORT`. The MySQL health check verifies application-account access and the backend health check exercises the database-backed hospital endpoint. Flyway retries its initial connection during a simultaneous restart. Spring handles SIGTERM with graceful shutdown.

Normal shutdown and container recreation preserve the `mysql-data` and `upload-data` volumes. The latter is mounted at `/app/uploads` and writable by UID and GID 10001. Repository images and host JVM uploads stay outside the image and container volume. If startup reports a storage error, check the volume owner and search permissions on each directory. Restore the correct ownership on an existing volume before restarting. Keep the secure directory and symlink checks enabled. If MySQL remains unhealthy after a password change, verify the original credentials against the existing volume. The MySQL image only provisions credentials when initializing an empty data directory.

The backend profile needs the external Docker network `mindful-network` even when NLP is offline. Create it before starting the backend container. See [MentalBERT integration](#mentalbert-integration) for setup and verification.

Use the separate [synthetic demo workflow](#synthetic-demo-environment) to seed fixtures through the host JVM. The backend profile uses the ordinary database and does not enable demo seeding.

### Task 3.3 verification results

Java 17, Maven Wrapper 3.9.10, and disposable MySQL 8.0.44 passed `bash ./mvnw -o -B clean package` with 56 tests and zero failures, errors, or skips. Maven produced an executable JAR and the resolved application dependency tree matched Task 3.2. The ordinary MySQL-only Compose project reached healthy status without a JWT setting and served the host JVM used for the regression suite.

The container initialized an empty database through Flyway and passed Hibernate validation. The normalized physical DDL matched all 18 application tables and the sole successful V1 history entry retained checksum `1586210760`. The Docker rebuild reused its Maven download cache after a Java source change. Synthetic private environment files placed in the build directory and application resources directory were excluded from the JAR.

The backend ran as UID and GID 10001 with no effective capabilities and no-new-privileges enabled. Real HTTP checks covered sign-in, bearer authentication, private image upload, replacement, cleanup, and symlink rejection.

The original live image checks returned HTTP 401 for outsiders and symlinked files because Tomcat redispatched the controller's 403 and 404 to `/error`, where Spring Security rejected the internal dispatch. MockMvc observed the original statuses without that redispatch. The image controller now returns these statuses directly with empty bodies. A real HTTP regression test checks bearer authentication, outsider rejection, symlink rejection, an authorized read, and a direct unauthenticated request to `/error`. All 57 tests passed after the correction, and a Compose smoke check confirmed the live statuses.

Restarting the stack and recreating both containers preserved the account, post, uploaded image bytes, physical schema, and Flyway history. The backend started with Flask offline. A synthetic Flask stub bound to the Linux Docker host gateway answered an analysis request that was still in flight when Compose sent SIGTERM. The request completed and Spring closed its database pool. Image configuration, layer history, and service logs contained none of the generated verification credentials.

The host JVM seeded the isolated demo database and served a demo login across restart. The container rejected a non-loopback JDBC URL even with the correct demo catalog and account, before Flyway ran.

### One-time administrator provisioning

The Spring Compose service passes `MINDFUL_ADMIN_ENABLED`, `MINDFUL_ADMIN_EMAIL`,
`MINDFUL_ADMIN_USERNAME`, and `MINDFUL_ADMIN_PASSWORD` at runtime. Provisioning is
disabled by default. Use a fresh identity and a unique password of at least
16 trimmed characters and no more than 72 UTF-8 bytes. See
[Mindful frontend local setup](../../Final_Project_FrontEnd/README.md#rebuild-and-provision-a-local-administrator-once)
for the exact Task commands. After the first successful start, clear the
provisioning values and recreate the Spring container with provisioning off.
Keep the existing database volume so the administrator stays available.

The administrator can review pending doctor registrations and the registered
patient and doctor directory. Approval and rejection act only on pending
doctors. A competing or stale decision returns HTTP 409. The administrative
responses omit clinical information and password hashes.

### Hospital directory and clean startup

Normal startup applies Flyway without seeding hospitals or other business
records. The administrator can add and edit hospitals in Mindful under
**Hospitals**. The page uses the existing `GET /api/hospitals`,
`POST /api/hospitals`, and `PUT /api/hospitals/{id}` endpoints. Spring refreshes
the Redis-backed directory after writes. The UI leaves deletion unavailable
because the existing endpoint has no explicit handling for linked scheduling
records.

Flyway V2 allows doctor licenses and specialties to be absent. The API treats
the old registration placeholder pair as missing details and keeps the stored
values intact. Existing hospital rows and all other business records are
preserved. Use the separate demo profile for synthetic records.

## MentalBERT integration

Run these commands with Docker Compose, JDK 17, and the pinned model snapshot
already cached. The two projects share only the external Docker network.
Create it once. MySQL and Redis use the backend project network.

```bash
docker network inspect mindful-network >/dev/null 2>&1 || docker network create mindful-network
export NLP_REPO="$HOME/IdeaProjects/Mindful-ML/mindful-nlp-service"
export MINDFUL_HF_MODEL_CACHE="${HF_HUB_CACHE:-${HF_HOME:-${XDG_CACHE_HOME:-$HOME/.cache}/huggingface}/hub}/models--Dhanesha--mindful-mentalbert"
export MINDFUL_UID="$(id -u)" MINDFUL_GID="$(id -g)"
docker compose --project-directory "$NLP_REPO" up -d --build --wait --wait-timeout 90
curl -fsS http://127.0.0.1:5001/health
export NLP_SERVICE_ALLOWED_PREDICTIONS=ADHD,Addiction,Anxiety,Bipolar,Depression,EatingDisorder,Loneliness,Normal,OCD,PTSD,Schizophrenia,Stress,Suicidal
```

For host Java, start MySQL with `docker compose up -d --wait mysql` and
use the datasource and JWT settings above. Export
`NLP_SERVICE_URL=http://127.0.0.1:5001/predict` and start Maven or IntelliJ
with the same environment. For containerized Java, unset `NLP_SERVICE_URL`
to use `http://nlp:5001/predict`, then run
`docker compose --profile backend up -d --build --wait` from this repository.
Stop the host JVM first or set `BACKEND_PORT` to a different loopback port.
Use a disposable Compose project and database for smoke checks.

The NLP container publishes port 5001 on loopback for the host JVM. To
stop, restart or rebuild NLP independently, use the following commands.
Spring Boot can start while NLP is stopped.

```bash
docker compose --project-directory "$NLP_REPO" stop nlp
docker compose --project-directory "$NLP_REPO" up -d --wait --wait-timeout 90 nlp
docker compose --project-directory "$NLP_REPO" restart nlp
docker compose --project-directory "$NLP_REPO" up -d --build --wait --wait-timeout 90 nlp
```

Run `docker compose --profile backend restart backend` to restart only
Java. Run `docker compose --profile backend down` from the backend
repository and `docker compose --project-directory "$NLP_REPO" down` to
shut down each project separately. The external network is shared and
survives either shutdown.

### Authenticated smoke check

Set `PORT` to the Java HTTP port and run from the backend repository with
`curl` and `jq`. Use a fresh disposable database or choose fresh addresses
before repeating registration against the same database.

```bash
PORT=8080
api="http://127.0.0.1:$PORT/api"
password="$(openssl rand -hex 16)"
suffix="$(openssl rand -hex 6)"
json() { curl -fsS -H 'Content-Type: application/json' "$@"; }
token() {
    local email="$1-$suffix@manual.test"
    json -d "$(jq -nc --arg u "$1-$suffix" --arg e "$email" --arg p "$password" '{username:$u,email:$e,password:$p}')" "$api/auth/register" >/dev/null
    json -d "$(jq -nc --arg e "$email" --arg p "$password" '{email:$e,password:$p}')" "$api/auth/login" | jq -er .token
}
owner="$(token owner)"
outsider="$(token outsider)"
blog="$(json -H "Authorization: Bearer $owner" -d '{"title":"Synthetic smoke test","content":"I felt nervous before a presentation, then relaxed after it ended."}' "$api/blogs" | jq -er .id)"
request="$(jq -nc --argjson id "$blog" '{sourceId:$id,contentType:"BLOG"}')"
analyze() { json -H "Authorization: Bearer $owner" -d "$request" "$api/nlp/analyze"; }
result="$(analyze)"
id="$(jq -er .id <<<"$result")"
label="$(jq -er '.prediction | strings' <<<"$result")"
[[ ",$NLP_SERVICE_ALLOWED_PREDICTIONS," == *",$label,"* ]]
jq -e '.confidenceScore | numbers | . >= 0 and . <= 1' <<<"$result"
json -H "Authorization: Bearer $owner" "$api/nlp/$id" | jq -e --arg label "$label" '.prediction == $label'
curl -sS -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $outsider" "$api/nlp/$id"
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -N -u "$MYSQL_USER" mindfuldb' \
    <<<"SELECT id, prediction FROM nlp_results WHERE source_id=$blog AND content_type='BLOG';"
```

Expect outsider HTTP 404 and a single row with `v1:<label>:<64 hex digits>`.
Repeat the SQL check immediately after the outage request below and confirm
the row count is still one. Apply the same project selector to all backend
Compose commands if you used a disposable project name.

```bash
docker compose --project-directory "$NLP_REPO" stop nlp
curl -sS --max-time 15 -w '\n%{http_code}\n' -H 'Content-Type: application/json' \
    -H "Authorization: Bearer $owner" -d "$request" "$api/nlp/analyze"
json -H "Authorization: Bearer $owner" "$api/nlp/$id" | jq -e --arg label "$label" '.prediction == $label'
# Repeat the SQL check here.
docker compose --project-directory "$NLP_REPO" up -d --wait --wait-timeout 90 nlp
analyze | jq '{id, prediction, confidenceScore}'
```

Expect a sanitized HTTP 502 during the outage and a fresh result after
recovery with the same Spring Boot process and bearer token. Repeat through
the other Java runtime.

### Task 7.4 verification

Host Java and the Compose backend both classified the synthetic blog as
`Anxiety` using the pinned offline MentalBERT revision. MySQL stored signed
results, and only the owners could retrieve them. Live Tomcat initially
returned HTTP 401 for an outsider read because Spring Security intercepted the
error redispatch. Analysis now returns the intended status directly, and a
real HTTP regression covers the 404.

Stopping the NLP project produced empty HTTP 502 responses from both Java
runtimes and no new result rows. Previous signed results remained readable.
Starting NLP again restored analysis in both runtimes without restarting them.
The backend also started with NLP stopped. Docker inspection showed MySQL
and Redis only on the backend project network, and separate project shutdowns
preserved `mindful-network`. The disposable database retained the successful
V1 entry with checksum `1586210760`. Java 17 passed 61 tests, including
the new live HTTP regression and the six-module architecture check. All five
Python tests passed.

## Optional Redis hospital directory cache

The backend defaults to MySQL-only operation. Enable the Scheduling cache to store the public `GET /api/hospitals` list as JSON in Redis. The list expires after 60 seconds by default. Hospital detail requests continue to query MySQL.

From the repository root, start MySQL and Redis and check Redis readiness:

```bash
docker compose --profile redis up -d --wait
docker compose --profile redis exec redis redis-cli PING
```

For Maven or IntelliJ, keep the standard datasource settings and set `MINDFUL_HOSPITAL_CACHE_ENABLED=true`. Spring uses `localhost:6379` by default. If you changed the published `REDIS_PORT` in the root `.env`, set `SPRING_DATA_REDIS_PORT` to the same value in the JVM environment. For the optional Compose backend, set `MINDFUL_HOSPITAL_CACHE_ENABLED=true` in the root `.env` and run `docker compose --profile redis --profile backend up -d --build --wait`. The Compose backend connects to `redis:6379` on the Compose network.

Use `MINDFUL_HOSPITAL_CACHE_TTL` to set a positive duration such as `30s` or `2m`. The JVM settings `SPRING_DATA_REDIS_CONNECT_TIMEOUT` and `SPRING_DATA_REDIS_TIMEOUT` each default to `250ms`. After a successful hospital write commits, Scheduling evicts the list. During an outage, MySQL serves requests and remains the source of truth. If eviction fails during the outage, an older entry can be served on recovery until its remaining TTL expires.

To reproduce fallback while the app is running:

```bash
docker compose --profile redis stop redis
curl -fsS http://127.0.0.1:8080/api/hospitals
docker compose --profile redis up -d --wait redis
```

From `mindful/`, run `bash ./mvnw -B -Dit.test=HospitalDirectoryCacheIT verify` on Java 17 to exercise the cache with disposable MySQL and Redis containers.

### Task 6 measurements

A Java 17 backend served 40 sequential loopback requests per scenario against the same disposable MySQL 8.0.44 database with three seeded hospitals. Timings use the median from request start through receipt of the response body over a reused HTTP connection. Counts use Hibernate SQL output for each request, excluding startup and health traffic. The baseline printed each SQL statement twice through separate log outputs, so each pair was counted once. The Redis miss run cleared the directory key before each timed request.

| Scenario | MySQL SELECTs per request | Median response time |
| --- | ---: | ---: |
| List before caching | 1 | 4.594 ms |
| Detail before caching | 1 | 3.348 ms |
| List with Redis miss | 1 | 8.451 ms |
| List with warm Redis hit | 0 | 3.676 ms |
| Detail with Redis enabled | 1 | 7.813 ms |
| List with Redis stopped | 1 | 256.688 ms |

The warm list hit removed the MySQL query. The stopped-container result includes the Redis command timeout before fallback. These timings come from one local run with separate JVMs and show the cost of each path on that setup. The schema-only MySQL dumps before and after the Redis-enabled run matched, and Flyway retained the successful V1 entry with checksum `1586210760`.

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

Sign in at `POST /api/auth/login` with `rowan@mindful-demo.test` or `mira@mindful-demo.test` using the configured user password, or `doctor@mindful-demo.test` using the configured doctor password. Explore the Evening Reset Circle, its discussion and chat, and its check-in meeting. Rowan has a pending appointment at Silver Fern Clinic, and the doctor has a second open slot. If you need an administrator, use the separate secure provisioning flow and disable it after its first successful startup.

Fixture data is installed once. Normal restarts preserve edits and stored passwords, including when the configured seed password values change. Changes to reserved identity fields can cause startup to report a collision. Start one backend for the first startup on a fresh demo volume so the demo fixtures and optional administrator loader can complete. The fixture lock covers demo seeding and needs two database connections. Runtime NLP requests still require a configured Flask service and valid result provenance.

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
