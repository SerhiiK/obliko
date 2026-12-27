# Product Requirements Document (PRD)

| | |
| --- | --- |
| Project | Obliko — Personal Expense Tracker |
| Target domain | `obliko.app` (selected, registration pending) |
| Version | 0.2 |
| Date | 2026-12-27 |
| Status | Agreed MVP baseline. Detailed rules and open questions are tracked separately. |
| Product owner | Application owner |

## 0. Name and Domain

The product owner selected **obliko.app** as the target domain on December 27, 2026.

- The working app name is **Obliko**.
- The target domain is `obliko.app`.
- Namecheap offered the domain for registration when checked on December 27, 2026. Registration is pending.
- A Ukrainian trademark application for the same name, No. m202605446, was filed on March 20, 2026, in classes 09, 35, and 42, including software. This is a potential risk for public release. [Official Ukrainian IP Office record](https://sis.nipo.gov.ua/uk/search/detail/1910936/).
- Use Obliko as the working name during development. Assess the risk of a rights conflict before public release and change the brand if necessary.

## 1. Product Goal

Build a free Android app for personal use that lets the owner quickly record income and expenses, manage accounts, review transaction history, and analyze spending by category.

The app must work offline, sync with a cloud backend, and let the owner recover their data when switching devices. The architecture must support adding a web client after the Android MVP.

The priorities are ease of daily use, data integrity and privacy, low infrastructure costs, and room to extend the app without a full rewrite.

## 2. MVP Scope

| Area | Decision |
| --- | --- |
| Platform | Native Android app |
| Audience | One owner, with per-user data isolation from the first version |
| Currency | UAH |
| UI languages | Ukrainian and English |
| Transactions | Income and expenses |
| Accounts | Create, edit, archive, or delete accounts while preserving history |
| Categories | Custom categories and subcategories, with two levels |
| Reporting | Expenses by period, category, and account |
| Sync | Offline-first with a cloud backend |
| Authentication | Email and password through Firebase Authentication |
| Transfers between accounts | After the MVP |
| Spending limits and budgeting | After the MVP |
| Web | After the Android MVP |

## 3. Functional Requirements

### FR-01 — Accounts

The user can create and edit Cash, Bank Card, and Other accounts. Each account can have a name, an opening balance, a color, and an icon. The user can view each account’s current balance and history, archive accounts that have history, and delete empty accounts. Archived accounts remain visible in history.

**Proposed rules**

- The current balance equals the opening balance plus income minus expenses.
- Archived accounts retain their history and are unavailable for new transactions.
- Deleting an empty account syncs a tombstone.
- Model transfers explicitly when adding them. Representing a transfer as income and an expense would distort reporting.

**Acceptance criteria**

- An opening balance of UAH 10,000, income of UAH 2,000, and an expense of UAH 750 produce a balance of UAH 11,250.
- Editing or deleting a transaction updates the balance correctly.
- Archiving an account preserves the history of its transactions.

### FR-02 — Categories and Subcategories

The user can create, edit, and delete custom categories and subcategories and choose a color and icon for them.

- The category hierarchy has two levels at most, with categories and subcategories.
- The user can choose a category for a transaction. A subcategory is optional and must belong to the selected category. FR-03 defines when a category is required.
- The proposed behavior for a category referenced by transactions is to archive it and preserve its historical reporting.
- Income categorization and the default categories are open questions.

**Acceptance criteria**

- The user can create Transport, add Fuel as a subcategory, and use Fuel in a transaction.
- The app rejects a third level of nesting.
- Removing or archiving a category preserves financial records.

### FR-03 — Transactions

The user can add, view, edit, and delete transactions.

| Field | Rule |
| --- | --- |
| Type | `INCOME` or `EXPENSE` |
| Amount | A positive integer number of kopecks |
| Account | Required |
| Category | Required for expenses |
| Subcategory | Optional |
| Transaction date | Required. Defaults to the current date. |
| Note | Optional |

The UI language is independent of the value and currency of an entered amount.

**Acceptance criteria**

- The user can add a transaction offline.
- A new transaction appears immediately in the list and updates the local balance.
- The app rejects a transaction with an invalid amount or a missing account.
- Changing a category triggers revalidation of the subcategory.
- Deleting a transaction removes it from balances and standard reports. The deletion syncs to other devices.

### FR-04 — Overview and Reporting

- The home screen shows account balances, expenses and income for the selected period, and recent transactions.
- Reports show spending by category and subcategory and support filtering.
- Transaction history can be filtered by date, type, category, and account.
- Historical reports include archived categories and accounts.
- Calculations exclude deleted transactions.
- Opening balances are excluded from period income.

**Acceptance criteria**

- Report totals match the sum of transactions that meet the selected filters.
- Each subcategory expense contributes once to its parent category’s total.
- Reports are available offline using local data.

### FR-05 — User Profile

- Sign-in uses email and password.
- Password recovery and email verification use email.
- The personal version uses a preapproved account. Public registration is outside the MVP scope.
- Firebase Authentication identifies the user. Cloudflare D1 stores financial records.
- The backend verifies the token and checks ownership of every resource.
- The sign-out policy will define how the app isolates or securely clears local data and sync state.

**Acceptance criteria**

- The approved user can sign in and recover their password.
- The backend denies access to unauthenticated and unapproved users.
- Logs exclude tokens and passwords.

### FR-06 — Sync

- Android uses Room as its offline-first database.
- A local change appears immediately in the UI. The app stores the change and its outbox entry atomically.
- When connectivity returns, the app syncs changes with Cloudflare Workers and D1.
- Retrying an operation produces a single effect.
- The server stores an entity version and detects concurrent changes with optimistic concurrency control.
- The client fetches incremental changes using a server cursor.
- Deletions use tombstones.
- Sync can merge independent changes to different fields. Conflicting changes to an amount require explicit resolution. A separate specification will define conflict behavior.
- The user can see sync status and retry a failed attempt.

**Acceptance criteria**

- The server receives an operation created offline when connectivity returns.
- Retrying a request with the same operation ID applies its effect to the balance once.
- Two requests that edit the same record from the same base version cannot silently discard either change.
- After signing in on a new device, the user can recover synced data.
- Pending operations survive app restarts.

### FR-07 — Localization and UI

- Support Ukrainian and English.
- Use Jetpack Compose and Material 3 with an original, minimal visual design.
- The main screens cover the overview, accounts, transaction list and details, transaction creation and editing, categories, reports, settings, and sign-in.
- The home screen offers a quick action to add a transaction.
- Show clear loading, empty, error, offline, pending sync, and sync conflict states.
- Category names remain visible alongside colors and icons.

**Acceptance criteria**

- All system text is available in both languages.
- The user can record an expense without navigating through multiple menus.
- The app explains errors and conflicts in language the user can understand.
- Core workflows are available offline after the first sign-in.

### FR-08 — Export and Recovery

- The user can export their transactions to CSV.
- Use D1 Time Travel for operational recovery.
- Automate an additional backup export to a private R2 bucket.
- Encrypt backups before upload. A separate specification will define key management.
- Initial retention is 14 days for daily backups, 8 weeks for weekly backups, and 12 months for monthly backups.
- Document how to verify and restore a backup in an isolated environment.

**Acceptance criteria**

- The CSV contains the user’s data and opens in a spreadsheet application.
- A test backup can be restored in an isolated environment.
- Backup failures trigger a notification. Logs exclude backup contents.

## 4. Nonfunctional Requirements

| ID | Requirement |
| --- | --- |
| NFR-01 | All client connections to the API use HTTPS. |
| NFR-02 | Use D1 and R2 encryption at rest and private buckets. |
| NFR-03 | Business logic enforces row-level authorization. The server derives the user’s identity from the verified token. |
| NFR-04 | Store amounts as integer kopecks and use deterministic integer arithmetic. |
| NFR-05 | Telemetry excludes sensitive financial data, JWTs, email addresses, and HTTP payloads. |
| NFR-06 | After the first sign-in, the app supports offline use with the local database. `SECURITY.md` will define the access policy for local data. |
| NFR-07 | Target the free service tiers for the MVP. Any paid dependency requires approval. |
| NFR-08 | Automatically test critical financial logic, authorization, and sync. |
| NFR-09 | Isolate production and development data. |
| NFR-10 | Keep the backend independent of the Android UI. Document the API contract in OpenAPI for a future web client. |
| NFR-11 | Provide structured logs, tracing, metrics for key operations, a health check, and alerting. |

## 5. Agreed Technology Stack

| Component | Technology |
| --- | --- |
| Android | Kotlin, Jetpack Compose, Material 3 |
| Local storage | Room (SQLite) |
| Background sync | WorkManager |
| Backend | TypeScript, Hono, Cloudflare Workers |
| Backend storage | Cloudflare D1 |
| Backup storage | Cloudflare R2 |
| Authentication | Firebase Authentication with email and password |
| API contract | REST and OpenAPI |
| Web (after the MVP) | Vue 3, TypeScript, Vite |
| CI/CD | GitHub Actions |
| Infrastructure and deployment | Terraform and Wrangler, each with defined responsibilities |
| Observability | Cloudflare Analytics, OpenTelemetry, Grafana Cloud (Loki, Tempo, metrics, and alerting), Firebase Crashlytics |
| Testing | Vitest with the Cloudflare runtime, JUnit, and manual Android testing |

Local database encryption and biometric protection are open design topics. Android’s private app storage provides access isolation. Full database encryption requires a separate control.

## 6. Observability Requirements

- Use structured JSON logs, request correlation IDs, and native Cloudflare OTLP export for logs and traces to Grafana Cloud.
- Use request rate, error rate, and duration as API metrics.
- Track D1 query latency, rows read and written, and storage use.
- Track sync outcomes, conflict rate, retries, duplicates, pending operations, and age of the oldest pending operation. The client reports pending-operation metrics.
- Use Crashlytics for Android crashes, ANRs, and app versions. Exclude financial data.
- Run a synthetic health check and alert on API, database, backup, and data integrity failures.
- Define alert thresholds and metric sources in `OBSERVABILITY.md`. Set thresholds to limit alert noise at low traffic.
- Use native Workers OTLP export for logs and traces. Source infrastructure metrics from Cloudflare Analytics or another agreed source.

## 7. CI/CD and Quality

- Pull requests run linting, type checks, automated tests, and a Terraform plan when relevant.
- Control infrastructure changes and production deployments. Keep secrets out of Git and the Android APK.
- Version D1 and Room migrations.
- Use Wrangler to build and deploy Workers. Use Terraform for resources in its agreed scope.
- Run smoke tests after backend deployments.
- Test the Android MVP manually on a physical device.

**Minimum automated coverage**

1. Balance calculations and transaction creation, editing, and deletion.
2. Categories and relationship integrity.
3. Idempotency and concurrent edit conflicts.
4. User data isolation.
5. The local outbox and sync retries.
6. Recovery from a test backup.

## 8. Outside MVP Scope

- Web interface.
- Multiple currencies and currency conversion.
- Transfers between owned accounts.
- Spending limits and budgeting.
- Bank integrations and automatic statement imports.
- Recurring payments and receipt OCR.
- Tracking investments, Ukrainian government bonds, ETFs, and financial goals.
- Shared budgets and public registration.
- Real-time sync with Durable Objects or WebSockets.
- End-to-end encryption.

## 9. Implementation Phases

1. **Specification.** Agree on the PRD and the rules for the data model, API, sync, and security.
2. **Local Android MVP.** Set up the Android project and local database. Implement accounts, categories, transactions, an overview, and filters.
3. **Backend and authentication.** Implement D1 schema and migrations, the Workers API, Firebase email and password sign-in, and data isolation.
4. **Sync.** Implement the outbox, idempotency, incremental reads, conflict handling, and recovery on a new device.
5. **Production readiness.** Set up observability, backups and recovery, infrastructure as code, CI/CD, tests, localization, and manual verification.
6. **Android MVP release.** Install the app on the owner’s phone and verify daily use.
7. **Post-MVP.** Prioritize the web client, transfers, budgets, and other features.

Phase 2 can support local tracking before cloud sync is ready. The full MVP is ready after phase 6.

## 10. MVP Release Checklist

- [ ] The Android app is installed and ready for daily use.
- [ ] Accounts, categories, subcategories, income, and expenses are available.
- [ ] Balances and reports agree.
- [ ] The UI is available in Ukrainian and English.
- [ ] Sign-in, authorization, and data isolation work.
- [ ] Offline entry and sync pass the critical scenarios.
- [ ] Data recovery works on a new device.
- [ ] CSV export and backups have been verified.
- [ ] Logs, traces, health checks, and critical alerts are configured.
- [ ] CI/CD runs tests and the infrastructure is defined as code.
- [ ] Critical automated tests and manual verification pass.
- [ ] Costs are within the agreed infrastructure budget.

## 11. Open Questions for Detailed Design

These questions need a product decision or an architecture specification. The agreed MVP scope provides the baseline for resolving them.

| ID | Question or assumption |
| --- | --- |
| OQ-01 | Android package ID, brand palette, `obliko.app` registration status, and review of the Obliko name before public release. |
| OQ-02 | Do income transactions need separate categories? Which default categories should the app create? |
| OQ-03 | Should the app allow negative account balances and edits to the opening balance? |
| OQ-04 | What are the final rules for archiving and deleting categories, accounts, and transactions? |
| OQ-05 | Minimum supported Android version, dark theme, and optional biometrics. |
| OQ-06 | Behavior on first sign-in without a network connection and on sign-out or token expiry with pending operations. |
| OQ-07 | CSV format, time zones, reporting period boundaries, and date format. |
| OQ-08 | Sync protocol, including delete/update conflicts, change ordering, tombstone retention, and full resync after restoration. |
| OQ-09 | Backup encryption key ownership, recovery method, and an independent backup copy. |
| OQ-10 | Recovery point and time objectives, backup schedule and execution method, and exact alert recipients and thresholds. |
| OQ-11 | Detailed design and navigation, to be validated in a prototype. |

## 12. Follow-up Specifications

1. [`DATA_MODEL.md`](DATA_MODEL.md) covers entities, invariants, fields, SQL structure, indexes, and migrations.
2. [Architecture](ARCHITECTURE.md) covers components, environments, and service boundaries.
3. [Synchronization](SYNCHRONIZATION.md) proposes outbox, versioning, idempotency, change log, cursor, and conflict behavior.
4. [Security](SECURITY.md) covers authentication, authorization, secrets, and local privacy.
5. [Observability](OBSERVABILITY.md), [backup](BACKUP.md), [roadmap](ROADMAP.md), and [repository instructions](../AGENTS.md) cover operations and delivery.
6. [OpenAPI](../api/openapi.yaml) covers implemented endpoints. Extend the contract and document decisions and feature requirements as each capability is designed.

The PRD defines product goals and behavior. The data model and sync specification define the schema and protocol. If implementation requires a change to agreed product behavior, first update the relevant specification and record the decision.
