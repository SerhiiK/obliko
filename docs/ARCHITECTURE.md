# Architecture

The [PRD](PRD.md) defines the personal Android MVP. The local build currently writes to Room. The Worker exposes only the public [liveness endpoint](../api/openapi.yaml). The following diagram shows the target architecture.

```mermaid
flowchart LR
    UI[Android / Compose] --> DB[(Room)]
    WM[WorkManager] <--> DB
    UI --> Auth[Firebase Authentication]
    Auth -->|ID token| WM
    WM <-->|HTTPS sync| API[Hono / Cloudflare Workers]
    API -->|Scoped queries| D1[(D1)]
    D1 --> Export[Scheduled export]
    Export -->|Encrypted backup| R2[(Private R2)]
    API -->|Filtered logs and traces| Grafana[Grafana Cloud]
```

## Boundaries

- Compose observes Room. Recording a transaction must succeed offline. Derive balances from opening amounts and transactions so edits, deletions, and sync retries have one calculation path.
- Room holds the local profile. During sync, a durable outbox connects local commits to WorkManager. The [sync proposal](SYNCHRONIZATION.md) covers delivery, conflicts, and recovery.
- Firebase handles email, password, and identity. The Worker verifies each token and enforces the owner boundary on every protected operation. See [security](SECURITY.md).
- D1 stores acknowledged financial data. A replacement device can reconstruct the ledger from the server through the same sync API. A future web client will use this contract.
- The Worker returns a static health response. Once storage exists, monitor D1 independently to distinguish database failures from Worker availability.

## Environments and delivery

Local development uses Room and the local Wrangler runtime. GitHub Actions builds and tests each pull request with read-only repository permissions. Deployment is a later phase.

Development and production will use separate identities, databases, buckets, secrets, and Terraform state. See [infrastructure ownership](../infrastructure/README.md). Apply versioned migrations before code that depends on them. Keep the server compatible with existing Android installations during upgrades.

The [roadmap](ROADMAP.md) links implementation stages to the requirements and verification work.
