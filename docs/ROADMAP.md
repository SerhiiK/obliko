# Delivery roadmap

Use the [PRD release checklist](PRD.md#10-mvp-release-checklist) for completion. Each row describes a verification milestone.

| Stage | Scope | Exit check |
| --- | --- | --- |
| Local foundation | Kotlin, Compose, Room, local Worker probe | Open an account, record an offline expense, reopen the database, and verify the balance. Run the Worker tests and dry build. |
| Local ledger | FR-01 through FR-04, FR-07 | Verify account types, categories and subcategories, income, transaction history, edits, deletions, filtering, and reports in Ukrainian and English. |
| Identity and storage | FR-05, D1, OpenAPI | Authenticate the approved owner, import the local profile safely, and pass cross-user isolation tests. |
| Sync | FR-06 | Pass the [retry, concurrency, and recovery scenarios](SYNCHRONIZATION.md#required-verification) on two clients. |
| Release readiness | FR-08 and NFR-01 through NFR-11 | Test CSV export, recovery, monitoring, deployment, and the complete Android workflow on a physical phone. |
| After Android MVP | Web, transfers, budgets | Prioritize features based on daily use. |

Before expanding the local schema, resolve OQ-02 through OQ-04 on category defaults, balance edits, and archival rules. Confirm the Android package ID and minimum version under OQ-01 and OQ-05 before publishing.
