# Database Design

This source-derived ownership map covers 18 JPA tables. Verify the physical names, constraints, and delete rules against disposable MySQL before authoring Flyway V1.

| Owner | Tables and relationships |
| --- | --- |
| Accounts | `users`, `doctor_profiles`, `doctor_badge_history`. Profiles share the user primary key. Badge history references profiles. |
| Scheduling | `hospitals`, `doctor_hospitals`, `availability_slots`, `appointments`. Affiliations and slots reference doctors and hospitals. Appointments reference patient, doctor, hospital, and optional slot. |
| Community | `communities`, `community_members`, `posts`, `blog`, `comments`, `reactions`, `chat_messages`, `meetings`, `meeting_attendees`. Membership joins users and communities with a composite key. Content connects authors and communities. Comments reference posts and optional parent comments. Reactions reference users and posts or comments. Meetings connect communities and hosts. Attendees reference meetings and users. Chat stores scalar IDs. |
| Assessments | `quiz_results` references users. Verify the implicit join column. |
| Analysis | `nlp_results` optionally references users and communities. Source ID and type describe the analyzed content. |
| Doctor portal | No tables. |

## Flyway baseline

Capture normalized DDL, indexes, constraints, defaults, and referential actions from the committed backend against disposable MySQL. Check appointment-slot uniqueness, reaction uniqueness, membership keys, and the generated meeting-attendee ID. Record the MySQL version and collation. V1 creates the reviewed schema on an empty database using one Flyway history. Use Hibernate validation after adoption and compare physical metadata in tests.

Use synthetic, opt-in and repeatable demo data outside V1. Keep test fixtures isolated. Preserve foreign keys during scalar-ID mapping. Introduce database improvements only through separately approved migrations. See [Architecture](ARCHITECTURE.md).

### NLP prediction provenance debt

Task 2.3 stores a versioned authentication code and label together in the existing prediction column. During Flyway planning, review a dedicated provenance representation, how to verify existing signatures before any migration, and key continuity across rollout and JWT rotation. Historical rows with unverified provenance must stay inaccessible through any migration.
