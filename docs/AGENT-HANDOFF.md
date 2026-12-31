# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Clean upstream reference: `forge-upstream` mirrors `Card-Forge/forge` `master` at `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` (verified 2026-12-31); see `docs/REPOSITORY-GOVERNANCE.md`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: source audit complete; runtime proofs exist on unmerged PR branches but are not integrated; M0.5 is **not complete**.
- Preferred deployment direction to validate: local Goldforge service with browser UI; optional remote workers later. This is provisional, not a final deployment commitment.
- AI direction: Forge AI is the initial baseline/transitional option; an independent Goldforge controller is the intended end state.
- Constraints: no mandatory paid services; keep user data local by default; no implementation outside explicitly authorized task scope; do not merge without owner approval.

## Read first

- `AGENTS.md`
- `docs/PRODUCT-VISION.md` (authoritative; `docs/PROJECT-VISION.md` is a compatibility pointer)
- `docs/ROADMAP.md`
- `docs/FEATURE-CATALOG.md`
- `docs/SCOPE.md`
- `docs/REPOSITORY-GOVERNANCE.md`
- `docs/ARCHITECTURE.md`
- `docs/DECISIONS.md`
- `docs/MILESTONE-0.5-STATUS.md`
- `docs/MILESTONE-0.5-BACKLOG.md`
- The relevant file under `docs/issues/` and the linked GitHub Issue.

## Agent governance (compact)

Follow the authoritative docs linked above rather than duplicating them here ([`PRODUCT-VISION.md`](PRODUCT-VISION.md), [`ROADMAP.md`](ROADMAP.md), [`FEATURE-CATALOG.md`](FEATURE-CATALOG.md), [`SCOPE.md`](SCOPE.md), [`DECISIONS.md`](DECISIONS.md), [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md)).

- **Before substantial work:** identify the roadmap milestone, feature/capability, acceptance criteria, relevant decisions, dependencies/risks, and explicit exclusions. If the work is not clearly authorized, ask the owner or record a proposal; do not silently implement scope expansion.
- **Conflicts and assumptions:** follow approved docs and explicit owner direction. Flag conflicting documents/issues/direction with their sources instead of silently choosing. State assumptions and uncertainty; distinguish source inspection, static reasoning, executed tests, and inference. Never claim a test passed unless it was actually run or claim runtime/automation behavior that was not verified.
- **Scope and safety:** keep changes scoped and preserve upstream compatibility where practical. Do not add paid services/dependencies without approval; do not put secrets or personal data in issues, logs, commits, or handoffs. Do not change application code, schemas, build config, dependencies, or runtime behavior outside authorized task scope.
- **Merge/release/destructive authority:** never merge PRs, create/modify release branches, change the default branch, rewrite/reset/delete shared branches, force-push shared branches, change production data, or take destructive/irreversible actions without explicit owner authorization.
- **Tracking:** update the relevant GitHub Issue, `docs/WORK-LOG.md`, and this handoff for substantial work; record lasting decisions in `docs/DECISIONS.md` only when owner-approved, and keep issues/PRs/task records synchronized.

## Shared task tracking

GitHub Issues are enabled. Native GitHub Issues are the active task trackers; Markdown files under `docs/issues/` remain detailed in-repository specifications and collaboration records linked from `docs/MILESTONE-0.5-BACKLOG.md`. Keep each issue and corresponding record synchronized when scope or acceptance criteria change. Git commits and pull requests on `develop` are the shared communication channel; push feature branches/PRs and update the handoff so ChatGPT can retrieve the latest state from GitHub.

## Latest verified checkpoint

- Source-level audit reviewed Goldforge `develop`.
- Forge has a headless simulation entry point at `forge-gui-desktop/src/main/java/forge/view/SimulateMatch.java`.
- The existing runner executes its normal game loop sequentially; `simulateOffthreadGame()` currently returns `null`.
- A Forge Flat Monte Carlo benchmark exists at `forge-gui-desktop/src/test/java/forge/ai/FlatMonteCarloBenchmark.java`, but it is not a substitute for a four-player Commander workload benchmark.
- The runner has a default per-game timeout (120 seconds in the inspected source) and reports per-game elapsed time.
- Forge has structured game events and an abstract `PlayerController` seam, but Goldforge-owned telemetry and controller integration remain to be proven.
- Forge resources and initialization are substantially coupled to `forge-gui`; do not assume the module can simply be removed.
- Forge Web is a useful local browser-service reference, not a ready-made Goldforge analytics UI.
- No clean build, runtime simulation, local hardware benchmark, or concurrency test was executed during the source audit.

## Current M0.5 work queue

See `docs/MILESTONE-0.5-BACKLOG.md` and `docs/issues/`. Planned workstreams:
1. M0.5.1 — Clean headless simulation baseline.
2. M0.5.2 — Commander performance benchmark.
3. M0.5.3 — Isolated workers and concurrency.
4. M0.5.4 — Forge runtime resource inventory.
5. M0.5.5 — Goldforge engine adapter.
6. M0.5.6 — Structured telemetry.
7. M0.5.7 — Goldforge AI controller seam.
8. M0.5.8 — Local browser service and packaging evaluation.

## Latest session handoff

**Date:** 2026-12-23  
**Agent:** ChatGPT source-audit and task-definition session  
**Branch updated:** `develop`  
**Code changes:** None  
**Runtime tests:** None  
**Task records:** M0.5.1 through M0.5.8 created under `docs/issues/`.

### Findings
Source-level findings are summarized in `docs/MILESTONE-0.5-STATUS.md`. GitHub Issues were disabled at that time (create-issue API returned HTTP 410), so Markdown task records were canonical; Issues are now enabled and native GitHub Issues are the active trackers with the Markdown records retained as detailed specifications.

### Implemented
- Added `AGENTS.md` with shared local/remote coding-agent rules.
- Added this cross-agent handoff.
- Added `docs/WORK-LOG.md`.
- Added `docs/MILESTONE-0.5-STATUS.md`.
- Added `docs/MILESTONE-0.5-BACKLOG.md` and eight task records under `docs/issues/`.

### Tests run
No Maven build, unit tests, headless games, hardware benchmark, or concurrency tests were run. This session inspected source through GitHub only.

### Remaining
Start M0.5.1 on the user's local development machine. Record the exact environment, build, deck fixtures, seeds, commands, outputs, and limitations.

### Blockers and risks
- GitHub Issues were disabled during that session; they are now enabled (noted above), so this is historical rather than a current blocker.
- Local runtime validation is required; source inspection cannot establish throughput or hardware needs.
- Do not treat the 120-second per-game timeout as a runtime estimate.

### Safeguards
No application code, runtime configuration, dependencies, or Forge resources were changed. No performance figures were invented. Do not begin broad resource extraction or parallelization before a minimal proof and regression tests.

### Next action
Have the local coding agent read `AGENTS.md`, `docs/AGENT-HANDOFF.md`, the backlog index, and M0.5.1. Run only the baseline scope first, then commit/push a focused branch and update the handoff.

## Handoff template

Replace the “Latest session handoff” section with the newest checkpoint, preserving older history in `docs/WORK-LOG.md`.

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
