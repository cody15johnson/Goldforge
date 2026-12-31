# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes. Preserve older session evidence in `docs/WORK-LOG.md` and the relevant task record.

## Current project state

- Project: Goldforge, a standalone Forge-derived MTG deck-testing, analysis, and recommendation application; Commander first.
- Production/release branch: `master` (also GitHub default). Testing/integration branch: `develop`. Clean upstream reference: `forge-upstream`. No `main` migration is planned.
- Current milestone: M0.5 — architecture proof-of-concept; not complete.
- PR #37 (revision 3 M0.5.3 orchestration/job-ledger design) merged into `develop` on 2026-12-31 at `b192d01260bc03c52894bef0c9cbd2dfea0b9142`. This integrated documentation and D-008 only. SQLite is approved as the architectural direction for the authoritative orchestration ledger/accepted-result store; no JDBC dependency, packaging, native loading, containment mechanism, snapshot tooling, Gate 1 implementation, or runtime change is approved.
- PR #40 (product vision, roadmap, scope, feature catalog, repository governance, and upstream-reference documentation) remains open/unmerged. Its branch has been reconciled with the post-#37 `develop`; final review corrections are being applied, after which it requires a fresh diff/CI check and explicit owner merge approval.
- PR #38 is a duplicate initial product-documentation PR and is superseded by the canonical root-level `docs/` set in PR #40. The owner has already placed ChatGPT project guidelines in the Project instructions, so no repository copy is required. PR #38 was closed unmerged as superseded after the canonical PR #40 documentation preserved the useful non-duplicate status information.
- PR #35 (single-request two-/four-player `forge-worker`) remains open/unmerged. PR #36 (keyword-normalization fix) remains open/unmerged and is stacked on #35. PR #33 and #34 remain open/unmerged; #33 is an older runner experiment and is not current-worker validation.
- Current-worker supervision audit completed; its nine tested scenarios and limitations are recorded in issues #27/#31 and the M0.5.3 design. No durable orchestration implementation, multi-worker scaling proof, or Gate 1/Gate 2 implementation exists.
- Deployment direction: polished desktop application strongly preferred; browser deployment exploratory pending runtime/UI-engine evidence. Keep the core local-first; no browser-first or hosted-service architecture is approved.
- AI direction: Forge AI is the initial baseline/fallback; stronger independent Goldforge AI is a long-term goal.
- Constraints: no mandatory paid services; user data local by default; no implementation outside explicitly authorized task scope; never merge, release, rewrite, or destructively alter shared branches without explicit owner approval.

## Read first

- `AGENTS.md`
- `docs/PRODUCT-VISION.md` and compatibility pointer `docs/PROJECT-VISION.md`
- `docs/ROADMAP.md`
- `docs/FEATURE-CATALOG.md`
- `docs/SCOPE.md`
- `docs/REPOSITORY-GOVERNANCE.md`
- `docs/ARCHITECTURE.md`
- `docs/DECISIONS.md`
- `docs/MILESTONE-0.5-STATUS.md`
- `docs/MILESTONE-0.5-BACKLOG.md`
- The relevant file under `docs/issues/`

## Shared task tracking

GitHub Issues are enabled and are the active task trackers. The Markdown files under `docs/issues/` remain detailed in-repository specifications and collaboration records. Keep the task records, issue comments, work log, and this handoff synchronized for substantial work. Search before creating duplicate issues.

## Latest verified checkpoint — 2026-12-31

- PR #37 is merged into `develop`; merge commit `b192d01260bc03c52894bef0c9cbd2dfea0b9142`. The merged design is `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` revision 3. D-008 approves SQLite as architectural direction only. The design's 39-row failure-injection matrix is a plan, not tests run. No Maven build, Gate 1/Gate 2 tests, SQLite runtime/WAL/backup/power-loss validation, or Windows Job Object tests were run as part of PR #37.
- PR #35 remains open/unmerged at `cc27cc173afb19b00f3307448b288c58a794896e`; PR #36 remains open/unmerged at `26f75ad20edc31f00e8f966fb7d90d45174c7b6c`, based on #35. Their existing reported worker/game tests and proof limitations remain as documented in their PRs and work records; do not imply they are integrated into `develop`.
- PR #33 and #34 remain open/unmerged. PR #33 concerns the older `forge-gui-desktop` `SimulateMatch` path, not the current `forge-worker`.
- PR #40 is the current documentation/governance review. Its original branch diverged from the post-#37 `develop`; the reconciliation brought the latest `develop` into its branch and resolved the shared docs without merging PR #40.
- `forge-upstream` remains a reference-only mirror of upstream Forge at the recorded audit SHA. Monthly synchronization is a target/process, not an auto-merge or release mandate.

## Current M0.5 work queue

See `docs/MILESTONE-0.5-BACKLOG.md` and `docs/issues/`. Planned workstreams:
1. M0.5.1 — Clean headless simulation baseline.
2. M0.5.2 — Commander performance benchmark.
3. M0.5.3 — Isolated workers, orchestration, and recovery.
4. M0.5.4 — Forge runtime resource inventory.
5. M0.5.5 — Goldforge engine/session adapter.
6. M0.5.6 — Structured telemetry.
7. M0.5.7 — Goldforge AI controller seam.
8. M0.5.8 — Local browser service and packaging evaluation.

## Handoff template

Replace this section's current checkpoint with the newest verified state, preserving older history in `docs/WORK-LOG.md`.

```markdown
**Date:** YYYY-MM-DD
**Agent:** [ChatGPT / local agent name]
**Task(s):** M0.5.x
**Branch:** ...
**Commit:** ...
**Working tree:** clean / dirty (explain)

### Findings
- ...

### Implemented
- ...

### Tests run
- Command:
- Environment:
- Result:
- Not run / limitations:

### Remaining
- ...

### Blockers and risks
- ...

### Safeguards / deliberately not changed
- ...

### Next action
- ...
```
