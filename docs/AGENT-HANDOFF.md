# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: source audit and task definition. No M0.5 implementation or local runtime benchmark has yet been verified by this audit.
- Preferred deployment direction to validate: local Goldforge service with browser UI; optional remote workers later. This is a direction to test, not a final deployment commitment.
- AI direction: Forge AI is the initial baseline/transitional option; an independent Goldforge controller is the intended end state.
- Constraints: no mandatory paid services; keep user data local by default; no implementation outside explicitly authorized issue scope; do not merge without owner approval.

## Read first

- `AGENTS.md`
- `docs/PROJECT-VISION.md`
- `docs/ROADMAP.md`
- `docs/ARCHITECTURE.md`
- `docs/DECISIONS.md`
- `docs/MILESTONE-0.5-STATUS.md`
- Relevant GitHub issue and pull request.

## Latest verified checkpoint

- Source-level audit reviewed the Goldforge `develop` branch.
- Forge has a headless simulation entry point at `forge-gui-desktop/src/main/java/forge/view/SimulateMatch.java`.
- The existing runner executes its normal game loop sequentially; `simulateOffthreadGame()` currently returns `null`.
- A Forge Flat Monte Carlo benchmark exists at `forge-gui-desktop/src/test/java/forge/ai/FlatMonteCarloBenchmark.java`, but it is not a substitute for a four-player Commander workload benchmark.
- The runner has a default per-game timeout (120 seconds in the inspected source) and reports per-game elapsed time.
- Forge has structured game events and an abstract `PlayerController` seam, but Goldforge-owned telemetry and controller integration remain to be proven.
- Forge resources and initialization are substantially coupled to `forge-gui`; do not assume the module can simply be removed.
- Forge Web is a useful local browser-service reference, not a ready-made Goldforge analytics UI.
- No clean build, runtime simulation, local hardware benchmark, or concurrency test was executed during the source audit.

## Current M0.5 work queue

See the M0.5 GitHub issues and `docs/MILESTONE-0.5-STATUS.md`. Planned workstreams:
1. Establish clean headless simulation baseline.
2. Measure performance on representative Commander workloads.
3. Prove isolated worker execution and reproducibility.
4. Map and isolate required Forge runtime resources.
5. Prove a Goldforge-owned engine adapter.
6. Define and capture structured telemetry.
7. Prove the independent AI controller integration seam.
8. Evaluate the local browser service and packaging boundary.

## Latest session handoff

**Date:** 2026-12-23  
**Agent:** ChatGPT source-audit session  
**Branch reviewed:** `develop`  
**Code changes:** None  
**Runtime tests:** None

### Findings
Source-level findings are summarized in `docs/MILESTONE-0.5-STATUS.md` and the relevant GitHub issues.

### Implemented
No application code or runtime configuration changed. This handoff protocol and companion agent instructions are project documentation.

### Remaining
Execute the M0.5 proof-of-concepts on a local development machine, beginning with the clean simulation baseline and performance measurement.

### Safeguards
Do not interpret source-level feasibility as runtime validation. Do not infer throughput or hardware requirements until actual measurements exist. Do not begin broad Forge resource extraction or parallelization before a minimal proof and regression tests.

### Next action
Start with the baseline simulation issue. Capture the exact OS, CPU, RAM, Java version, Forge commit, build command, deck fixtures, seeds, and results. Update this file and the issue before moving to larger performance runs.

## Handoff template

Replace the “Latest session handoff” section above with the newest checkpoint, preserving older history in `docs/WORK-LOG.md`.

```markdown
**Date:** YYYY-MM-DD  
**Agent:** [ChatGPT / local agent name]  
**Issue(s):** #...  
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
