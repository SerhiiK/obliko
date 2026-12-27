# Synchronization proposal

Draft for FR-06 and OQ-08. These operations describe the planned protocol. The [current API](../api/openapi.yaml) covers liveness only.

## Local edits and retries

1. In one Room transaction, persist the edit and an outbox row containing the owner, immutable operation UUID, entity type and UUID, action, base server version, original values of changed fields, and patch. Keep the operation until acknowledgement. A local create has no base version.
2. WorkManager sends pending operations for the signed-in profile in dependency order. Create accounts and categories before transactions that reference them. Serialize edits to the same record. When a create is pending, wait for its acknowledged version before preparing the next edit.
3. A timeout or transient failure retries the identical request with backoff. An expired token pauses delivery until authentication recovers. Retain rejected edits for correction. Show pending, failed, and conflicting states to the user.
4. On acknowledgement, persist the confirmed version and remove the matching outbox row atomically. Preserve newer pending edits in the local view.

## Server writes

Derive the owner from the verified token. Check the operation ID before checking the base version. A retry following a lost response must return the original result even when the record has advanced.

- Use a unique key on `(user_id, operation_id)`. Bind the key to the submitted content. Reject reuse for a different request.
- For updates and deletions, match owner, entity ID, and base version in the write. Increment the version once. Validate all references within the same atomic operation.
- Commit the mutation, change-log entry, and operation receipt together. On a failed precondition, publish no change. Prove this with concurrent integration tests before enabling writes.
- Return a conflict for a stale version. A client may rebase edits when the server left the affected fields unchanged and the resulting record passes validation. Submit the rebased operation under a new ID. Treat category and subcategory as a pair.

If two devices replace UAH 500 with UAH 700 and UAH 900, the first accepted edit advances the version. The other device shows both amounts for explicit resolution. An edit racing with a deletion also requires resolution. Retried edits must never silently resurrect a record.

## Pull and recovery

Read the owner’s change log in ascending sequence after the profile’s cursor. Return a bounded page, including tombstones, and a cursor for the delivered changes. Apply the page and advance the cursor in one Room transaction. Ignore versions already applied and reconcile records with pending edits before replacing local data.

A new device starts with a consistent snapshot and its cursor, then pulls subsequent changes. A restore must invalidate old cursors and trigger a fresh snapshot. Preserve pending local edits separately during the refresh and reconcile them before replay. Receipt retention, tombstone cleanup, and the restore generation identifier remain open under OQ-08.

## Required verification

- Restart while offline, then retry a write after losing its acknowledgement. The balance changes once.
- Submit concurrent updates at the same base version. Only one conditional write succeeds.
- Interrupt a pull before commit and fetch the same page again. The cursor and local state agree.
- Attempt cross-profile reads, writes, and operation replays. Each profile sees only its records.
- Restore a backup, reconnect a device with an old cursor, and verify that pending local changes survive.
