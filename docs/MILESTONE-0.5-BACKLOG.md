# Milestone 0.5 Backlog

**Status:** Ticket definitions created in-repository. GitHub Issues are currently disabled for this repository (GitHub API returned HTTP 410: "Issues has been disabled in this repository"). These Markdown tickets are therefore the canonical task records until the repository owner enables GitHub Issues.

**Target integration branch:** `develop`. Implementation must use focused feature branches and PRs; do not commit code directly to `master` or merge without owner approval.

## Tickets

| ID | Title | Dependency |
|---|---|---|
| [M0.5.1](issues/M0.5.1-headless-baseline.md) | Establish clean headless simulation baseline | None. First runtime proof. |
| [M0.5.2](issues/M0.5.2-commander-performance.md) | Benchmark Commander simulation throughput and resource use | Requires M0.5.1. |
| [M0.5.3](issues/M0.5.3-isolated-workers.md) | Prove isolated simulation workers and concurrency behavior | Requires M0.5.1; use M0.5.2 fixtures/results. |
| [M0.5.4](issues/M0.5.4-resource-inventory.md) | Inventory and isolate required Forge runtime resources | Can run alongside M0.5.1/.2; coordinate with M0.5.5. |
| [M0.5.5](issues/M0.5.5-engine-adapter.md) | Prove a Goldforge-owned engine/session adapter | Requires M0.5.1; coordinate with M0.5.4. |
| [M0.5.6](issues/M0.5.6-telemetry.md) | Define and capture structured simulation telemetry | Requires M0.5.1; coordinate with M0.5.5 and .7. |
| [M0.5.7](issues/M0.5.7-ai-controller-seam.md) | Prove Goldforge AI controller injection seam | Requires M0.5.1 and coordination with .5.5; coordinate telemetry with .5.6. |
| [M0.5.8](issues/M0.5.8-local-browser-service.md) | Evaluate Goldforge local browser service and packaging boundary | Research can start now; final decision depends on .5.2 and .5.3. |

## Shared completion protocol

For every ticket:
1. Read `AGENTS.md` and `docs/AGENT-HANDOFF.md`.
2. Work on a focused branch from latest `develop`.
3. Record findings, implemented changes, tests actually run, blockers, safeguards, and next steps.
4. Update the ticket file, `docs/WORK-LOG.md`, and `docs/AGENT-HANDOFF.md`.
5. Open a PR to `develop`; do not merge without owner approval.
6. Distinguish source review from executed tests and runtime measurements.

When GitHub Issues are enabled, these Markdown tickets can be migrated to Issues, retaining their M0.5 IDs and links.
