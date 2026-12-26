# Milestone 0.5 Backlog

**Status:** GitHub Issues are enabled. Use the corresponding native GitHub issues as the active task trackers; the Markdown files remain the detailed in-repository task specifications and collaboration records.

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

## Recent proof checkpoint (2026-12-26)

- Open/unmerged PRs: #3 M0.5.1 baseline (`m0.5.1-headless-baseline`), #6 headless result classification (`fix/m05-headless-result-classification`), #7 M0.5.2 benchmark (`m05/commander-performance-benchmark`), #8 M0.5.1 Stage A CLI validation (`fix/m05-cli-input-validation`). None were merged or force-pushed by the Stage B session.
- M0.5.3 Stage B/C experimental proof: branch `m05/isolated-worker-proof` from `origin/develop` `fa3a4c4c220`, PR #33 opened to `develop` without merging (open/unmerged: https://github.com/cody15johnson/Goldforge/pull/33; evidence commit `81cf79e161e`). Evidence (`docs/benchmarks/m0.5.3/REPORT.md`, raw results) and ticket update are on that branch; recommendation is a proposal pending owner direction. No native M0.5.3 GitHub issue was created (none exists); `docs/issues/M0.5.3-isolated-workers.md` is the task record. Issue #5 tracks Stage A M0.5.1 only.
- Doc merge note: this branch's updates to `docs/MILESTONE-0.5-STATUS.md`, `docs/MILESTONE-0.5-BACKLOG.md`, `docs/WORK-LOG.md`, `docs/AGENT-HANDOFF.md`, and `docs/issues/M0.5.1-headless-baseline.md` are based on `develop` and will textually overlap PRs #7/#8 (and #3 documents where they differ); resolve at rebase/merge time.

## Shared completion protocol

For every ticket:
1. Read `AGENTS.md` and `docs/AGENT-HANDOFF.md`.
2. Work on a focused branch from latest `develop`.
3. Record findings, implemented changes, tests actually run, blockers, safeguards, and next steps.
4. Update the ticket file, `docs/WORK-LOG.md`, and `docs/AGENT-HANDOFF.md`.
5. Open a PR to `develop`; do not merge without owner approval.
6. Distinguish source review from executed tests and runtime measurements.

Native GitHub Issues are enabled. Keep each issue and its corresponding Markdown specification synchronized when scope or acceptance criteria change. Long-term product epics are tracked separately: [Deck Management & Editor #1](https://github.com/cody15johnson/Goldforge/issues/1) and [Player Collection Management #2](https://github.com/cody15johnson/Goldforge/issues/2).
