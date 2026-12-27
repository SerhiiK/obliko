# Obliko Data Model

**Status** — draft for [PRD 0.2](PRD.md). The [proposed rules](#proposed-rules-for-the-first-implementation) refer to the corresponding open questions in the PRD.

This model covers accounts, categories, subcategories, and transactions in Room and D1. The first workflow uses the local database. The columns and tables needed for data exchange between devices will be specified before sync implementation.

## Local schema v1

The [Room implementation](../android/app/src/main/java/app/obliko/Ledger.kt) is an initial subset of this design. Local column names use Kotlin camel case. All v1 transactions are expenses. The form creates a category on first use, records the device date, and accepts a nonnegative opening balance. Recording an expense can take the balance below zero. These are provisional choices for the local workflow.

History uses the stored calendar date, including the first day of the selected month and excluding the first day of the next month. Within a day, the transaction ID provides a stable sort order. The total sums the filtered expenses in kopecks. An edit preserves the owner and transaction ID. Category creation and the transaction update commit together, including when the user moves an expense between accounts.

When introducing income, migrate v1 transactions as `EXPENSE`. Add account metadata, subcategories, timestamps, versioning, and tombstones through tested migrations. Verify existing balances after each upgrade. The sections below describe the target model.

## Shared Fields

Domain records have an `id` and a `user_id`. The client can generate the UUID `id` offline. The record key is `(user_id, id)`. Every reference includes `user_id` so the database rejects links to records owned by another user. The backend derives `user_id` from the verified Firebase ID token and uses it for reads and writes.

During the local phase, Room uses a stable local profile ID. Moving existing data to an authenticated profile requires a dedicated import flow. Switching profiles leaves data associated with its original owner.

| Field | Representation and purpose |
| --- | --- |
| `created_at`, `updated_at` | Creation and update timestamps in UTC. Android uses local values before the first sync. D1 sets server timestamps on writes. |
| `deleted_at` | `NULL` for a live record. A timestamp marks a tombstone that propagates the deletion during sync. |
| `version` | An integer server version that starts at `1` and increments with each accepted change. Room stores the most recently acknowledged version. A locally created record has no acknowledged version until it syncs. |

Use SQLite `INTEGER` and Kotlin `Long` for monetary fields. Validate amounts sent as TypeScript/JSON numbers against JavaScript’s safe integer range. Compute totals exactly to the kopeck and check their range before serializing them. The MVP currency is UAH.

## Entities

```mermaid
erDiagram
    accounts ||--o{ transactions : records
    categories ||--o{ subcategories : contains
    categories o|--o{ transactions : classifies
    subcategories o|--o{ transactions : refines
```

The diagram shows the target relationships across both transaction types. Every expense requires a category. Income categorization is still under review (OQ-02).

### `accounts`

| Field | Rule |
| --- | --- |
| `name` | A nonempty name after trimming whitespace. |
| `type` | `CASH`, `CARD`, or `OTHER`. |
| `opening_balance_minor` | Opening balance in kopecks. |
| `icon_key`, `color_key` | Keys for the app’s icon and color choices. |
| `archived_at` | Archive timestamp, or `NULL` for an active account. |

The current balance equals the opening balance plus live income minus live expenses. Archiving preserves account history and removes the account from the picker for new transactions. Deleting an empty account creates a tombstone.

### `categories` and `subcategories`

Both tables have `name`, `icon_key`, `color_key`, and `archived_at`. `subcategories.category_id` is required. The `(user_id, category_id)` foreign key references `categories`. These two tables limit the hierarchy to two levels. The unique key `(user_id, category_id, id)` in `subcategories` lets the database validate the category and subcategory pair on a transaction.

Archived categories and subcategories can appear in history. A subcategory is selectable for new transactions when both it and its parent category are live and active.

### `transactions`

| Field | Rule |
| --- | --- |
| `type` | `INCOME` or `EXPENSE`. |
| `amount_minor` | A positive integer amount in kopecks. The `type` determines its sign in calculations. |
| `account_id` | A required reference to an account owned by the user. |
| `category_id` | A reference to a category owned by the user. Required for `EXPENSE`. |
| `subcategory_id` | An optional subcategory reference. When set, `category_id` is required and the pair must match a row in `subcategories`. |
| `occurred_on` | The transaction’s calendar date in `YYYY-MM-DD` format. Defaults to the current date on the device. |
| `note` | An optional note. |

Deleting a transaction creates a tombstone. Balances, the default history view, and reports use transactions where `deleted_at IS NULL`. Period income excludes the opening balance. Reports group expenses by `category_id` and use `subcategory_id` to break down each category total.

## Constraints, Indexes, and Migrations

- The `transactions` foreign keys use `(user_id, account_id)` and `(user_id, category_id)`. The subcategory reference uses `(user_id, category_id, subcategory_id)`. A separate `CHECK` requires `category_id` when `subcategory_id` is present so a partial pair cannot bypass the foreign key through `NULL`.
- Validate numeric ranges, required fields, and allowed types on write. Enforce positive amounts and allowed types with SQL constraints as well. Write logic validates calendar dates and checks whether a change involving an archived reference is allowed.
- Check whether referenced records are active in the same atomic operation as the write. If two requests concurrently create a transaction and delete its account, at most one can succeed. SQLite foreign keys verify that a row exists. Check archive and tombstone state separately.
- Index `transactions` by `(user_id, occurred_on DESC, id DESC)` for history, `(user_id, account_id, occurred_on DESC, id DESC)` for account history, and `(user_id, category_id, subcategory_id, occurred_on)` for categories. Use the `(user_id, category_id)` prefix of the unique key to look up subcategories.
- Version Room and D1 migrations separately. Export the schema when implementing Room for the first time. Before adding sync, verify the upgrade using a database with existing local records.

## Sync Data

| Storage | Structure | Purpose |
| --- | --- | --- |
| Room | `outbox` | Operation ID, entity type and ID, action, base server version, change data, and send order. Write the local change and its outbox entry in one transaction. |
| Room | `sync_state` | Last applied server cursor for the profile. Apply a page of changes and persist its cursor atomically. |
| D1 | `sync_operations` | The `(user_id, operation_id)` key identifies retries and lets the server retrieve the result of an already processed request. |
| D1 | `change_log` | Ordered changes with `sequence`, `user_id`, entity ID and type, action, and version. Index `(user_id, sequence)` for cursor-based reads. |

Commit the entity write, the `change_log` entry, and the result of the idempotent operation atomically on the server. Retain domain records and tombstones until safe cleanup rules are defined. The sync specification will cover the order of dependent operations, conflict handling, storage of base values, and full resync after restoring a backup (OQ-08).

## Proposed Rules for the First Implementation

| PRD question | Proposal |
| --- | --- |
| OQ-02 — Income categories | Allow uncategorized income. If a category is selected, use the shared category tree. The default category set is an open question. |
| OQ-03 — Balances | Allow negative balances and edits to the opening balance. An opening balance edit changes the calculated account balance. Period income and expense totals use transaction amounts only. |
| OQ-04 — Archiving | Show active accounts and categories when creating a transaction. When editing an existing transaction, allow it to retain a reference that has since been archived. Archiving a category removes its subcategories from the picker. |
| OQ-04 — Deletion | Archive accounts and categories with historical references. Archive categories that have subcategories. Deleting an unreferenced record creates a tombstone. |
| OQ-07 — Reporting date | Use `occurred_on` for history and reporting so a time zone change preserves the transaction date. The CSV format is an open question. |

## Verification Scenarios

- An opening balance of UAH 10,000, income of UAH 2,000, and an expense of UAH 750 produce a balance of UAH 11,250. Deleting the expense restores the balance to UAH 12,000. Monthly income is UAH 2,000.
- An expense filed under Fuel within Transport counts once toward the Transport total. The database rejects a subcategory from another category or another profile.
- Archiving an account or category keeps existing transactions in history and hides the archived record in the new transaction form.
- An expense entered offline and its effect on the balance persist after restarting the Android app.
