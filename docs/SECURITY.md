# Security Assessment and Release Gate

Track security separately from package migration. Findings need source evidence, verification with synthetic data, severity, and an owner. Fix confirmed critical issues before major module moves or public deployment. Document intentional access changes and add regression checks for allowed and denied requests.

## Review priorities

- Check Spring Security route order and the intended doctor, hospital, and admin permissions. Verify object ownership for appointments, patient analyses, chat, and uploads.
- Review registration roles, startup admin provisioning, JWT signing and validation, and committed credentials. Store local credentials outside Git.
- Trace sensitive inputs through persistence and Flask. Keep patient identifiers, request bodies, and tokens out of metrics and traces. Limit future management endpoints to local or internal access.

These are review targets. The authorization and runtime evidence is still pending. Use the actual filter chain with synthetic users and records.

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
