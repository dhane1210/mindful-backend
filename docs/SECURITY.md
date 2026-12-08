# Security Assessment and Release Gate

Track security separately from package migration. Findings need source evidence, verification with synthetic data, severity, and an owner. Fix confirmed critical issues before major module moves or public deployment. Document intentional access changes and add regression checks for allowed and denied requests.

## Review priorities

- Check Spring Security route order and the intended doctor, hospital, and admin permissions. Verify object ownership for appointments, patient analyses, chat, and uploads.
- Review registration roles, startup admin provisioning, JWT signing and validation, and committed credentials. Store local credentials outside Git.
- Trace sensitive inputs through persistence and Flask. Keep patient identifiers, request bodies, and tokens out of metrics and traces. Limit future management endpoints to local or internal access.

Use the actual filter chain with synthetic users and records. The incremental verification results and remaining release work are recorded below.

## Public release

Review supported framework and Java versions and scan resolved direct and transitive dependencies for vulnerabilities. Record findings and dispositions. Obtain separate approval for any framework upgrade. Confirm critical fixes and green CI before releasing from `main`. See [Testing](TESTING.md) and [PLANS.md](../PLANS.md).

## Task 2 increments

Task 2.1 covers accounts and authentication. Subsequent approvals cover route and data authorization (2.2), NLP and chat (2.3), appointments and uploads (2.4), and full regression verification (2.5). Private individual analyses require an explicitly authorized relationship. Where the backend cannot verify one, deny access. Attachment authorization must preserve intentional public image URLs and protect private community attachments. Appointment verification includes concurrent booking and persisted state checks.

## Task 2.1 frontend and deployment contract

- Registration defaults an omitted role to `USER`. Public registration with an administrator or invalid role returns `400`. New ordinary users are active and new doctors require approval.
- Login failures use generic `401` responses. Requests supplying an invalid bearer token receive `401`, including on public routes. Valid authenticated users lacking the required role receive `403`. Doctor approval and rejection return `404` for missing or non-doctor accounts.
- Configure external datasource credentials and set `JWT_SECRET` from `openssl rand -hex 32`. This release reads the hexadecimal key as bytes. Rotate the key across instances together and have clients sign in again.
- For one-time bootstrap set `MINDFUL_ADMIN_ENABLED=true` and supply `MINDFUL_ADMIN_EMAIL`, `MINDFUL_ADMIN_USERNAME`, and `MINDFUL_ADMIN_PASSWORD` externally. Disable provisioning after startup. Provisioning fails on existing identities and reserves the old default email.
- The old default administrator is blocked by default. Prefer provisioning a new administrator and retiring the old identity. To retain the old identity, rotate its password and supply the old password through the external `MINDFUL_ADMIN_LEGACY_PASSWORD` setting for the compatibility check. The existing BCrypt encoder checks once per observed password hash. Review stored administrators, rotate any reused credentials, and restrict or purge historical bootstrap logs according to retention requirements.

## Task 2.1 verification

The full Maven suite passed on Java 17 and disposable MySQL 8.0.44. All 39 tests passed with zero failures, errors, or skips, including the 30 baseline tests.

- Administrator provisioning rejects collisions on either email or username. The integration test verifies that the existing account retains its persisted identity, role, status, and password hash.
- A token issued with a previous signing key receives HTTP `401` through the real filter chain. A token issued with the current key succeeds under the same account.
- Doctor registration rolls back after a synthetic repository persistence failure. The test confirms the user insert is visible inside the transaction before injecting the failure, then checks from outside the transaction that neither account nor profile was retained.
- The legacy administrator fails closed when the compatibility setting is absent, the stored hash is malformed, or the configured old password matches the current hash. Login and bearer access succeed after rotation and fail again when the stored hash changes back to the old password. The compatibility setting must contain the exact historical password because it is the comparison reference. If that value is uncertain, leave the setting unset and provision a different administrator identity.

## Task 2.2 frontend contract

- Hospital list and detail remain public. Hospital create, update, and delete and doctor badge awards require ADMIN. Rank recalculation requires ADMIN or the active doctor who owns the profile.
- Public doctor detail, profile alias, leaderboard, and availability include only active doctors. Missing or inactive profiles return 404. The nested user object in public doctor and rank responses contains id, username, role, and createdAt. The username is the stored display name.
- Private profile and mental-state routes are self-only, including for administrators. The /api/users/me response retains its existing shape. Doctor statistics and patient roster routes are limited to the active doctor named in the URL. Statistics retain community, member, and patient counts and omit totalAnalyses and predictionDistribution.
- Community rosters require current membership or creator status. Both join routes require authentication. The legacy join path returns 403 when its user ID differs from the caller's. Community creation, personal community lists, deletion, and member removal require authentication. The existing creator checks still apply to deletion and removal. Community discovery remains public.
- Meeting attendee rosters require the host or a current participant with a stored attendance record. Leaving ends roster access for a non-host. Meeting creation and participation changes require authentication. Scheduling also requires current membership or creator access to the community. The server uses the authenticated caller as the host on creation and returns the host's display name. Community, meeting, and doctor patient roster entries use the same restricted user fields as doctor discovery.
- Protected routes return 401 for unauthenticated callers and 403 for authenticated callers denied by a role or relationship check. The doctor-to-patient analysis route is closed pending an explicitly authorized relationship in Task 2.3. Other NLP and chat endpoints remain in Task 2.3. Appointment and upload authorization remain in Task 2.4.

