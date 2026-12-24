# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: runtime proof in progress; M0.5.1 baseline/correctness PRs and M0.5.2 benchmark PR open/unmerged; Stage A CLI validation PR pending; M0.5.3 isolated-worker proof next.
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

GitHub Issues are enabled. Use the corresponding native GitHub Issue for task-specific discussion; Markdown task records under `docs/issues/` remain the canonical in-repository specifications and collaboration records. Git commits and pull requests on `develop` are the shared communication channel. The local agent must push its feature branch/PR and update the handoff so ChatGPT can retrieve the latest state from GitHub.

## Latest verified checkpoint

**Date:** 2026-12-24  
**Agent:** OpenCode local coding agent  
**Task:** M0.5.1 Stage A (CLI input-validation follow-up to PR #6)  
**Branch:** `fix/m05-cli-input-validation` (PR #8, open/unmerged: https://github.com/cody15johnson/Goldforge/pull/8), from `origin/develop` `fa3a4c4c220`  
**Commits:** `f9993218496` (re-applied PR #6 implementation `456cdf4de2d`), `904cab0c6c5` (validation/tests), `d8a66ddb2fc` (docs), plus PR-link follow-up  
**Working tree:** clean after docs commit; PR #8 is open/unmerged

### Findings
- `origin/develop` does not include PR #6 (`27ade497256`, open/unmerged), so the Stage A branch re-applies its exit-code/result-classification implementation commit to satisfy the 0/1/2 exit contract.
- Original CLI parser indexed missing option values and let numeric/enum parse exceptions escape (reproduced with rebuilt JAR: exit 1 stack traces for missing `-n` and `-n abc`).
- `GameType` initializes through `Localizer`, so `-f` validation runs after `FModel.initialize`; all other option checks run before card-DB startup.

### Implemented
- `SimulateMatch.parseAndValidateArguments` validates option presence/values before indexing/parsing, returning controlled stderr diagnostics + exit 2.
- Added `SimulateMatchCliValidationTest` (19 invalid cases + valid options) and extended `HeadlessSimulationExitCodeTest` (forked-JVM malformed option matrix + valid 2p Commander seed 1001 process probe).

### Tests actually run
- `mvn -B -pl forge-gui-desktop -am test -Dtest=SimulateMatchCliValidationTest,SimulateMatchResultTest -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false` → 28 passed; Checkstyle 0 violations.
- `mvn -B -pl forge-gui-desktop -am test -Dtest=HeadlessSimulationExitCodeTest -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false` → 4 passed (142.4 s).
- `mvn -B -pl forge-gui-desktop -am package -DskipTests` → BUILD SUCCESS; rebuilt JAR SHA-256 `8e68a2345afca1623173aa0f0a4d76dab87ce2b3340060b8e8df2287af8860d2`.
- Rebuilt-JAR probes: malformed option cases exit 2 (<1 s each; invalid `-f` 30.0 s); missing deck exit 2 (28.1 s); valid 2p seed 1001 exit 0 (34.268 s, 4680 ms game); timeout draw `-c 1` exit 0 (29.425 s, `Timeout Draw`, 0–0, no winner).
- Not run: full Maven suite, tournament process probes, `forge-game` tests this session.

### Remaining
- Commit/push docs, open Stage A PR to `develop`, post Issue #5 comment (do not merge).
- Start M0.5.3 proof on a separate branch from latest `origin/develop`; keep PR #6/#7 untouched.

### Blockers and risks
- Stage A branch overlaps PR #6 because PR #6 is unmerged and Stage A had to branch from `develop`; owner must choose rebase/merge order.
- Invalid `-f` and deck-loading errors still pay Forge startup (~30 s) before exit 2.
- Bare `-mc` remains `on`; values beginning with `-` are parsed as option tokens.

### Safeguards / deliberately not changed
No build/dependency/deck/resource/AI/game-rule changes; no broad parser redesign; no merges or force-push.

### Next action
Open PR `fix/m05-cli-input-validation` → `develop`, link it in docs/Issue #5, then execute M0.5.3 isolated-worker proof separately.

## Superseded source-audit checkpoint (2026-12-23)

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

## Superseded session handoff (2026-12-23)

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
