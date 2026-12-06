# Backend Architecture

One Maven module and one Spring Boot application contain six business modules. Public Java APIs exchange IDs and immutable projections. Repositories, JPA entities, and HTTP adapters stay internal to their owner.

| Module | Responsibilities and public API |
| --- | --- |
| accounts | Authentication, identity, doctor profiles and ranking. Expose account and doctor lookups and synchronous community-creation ranking credit. |
| scheduling | Hospitals, affiliations, slots, and appointments. Expose distinct doctor IDs with future available slots. |
| community | Membership, content, uploads, chat, and meetings. Expose community lookup, membership, and member count queries. |
| assessments | Quiz processing and persistence. Initially internal. |
| analysis | Flask integration and NLP results. Expose analysis summaries by user and counts and prediction distributions by community. |
| doctorportal | Compose doctor statistics, patient and analysis views, and available-doctor responses. No persistence or consumers. |

Scheduling, community, and assessments depend on accounts. Analysis depends on accounts and community. Doctor portal depends on accounts, scheduling, community, and analysis. Keeping provisioning and doctor profiles together avoids mutual dependencies. Composing availability and patient views in doctor portal keeps provider dependencies one-way.

## Migration

Establish green Java 17, schema, and HTTP baselines first. Extract accounts, then scheduling, community and assessments, then analysis and doctor portal. Introduce compatible Spring Modulith verification at the first extraction. Limit any temporary legacy allowances to named dependencies, then remove them before final closed-module verification.

Task 5.1 verifies the closed Accounts module in the fast Maven suite. The test records existing references from legacy packages to Accounts internals by class pair so the list can shrink as each consumer moves. Task 5.2 verifies Scheduling as a closed module depending on Accounts. Scheduling owns the availability query and the existing doctor controller composes its result until Doctor Portal is extracted. Task 5.3 verifies Community as a third closed module. The existing NLP service and doctor controller use Community read APIs. Task 5.4 verifies Assessments as the fourth closed module. It owns quiz persistence and uses Accounts for caller identity. Task 5.5 verifies Analysis as the fifth closed module. Its public summaries and community aggregates are restricted to the caller’s verified results. The final verification must cover all six closed modules and all business code.

Replace cross-owner JPA references with scalar IDs in small steps. Keep physical foreign keys, existing transaction boundaries, synchronous calls, and HTTP behavior apart from documented fixes. See [Database](DATABASE.md) and [Testing](TESTING.md).