The full Java 17 Maven suite passed on disposable MySQL 8.0.44 with 43 tests, zero failures, errors, or skips. The 39-test baseline was retained and four filter-chain integration tests verified discovery, roster relationships, private-route authorization, and database state after denied writes.

## Task 2.3 frontend contract

- NLP and chat requests require a valid bearer token. Missing or invalid authentication returns `401`. A valid caller without the required ownership or room access receives `403`, except that a missing, unverified, or inaccessible individual NLP result returns `404`.
- For `POST /api/nlp/analyze`, send the saved source ID and `contentType` (`POST` or `BLOG`). An omitted type defaults to `POST`. Legacy `userId` and `text` inputs are ignored. The server uses the caller, the saved source text, and the source's recorded community. An optional `communityId` must agree with that association. A missing or soft-deleted source returns `404`, and an invalid source ID returns `400`. Inaccessible sources and community mismatches return `403` before Flask is called.
- Post creation now requires a bearer token. Post and blog creation use the authenticated author and generate a new ID. Remove caller-supplied authors and IDs from creation requests.
- The existing NLP user, community, prediction, and individual-result routes return only verified results belonging to the caller. The user route is self-only. Shared community membership or creator status conveys no permission to see another author's analyses. The doctor-to-patient endpoint remains closed pending a verifiable authorization relationship.
- Use the exact chat room key `community-{communityId}` for room reads and message writes, with a positive decimal ID and no leading zeros. The server derives the community, sender ID, display username, and timestamp. An optional request `communityId` must match the room. Invalid keys, mismatched IDs, and blank or oversized messages return `400`. A well-formed room requires an existing community and either current membership or creator status. Community history is scoped to its canonical room. User history is self-only and includes only messages in rooms the caller can currently access. Removing a member takes effect on subsequent requests.
- Chat rows with missing or contradictory community associations or noncanonical keys are excluded from history. The application leaves historical rows in place and performs no migration or reassociation. Existing canonical rows can still contain sender data supplied under the old API. Socket.IO room admission, event authorization and revocation, and WebRTC signaling authorization require a separate security review. Those transports are outside this backend checkout.

### Flask configuration and historical analysis data

Set `NLP_SERVICE_ALLOWED_PREDICTIONS` to the deployed model's comma-separated, case-sensitive labels. Analysis returns `503` before making a Flask request when the allowlist is empty. Flask receives only the stored source text and must return a JSON object containing a recognized string `prediction` and a finite numeric `confidence` from 0 through 1. Invalid responses, redirects, upstream failures, and timeouts return a generic `502`. The connection and read timeouts default to 2 and 10 seconds and can be configured with `NLP_SERVICE_CONNECT_TIMEOUT_MS` and `NLP_SERVICE_READ_TIMEOUT_MS`.

The Flask model and its tokenizer are outside this checkout. Confirm the model's actual labels and input limits with its maintainers before deployment. This checkout previously sent the full text and stored at most 5,000 characters. The backend now rejects blank or oversized source text with `422` before calling Flask. It sends and stores the same text, up to the existing 5,000-character analysis column limit. The fresh MySQL schema uses `TINYTEXT` for post and blog source text, which imposes a smaller byte limit at source creation. Set a smaller analysis limit with `NLP_SERVICE_MAX_INPUT_CHARACTERS` if the model requires it.

Results created through the protected path carry a versioned authentication code in the existing prediction column. API responses still use the model label. Keep `NLP_RESULT_KEY` stable across instances and deployments. It accepts a 32-byte hexadecimal secret and defaults to the JWT key. If the effective signing key changes, results signed with the previous key become inaccessible. A separate stable key lets JWT rotation proceed independently.

Historical NLP records cannot be migrated or exposed without independently verified provenance. Their owner, source, community, and submitted text were all previously caller-controlled. The API omits unverified records from collections and returns `404` for direct lookups. Existing records stay in the database.

### Task 2.3 verification

The committed baseline passed 43 tests on Java 17.0.21.1 and disposable MySQL 8.0.44. The updated full suite passed 50 tests with zero failures, errors, or skips on a separate fresh schema. The seven new integration tests use the real security filter chain, synthetic records, and a loopback Flask HTTP stub. They verify denied requests leave persisted state intact, rejected source requests never reach Flask, invalid and timed-out Flask responses leave no results, membership removal revokes chat access, and application output excludes the synthetic sensitive markers.

The normalized schema-only dumps of all 18 tables matched after excluding auto-increment counters. The Maven dependency manifest was unchanged.

## Task 2.4 frontend and deployment contract

