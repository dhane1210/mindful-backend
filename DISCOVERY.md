# Mindful Backend Discovery

## Workflow map

| Workflow | Current behavior observed in code | What to validate |
| --- | --- | --- |
| Doctor onboarding and appointments | Auth handles registration and login. Admin routes cover doctor approval and rejection. Appointment creation checks the doctor–hospital association and writes to the appointment and availability repositories. Cancellation can release the linked slot. | Walk through pending, approved, and rejected accounts. Confirm who can view and change appointments, which transitions are allowed, and what happens when two users request the same slot. |
| Quiz and NLP | Quiz submission saves a quiz result. NLP analysis forwards submitted text to a separate Flask service, then saves the prediction, confidence, and up to 5,000 characters of the analyzed text. The outbound request occurs before truncation. | Confirm the relationship between quiz results and NLP in the client, who may submit and read analyses, and the expected response when NLP is unavailable. |
| Community participation | Community membership saves a user–community record and checks for duplicates. Posts are saved through the post repository. Chat saves messages, and meetings save attendee state. | Confirm member and moderator permissions, post and attachment visibility, and the client behavior for real-time chat and calls. |

## Dependencies and access

The frontend calls the Spring Boot API with JWT authentication. The backend uses MySQL for persistence, serves uploaded files from a working-directory-relative uploads folder, and calls Flask for NLP predictions. The frontend and Flask implementations are outside this checkout. Ownership, deployed endpoints, and the real-time transport need confirmation from the integration maintainers.

| Data | Observed boundary | Decision or verification needed |
| --- | --- | --- |
| Quiz results | Quiz submission is authenticated by the default filter rule. Results are persisted. | Product owner and backend maintainer to confirm who can read results and for how long. |
| NLP submissions and results | NLP routes require authentication. Request and lookup IDs are passed to the service. Submitted text crosses the Flask boundary and analyzed text is persisted. | Product owner to define visibility and retention. Backend and NLP maintainers to verify ownership enforcement and downstream handling of submitted text. |
| Appointments | The filter permits appointment routes. Controllers and services perform individual identity or ownership checks. | Product owner and backend maintainer to confirm and validate patient, assigned doctor, other doctor, and admin permissions. |
| Chat and uploads | The filter permits chat routes and static upload URLs. | Product owner and frontend maintainer to confirm whether room history and files should be public, member-only, or visible to another defined audience. |

## Verification log

- The test tree contains five controller test classes for auth, blogs, communities, doctors, and posts, plus one full-context test. Coverage of other workflows remains unverified.
- The Maven wrapper invocation needs the explicit path from the module directory, as in `bash ./mvnw test`. In this session the wrapper could not create its temporary directory. Installed Maven initially lacked cached dependencies. A network-enabled retry resolved dependencies and reached compilation, where Java 25 failed with `TypeTag :: UNKNOWN`. The module targets Java 17. No tests or smoke checks reached execution.
- On a JDK 17 environment, use an isolated MySQL database with synthetic fixtures. Hibernate updates the schema, and startup can seed admin and hospital records. Run `mvn -f mindful/pom.xml test` from the root. Record the commit, Java version, database setup, and test counts.
- Record expected and actual HTTP statuses and persistence results for booking and cancellation, duplicate joins, post and chat visibility, meeting attendance, and NLP success and unavailability. Use synthetic accounts for anonymous, authenticated non-owner, record owner, doctor, and admin cases as applicable. Verify actual filter-chain behavior alongside controller slice tests.

## Ranked backlog and exit criteria

| Rank | Decision or work | Proposed owner | Acceptance evidence |
| --- | --- | --- | --- |
| 1 | Confirm privacy and access rules for analyses, quiz results, appointments, chat, and files. | Product owner and backend maintainer | Approved access matrix and representative checks for each role and ownership case. |
| 2 | Establish the Java 17 and disposable MySQL baseline. | Backend maintainer | Recorded test results and a repeatable local setup. |
| 3 | Validate doctor approval, booking conflicts, and appointment transitions. | Product owner, doctor representative, and backend maintainer | Agreed lifecycle and smoke results for success and invalid transitions. |
| 4 | Confirm NLP and real-time integration behavior. | Frontend and NLP maintainers | Service contracts, owners, and observed behavior for dependency outages. |

This ranking is provisional. The project owner should select the next milestone after walkthroughs with user, doctor, and admin representatives. For each walkthrough, capture the user's goal, observed friction, and an acceptance example. Discovery closes when the milestone is agreed, each priority workflow has a verified result or a named blocker, and outstanding decisions have confirmed owners.
