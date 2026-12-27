# Infrastructure ownership

This directory reserves the Terraform boundary for development and production. The local Android and Worker builds require no remote resources or credentials.

| Owner | Planned responsibility |
| --- | --- |
| Terraform | Per-environment D1 databases, private R2 buckets and lifecycle rules, DNS, Grafana dashboards, synthetic checks, and alerts |
| Wrangler | Worker build, runtime bindings to provisioned resources, D1 migrations, and code deployment |
| GitHub Actions | Pull request checks, future Terraform plans, controlled deployments, and smoke tests |

Keep environment state separate. Pass resource identifiers to deployment configuration through Terraform outputs. Store secrets in environment-specific secret stores. Add the first Terraform root and plan checks when remote resources are introduced.

See [architecture](../docs/ARCHITECTURE.md) and [backup and restore](../docs/BACKUP.md).