Booking, patient history, and private doctor scheduling require bearer authentication. Submit the doctor, hospital, and slot IDs. Supply the slot start as the scheduled time or omit it. The caller becomes the patient. Only the assigned active doctor can change status. Completion and no-show require the slot to end (legacy appointments without a slot use the scheduled time). Cancellation retains appointment history and releases reusable slots. Booking conflicts return 409. Transient scheduling lock failures return a generic 503 with Retry-After.

Post image writes require community access, and replacements require the post author. JPEG and PNG are decoded, bounded, and re-encoded. Configure the storage root with `mindful.upload.root`, the exact approved legacy public filenames with `mindful.upload.public-names`, and the limits with `mindful.upload.input-bytes`, `request-bytes`, `output-bytes`, `max-dimension`, and `max-pixels` under that same prefix. Unapproved legacy files require a verifiable live post association and community access.

React should fetch private images with the Authorization bearer header, check the HTTP status, and use an object URL created from the returned blob as the image source. Revoke the object URL on replacement or unmount. Keep JWTs out of URLs. Approved public URLs can still be used directly in an image element.

## Task 2.5 frontend contract

- Comment reads and writes require a bearer token and current access to the post's community. Comment and reaction writes derive the actor from the bearer token. Comment and reaction deletion and blog deletion require ownership. A reply cannot link a comment hierarchy across posts.
- Reaction statistics for live public targets remain public. The optional legacy `userId` query parameter is ignored. The server returns `userReaction` only for the authenticated caller with community access. Individual reaction list routes require community access and contain only the caller's reaction.
- Display-name fields use the stored display name instead of the login email. Anonymous post and blog responses omit the author ID.
- Public meeting discovery returns the numeric meeting and community IDs, schedule, and active status. It excludes the join key, host details, attendee data, and free-text fields that can contain links or credentials. Authorized community members or hosts can fetch full discovery details, and existing current attendees retain authorized detail and roster access. Direct detail requires authentication and a verified relationship. Joining via the backend requires current community access or host status.
- The Flask client limits responses to 16 KiB by default, configurable via `NLP_SERVICE_MAX_RESPONSE_BYTES`. It reads at most the limit plus a single overflow byte before JSON parsing, including for chunked responses. Oversized responses and upstream errors return generic `502` responses.

### Release blockers and deferred verification

Historical application configuration contains literal datasource credentials and JWT signing values, and historical bootstrap code contains a literal administrator password expression. Treat these values as compromised. Before public release, rotate or revoke affected database credentials and JWT keys, invalidate old tokens, and retire or secure the old administrator identity. If NLP results still depend on the old JWT key, resolve access to those results through the approved provenance review before rotation. Review other environments for reuse. Coordinate a separately approved history cleanup with repository administrators, including affected refs, forks, clones, mirrors, caches, and archived logs. Cleanup cannot revoke a copied credential. This task leaves Git history intact.

Task 8.11.3 confirmed those credential categories in the local `university-submission-v1` recovery reference without reproducing their values. The disposable Docker walkthrough used newly generated secrets. Rotation and revocation in any existing environment, retirement or remediation of the legacy administrator, and review of copies of the historical credentials remain public-release actions. Preserve previously verified NLP results with an approved key continuity or re-signing plan before rotating a JWT key used for result signing. Do not continue using a compromised JWT key to preserve older results.

- **React:** Verify private-image fetching and blob URL cleanup, the meeting summary/detail split, and caller-specific reaction state. Deploy only reviewed public image filenames.
- **Python:** Verify real model labels and tokenizer limits, transport security, and downstream retention and logging. The regression suite uses a stub.
- **Socket.IO and WebRTC:** Independently verify room admission, event and signaling authorization, and post-removal revocation before exposing the transports.
- **Legacy scheduling data:** Check imported cancelled appointments with a retained slot reference before exposing their capacity. The unique reference can still block rebooking. A cleanup requires separate data review.
- **Release gate:** Dependency parity establishes compatibility with the original baseline. Review current dependency advisories before public release under the existing release gate.


### Task 2.5 verification

The original baseline at `0f993d6` passed 30 tests. The complete Task 2.5 suite passed 56 tests against the 52-test Task 2.4 regression baseline, with zero failures, errors, or skips. Verification used Java 17, disposable MySQL 8.0.44, temporary image storage, a loopback Flask stub, and the production security filter chain.

The suite verified principal and community checks for comments and reactions, ownership before deletion, public meeting redaction, bounded chunked Flask responses, real HTTP multipart rejection, and private image access and replacement. It induced both an InnoDB deadlock and a lock timeout and verified a generic retry response with unchanged reservation state. Concurrent booking, cancellation followed by rebooking, and cancellation racing with booking are covered.

The original and final normalized schema-only dumps matched across all 18 tables after excluding auto-increment counters. Resolved Maven dependency trees and the dependency manifest matched the original baseline.

## Quiz submission ownership

Task 5.4 binds `POST /api/quiz/submit` to the authenticated account. The request still carries `userId`, which must match the caller. Unauthenticated requests return 401. A missing or mismatched ID returns 403 without storing a result. The integration test checks both denial paths and confirms that a successful submission stores a result for the caller.
