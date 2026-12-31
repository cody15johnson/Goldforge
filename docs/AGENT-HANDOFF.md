# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Production/release branch: `master` (also remains the GitHub default).
- Testing/integration branch: `develop`.
- Clean upstream reference (reference-only): `forge-upstream` mirrors `Card-Forge/forge` `master` at `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` (verified 2026-12-31); see `docs/REPOSITORY-GOVERNANCE.md`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: source audit complete; runtime proofs exist on unmerged PR branches but are not integrated; M0.5 is **not complete**.
- Branch governance: `master` is production, `develop` is testing/integration, and `forge-upstream` is the clean upstream reference. No `main` migration is planned.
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

**Date:** 2026-12-31
**Agent:** OpenCode local agent
**Task(s):** Product/governance documentation; clean upstream reference branch; issue/PR reconciliation
**Branch:** `docs/governance-and-forge-upstream` (from `origin/develop` `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`)
**PR:** #40 to `develop` (open, unmerged; owner approval required)
**Commit:** `91797ae1d269885e9d14143f0b12a6a863eecd56` plus follow-up docs update on the same branch
**Working tree:** clean after validation/commit
**Code changes:** None (documentation/governance only)
**Runtime tests:** None; no Maven build, headless game, benchmark, concurrency, or live workflow/automation test was run (not applicable to documentation/branch-governance scope)

### Findings
- No local or remote `main` branch exists; GitHub default branch is `master`, which contains Goldforge documentation commits and is not a clean upstream mirror. Recorded for owner decision, not changed.
- Verified upstream `Card-Forge/forge` default `master` at `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` (tree `e03e7057005d795aad0c5d1faebd7d5c16c61df1`); latest release checked `forge-2.0.16` (tag commit `583714b8bfbd9cb04f8bc39ad95861190caf7691`).
- No branch protections or rulesets exist; repository default workflow token permission is read. Upstream-sync automation evaluated but not enabled; manual procedure is authoritative.
- Existing open PRs (#3, #6, #7, #8, #33, #34, #35, #36, #37) remain unmerged with unchanged bases; #40 was opened for governance. Existing issues mapped in `docs/REPOSITORY-GOVERNANCE.md` section 8; governance-link comments added to #1, #2, #4, #21, #25, #29, #32; proposal issue #41 created for owner decisions.

### Implemented
- Created `forge-upstream` at exact upstream commit/tree and pushed `origin/forge-upstream`; verified empty diff, exact remote SHA, no Goldforge-specific files. Local branch tracks `origin/forge-upstream`.
- Added/updated `docs/PRODUCT-VISION.md`, `docs/PROJECT-VISION.md` (pointer), `docs/ROADMAP.md`, `docs/FEATURE-CATALOG.md`, `docs/SCOPE.md`, `docs/DECISIONS.md` (D-001–D-008 preserved/included; D-009/D-010 added), `docs/REPOSITORY-GOVERNANCE.md`, `docs/AGENT-HANDOFF.md`, and `docs/WORK-LOG.md`.

### Tests run / validation
- Verified `forge-upstream` commit/tree and `origin/forge-upstream` SHA equal `upstream/master`; `git diff --stat upstream/master forge-upstream` empty; upstream branch/release via `git ls-remote` and GitHub API.
- Checked relative Markdown links across changed docs: no broken local links; no replacement characters.
- `git diff --check`: clean; working tree clean after commit.
- No runtime/build tests performed; do not claim code or workflow behavior was validated.

### Remaining
- Owner review and approval of PR #40; do not merge without approval.
- Owner decisions in proposal issue #41: default-branch/`main` transition, protections/rulesets, sync automation, M0.5 native tracking gaps.
- Continue existing M0.5 work on its branches/PRs; governance docs do not authorize M0.5.3 Gate 1 or implementation.
- Run monthly upstream sync per `docs/REPOSITORY-GOVERNANCE.md` and record in the sync log/issue #29.

### Blockers and risks
- `master`/`main` discrepancy and absent branch protections are unresolved owner decisions; automation cannot safely be enabled yet.
- D-008 SQLite decision text was copied from unmerged PR #37 context at owner direction; preserve/merge-order conflict with PR #37's `docs/DECISIONS.md` addition must be reconciled by reviewers (no implementation/dependency approved).
- No runtime validation was needed/performed; do not infer runtime behavior from governance docs.

### Safeguards / deliberately not changed
- Did not modify `master`, `develop`, existing feature branches, tags, PR bases, default branch, protections/rulesets, or workflow files.
- Did not create `main`, merge PRs, force-push/reset shared branches, add dependencies, change application/worker/runtime code, or implement M0.5.3.
- Existing M0.5.3 PR #37 branch/work was not altered.

### Next action
Owner reviews PR #40; preserve existing M0.5 branches/PRs. Next monthly sync check follows `docs/REPOSITORY-GOVERNANCE.md` and updates only `forge-upstream`; selected upstream changes require a separate reviewed PR to `develop`.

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
