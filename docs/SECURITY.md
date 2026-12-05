# Security Assessment and Release Gate

Track security separately from package migration. Findings need source evidence, verification with synthetic data, severity, and an owner. Fix confirmed critical issues before major module moves or public deployment. Document intentional access changes and add regression checks for allowed and denied requests.

## Review priorities

- Check Spring Security route order and the intended doctor, hospital, and admin permissions. Verify object ownership for appointments, patient analyses, chat, and uploads.
- Review registration roles, startup admin provisioning, JWT signing and validation, and committed credentials. Store local credentials outside Git.
- Trace sensitive inputs through persistence and Flask. Keep patient identifiers, request bodies, and tokens out of metrics and traces. Limit future management endpoints to local or internal access.

These are review targets. The authorization and runtime evidence is still pending. Use the actual filter chain with synthetic users and records.

## Public release

Review supported framework and Java versions and scan resolved direct and transitive dependencies for vulnerabilities. Record findings and dispositions. Obtain separate approval for any framework upgrade. Confirm critical fixes and green CI before releasing from `main`. See [Testing](TESTING.md) and [PLANS.md](../PLANS.md).
