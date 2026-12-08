# Database Design

The Task 2.5 MySQL 8.0.44 schema contains 18 InnoDB application tables with `utf8mb4_0900_ai_ci` collation. The table below describes their planned module owners and physical relationships. Foreign keys use MySQL’s default restrictive update and delete actions.

| Owner | Tables and relationships |
| --- | --- |
| Accounts | `users`, `doctor_profiles`, `doctor_badge_history`. Profiles share the user primary key. Badge history references profiles. |
| Scheduling | `hospitals`, `doctor_hospitals`, `availability_slots`, `appointments`. Affiliations and slots reference `users` for doctors and `hospitals` for hospitals. Appointments reference `users` for both patient and doctor, `hospitals`, and a nullable unique `availability_slot_id`. |
| Community | `communities`, `community_members`, `posts`, `blog`, `comments`, `reactions`, `chat_messages`, `meetings`, `meeting_attendees`. Communities optionally reference their creator in `users`. Membership joins communities and users with a composite key. Posts require an author and community, while blog entries allow either reference to be null. Comments require a post and author and optionally reference a parent comment. Reactions require a user and have nullable post and comment references. Meetings require a community and a host in `users`. Attendees have a generated primary key and reference meetings and users. Reactions have separate unique keys on `(post_id, user_id)` and `(comment_id, user_id)`. Chat stores scalar user and community IDs without foreign keys. |
| Assessments | `quiz_results.user_id` is a nullable foreign key to `users.id`. |
| Analysis | `nlp_results` optionally references users and communities. Source ID and type describe the analyzed content without a source foreign key. |
| Doctor portal | No tables. |

## Flyway baseline

Flyway V1 reproduces the 18 application tables from the reviewed physical schema. Spring Boot applies it before Hibernate validates the JPA mappings. Flyway records migration metadata in `flyway_schema_history`. The application explicitly enables validation on migrate and disables automatic baselining and Flyway clean. Treat V1 as immutable after review. Use a new versioned migration for each approved schema change.

The normalized comparison preserves column definitions, keys, index and constraint names, referential actions, engine, and collation. It omits the current auto-increment counter and Flyway's history table. See [Development](DEVELOPMENT.md) for capture commands and existing database adoption.

The [synthetic demo environment](DEVELOPMENT.md#synthetic-demo-environment) inserts its fixtures after V1 and the existing startup loaders. It uses the existing tables and runs the fixture writes in one transaction under a MySQL advisory lock. Reserved demo identities identify an installed dataset. Restarts preserve existing records and password hashes. A partial identity collision aborts initialization and requires review or a disposable database reset. Demo startup creates zero NLP results.

Keep test fixtures isolated. Preserve foreign keys during scalar-ID mapping. Introduce database improvements only through separately approved migrations. See [Architecture](ARCHITECTURE.md).

### NLP prediction provenance debt

Task 2.3 stores a versioned authentication code and label together in the existing prediction column. A future dedicated representation could store the label, signature, signature version, and key identifier separately. Verify existing signatures with a trusted historical key before converting any row. Install a dedicated NLP signing key with continuity for existing signatures before rotating a JWT key used as the fallback. Historical rows with unverified provenance must remain inaccessible.

### Legacy cancelled appointments

Current cancellation clears the slot foreign key. Imported cancelled appointments can retain a slot reference, and the unique key can block rebooking. Before adopting a database with historical data, review the count from `SELECT COUNT(*) FROM appointments WHERE status = 'CANCELLED' AND availability_slot_id IS NOT NULL`. Any data correction requires separate approval.
