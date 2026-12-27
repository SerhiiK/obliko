# Security boundaries

The local Android build uses a single device profile and an app-private Room database. The manifest disables Android backup. On Android 12 and later, the [data extraction rules](../android/app/src/main/res/xml/data_extraction_rules.xml) also exclude databases from cloud backup and device transfer. Local database encryption and biometric access are open questions. The local profile ID is a storage key only.

## Planned authenticated release

- Firebase Authentication handles email verification, password management, and recovery. Require a verified, allowlisted user for the personal release.
- Use HTTPS. Validate Firebase ID tokens on the Worker, including signature, issuer, audience, expiry, and subject. Derive the owner from the verified subject. Scope reads, writes, foreign keys, operation receipts, and cursors to that owner.
- Test missing, expired, malformed, wrong-project, and unapproved credentials. Verify a valid user cannot read or change another profile’s data. Rate-limit protected endpoints before enabling remote access.
- On profile changes, stop background jobs for the previous owner and isolate the local database, outbox, and cursor. Keep unsent operations recoverable. Define the final sign-out and offline access rules under OQ-06 before enabling authentication.
- Importing the local ledger into an authenticated profile requires an explicit owner choice and a retry-safe import. Verify totals before marking the import complete.

## Data handling

Store runtime secrets in the environment’s secret store. Exclude credentials, request bodies, tokens, amounts, financial records, notes, and email addresses from application logs, crash reports, traces, and CI artifacts. Use synthetic test data. Keep release signing material outside the repository.

See [backup and restore](BACKUP.md) for recovery requirements and [observability](OBSERVABILITY.md) for allowed operational signals.
