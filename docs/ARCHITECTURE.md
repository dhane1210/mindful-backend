# Backend Architecture

One Maven module and one Spring Boot application contain six business modules. Public Java APIs exchange IDs and immutable projections. Repositories, JPA entities, and HTTP adapters stay internal to their owner.

| Module | Responsibilities and public API |
| --- | --- |
| accounts | Authentication, identity, doctor profiles and ranking. Expose account lookups, active doctor profiles for a set of IDs, and synchronous community-creation ranking credit. |
| scheduling | Hospitals, affiliations, slots, and appointments. Expose distinct doctor IDs with future available slots. |
| community | Membership, content, uploads, chat, and meetings. Expose community lookup, membership, and member count queries. |
| assessments | Quiz processing and persistence. Initially internal. |
| analysis | Flask integration and NLP results. Expose caller-owned verified summaries and community aggregates. |
| doctorportal | Compose doctor statistics, patient rosters, and available-doctor responses. Own the denied doctor-to-patient analysis route. No persistence or consumers. |

Scheduling, Community, and Assessments depend on Accounts. Analysis depends on Accounts and Community. Doctor Portal depends on Accounts, Scheduling, and Community. The doctor-to-patient analysis route returns `403` for authenticated callers, so Doctor Portal has no Analysis dependency.

## Doctor routes

Accounts owns `GET /api/doctors/{id}`, `GET /api/doctors/profile/{doctorId}`, `GET /api/doctors/leaderboard`, `POST /api/doctors/{id}/badge`, and `POST /api/doctors/{doctorId}/recalculate-rank`.

Doctor Portal owns `GET /api/doctors/{id}/stats`, `GET /api/doctors/{id}/patients`, `GET /api/doctors/available`, and `GET /api/doctors/{doctorId}/patients/{patientId}/analyses`. It combines Scheduling’s available doctor IDs with Accounts’ active profiles and builds rosters and statistics from Community membership queries.

## Verification

Run `bash ./mvnw -B -Dtest=ModuleArchitectureTest test` from `mindful/` on Java 17. The test checks the exact six closed modules and declared dependency graph, verifies module boundaries and cycles, and checks that every production class belongs to a module or the application bootstrap. Bootstrap contains the application entry point, shared mapper configuration, and demo wiring. Cross-module calls, including demo calls, use public module APIs.

The application still uses one MySQL database and synchronous calls. Cross-module references use scalar IDs with the existing physical foreign keys. See [Database](DATABASE.md) and [Testing](TESTING.md).
