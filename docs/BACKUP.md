# Backup and restore plan

FR-08 calls for user CSV export, D1 Time Travel, and independent scheduled exports to private R2 storage. CSV covers a user’s transactions. Disaster recovery also requires account history, categories, and sync state.

1. Export a consistent database snapshot. Record its environment, schema version, and creation time.
2. Compress and encrypt the export before upload. Verify integrity on retrieval. Keep the recovery key separately from the bucket.
3. Retain daily backups for 14 days, weekly backups for 8 weeks, and monthly backups for 12 months under the initial policy. Alert on missed or failed runs.
4. Restore a test backup to isolated storage. Verify integrity, owner isolation, row counts, per-account balances, category totals, and tombstones against the source snapshot. Record elapsed recovery time.
5. Test fresh device sync and reconnection with a stale cursor using the [recovery protocol](SYNCHRONIZATION.md#pull-and-recovery). Record the outcome without financial payloads.

Before automation, resolve key custody and recovery, an off-account copy, the schedule, recovery objectives, and alert recipients (OQ-09 and OQ-10).
