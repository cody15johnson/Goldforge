# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: source audit complete; runtime proof pending.
- Preferred deployment direction to validate: local Goldforge service with browser UI; optional remote workers later. This is provisional, not a final deployment commitment.
- AI direction: Forge AI is the initial baseline/transitional option; an independent Goldforge controller is the intended end state.
- Constraints: no mandatory paid services; keep user data local by default; no implementation outside explicitly authorized task scope; do not merge without owner approval.

## Read first

- `AGENTS.md`
- `docs/PROJECT-VISION.md`
- `docs/ROADMAP.md`
- `docs/ARCHITECTURE.md`
- `docs/DECISIONS.md`
- `docs/MILESTONE-0.5-STATUS.md`
- `docs/MILESTONE-0.5-BACKLOG.md`
- The relevant file under `docs/issues/`.

## Shared task tracking

GitHub Issues are disabled in this repository (create-issue API returned HTTP 410). Until the owner enables them, the canonical tickets are Markdown files linked from `docs/MILESTONE-0.5-BACKLOG.md`. Git commits and pull requests on `develop` are the shared communication channel. The local agent must push its feature branch/PR and update the handoff so ChatGPT can retrieve the latest state from GitHub.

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
Source-level findings are summarized in `docs/MILESTONE-0.5-STATUS.md`. GitHub Issues are disabled, so Markdown task records are the canonical tickets until the repository owner enables Issues.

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
- GitHub Issues are disabled at repository level; enable them in repository Settings if native issue tracking is desired.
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
