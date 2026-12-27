# Working on Obliko

- Write repository documentation in English.
- Make changes on a topic branch and submit them in a pull request targeting `main`.
- Start with the [PRD](docs/PRD.md) and the acceptance criteria for the task. Check changes to entities, relationships, and calculations against the [data model](docs/DATA_MODEL.md).
- Record product and architecture decisions in the repository. Mark open questions explicitly. When agreed behavior changes, update the relevant specification alongside the code.
- The first client uses Kotlin, Jetpack Compose, and Room on Android. Android schedules sync with WorkManager. The backend uses TypeScript, Hono, Cloudflare Workers, and D1. Use Firebase Authentication for sign-in and describe the HTTP API contract in OpenAPI. The PRD defines the development phases and stack.
- Android reads from Room and supports core workflows offline. When implementing sync, persist each local change and its outbox operation atomically. Check versions on server writes and support retries by operation ID.
- Store money in integer kopecks. Scope queries to the record owner and account for deletion state. On the server, derive the owner from the verified token.
- Keep secrets out of Git. Exclude tokens, email addresses, amounts, notes, financial records, and request bodies from telemetry.
- Version Room and D1 migrations. Add automated coverage for financial calculations, relationship integrity, user isolation, and sync retries when a change affects those behaviors.
- For Android changes, run `./gradlew testDebugUnitTest assembleDebug lintDebug` in `android/` and review exported Room schemas. For Worker changes, run `npm ci`, `npm run typecheck`, `npm test`, and `npm run build` in `backend/`. The build is a local dry run.
- Before completing a change, check it against the acceptance criteria, run relevant checks, and record what you verified.
