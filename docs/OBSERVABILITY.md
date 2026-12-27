# Observability plan

The current liveness probe is `GET /health`. A healthy Worker returns HTTP 200 with `{"status":"ok"}`. Verify storage separately when introducing D1.

| Area | Signal | Planned source |
| --- | --- | --- |
| API | Requests, error rate, p95 latency, correlation ID | Cloudflare Analytics and filtered OTLP logs and traces in Grafana Cloud |
| D1 | Query latency, rows read and written, storage, failed writes | Cloudflare Analytics and application measurements |
| Sync | Accepted operations, retries, duplicates, conflicts, failures, pending count, age of oldest unsent edit | Worker events and Android sync state |
| Android | Crashes, ANRs, app version | Firebase Crashlytics |
| Recovery | Age of last successful backup and restore test result | Backup job and restore drill |

Use structured events with an allowlist of fields such as event name, environment, route template, status, duration, and request ID. Keep IDs out of metric labels. Apply the [data handling rules](SECURITY.md#data-handling) before export.

Proposed first checks are a five-minute synthetic probe, an alert after three consecutive failures, and alerts for failed backups and integrity violations. Tune latency and error thresholds for low traffic and decide recipients under OQ-10. Verify delivery using a simulated failure in development.
