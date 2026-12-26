# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: runtime proof in progress. M0.5.1 baseline/result-classification/Stage A CLI fixes are open/unmerged (PRs #3/#6/#8); M0.5.2 benchmark is open/unmerged (PR #7); M0.5.3 Stage B/C isolated-worker proof is complete on branch `m05/isolated-worker-proof` with PR #33 to `develop` (open/unmerged: https://github.com/cody15johnson/Goldforge/pull/33; recommendation proposal pending owner direction).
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

GitHub Issues are enabled. Use the corresponding native GitHub Issue for task-specific discussion; Markdown task records under `docs/issues/` remain the canonical in-repository specifications and collaboration records. (No native M0.5.3 issue has been created; Issue #5 tracks M0.5.1 Stage A.) Git commits and pull requests on `develop` are the shared communication channel. The local agent must push its feature branch/PR and update the handoff so ChatGPT can retrieve the latest state from GitHub.

## Latest session handoff (2026-12-26)

**Date:** 2026-12-26  
**Agent:** OpenCode local coding agent  
**Task(s):** M0.5.3 Stage B/C experimental isolated-worker proof (+ Stage A/B status pointers)  
**Branch:** `m05/isolated-worker-proof`, from `origin/develop` `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`  
**Commit / PR:** evidence commit `81cf79e161e` on this branch; PR #33 to `develop` opened without merging: https://github.com/cody15johnson/Goldforge/pull/33 (follow-up docs commit adds this link). PRs #3, #6, #7, #8 remain open/unmerged; do not merge without owner approval.  
**Working tree:** clean after docs commits (see git log if ahead)

### Findings
- **Build measured:** plain `develop` JAR (no unmerged PR #6/#7/#8): 34,044,519 bytes, SHA-256 `E58F80AA656ED8C8B26C71D4DBD534126F2350B40875D0596B44297900ED6AF8E`; `mvn -B clean package -pl forge-gui-desktop -am -DskipTests` → `BUILD SUCCESS`.
- **Sequential persistent JVM (`init-once`):** 36-game soak + determinism/measurement sequences gave identical outcome signatures and normalized log bodies per seed; different seeds differ; heap used stable 204–209 MB (2p) / 247–286 MB (4p). Static state is not reset: `AITimeoutTracker.SLOTS` grows +2/+4 per game, purges at >64→2; `Game.maxId` monotonic (1→36); production `simulate` recreates `FModel.reader`; memoized prefs/caches persist. Supports bounded reuse only.
- **Concurrent independent JVMs:** 1/2/4 fresh and persistent workers → 93/93 measurement games completed (0 failures/timeouts); all 140 outcome observations across suites consistent per (config, seed), 0 conflicts. Process isolation contained injected crash/hang/cancel/pre-game faults; healthy workers unaffected and replacements clean.
- **Throughput (same window):** fresh 2p games/h 74.3→127.0→196.7 (1.71×/2.65×), 4p 36.0→61.7→99.0; persistent steady-window derived 2p 647.7→924.5→1152.1 games/h, 4p 67.4→120.0→168.8 (short K, diminishing returns). 2p-w1 K=5 persistent 65.1 s vs derived 5×48.5=242.5 s fresh (3.72× less wall); 4p-w1 K=2 144.2 s vs 201.0 s (1.39×). ~37 s init dominates short horizons; steady games ~4.1–5.9 s (2p) after first 9.3–10.4 s game.
- **Memory/CPU:** peak total RSS ~0.8 GB (1 worker), ~1.4–1.6 GB (2), ~2.7–3.25 GB (4); plan ~1 GB/worker. At 4 workers ~7–8.4 of 20 logical cores busy. Practical validated range on this machine: 1–4 workers (4 ceiling); 8 only a projection.
- **Failure gaps:** develop timeout output inconsistent (1 s timeout → error classification, lingering non-daemon game thread at response; `TimeLimitedCodeBlock` interrupts without join) → recycle worker after timeout. Worker exit after completed game leaves orphan log win but no acknowledged result → durable `job_id` ledger/idempotency required (not implemented). `develop` CLI always exits 0; Stage A/PR #8 unmerged.
- **Cross-session caveat:** 2026-12-26 measurement window ran slower than M0.5.2 baseline and 2026-12-24 Stage B session for unidentified environmental reasons (fresh 2p-w1 wall 48.5 vs 42.96 s; fresh 4p-w1 100.5 vs 71.4 s); within-window comparisons are primary evidence. Details in `docs/benchmarks/m0.5.3/REPORT.md` §4.4.
- **Recommendation (proposal, not accepted):** bounded process-isolated persistent worker pool (2–4 initial workers, ~1 GB/worker), per-game seeds, durable job ledger, strict structured result validation (never exit code alone), recycle on timeout/failure/cancel and after bounded lifetime; no in-process threaded workers; fresh JVM only for recovery/reference. Not added to `docs/DECISIONS.md`.

### Implemented
- Experimental harness only under `docs/benchmarks/m0.5.3/`: `worker/PersistentWorker.java`, `harness/{gf_harness,run_experiments,analyze}.py`, `README.md`, `REPORT.md` (Stage C answers + recommendation), `raw/` (38 records, metadata, summary, logs; 373 files, ~2.27 MB, redacted).
- Updated branch docs: `docs/issues/M0.5.3-isolated-workers.md`, `docs/issues/M0.5.1-headless-baseline.md` (concise Stage A/B cross-ref), `docs/MILESTONE-0.5-STATUS.md`, `docs/MILESTONE-0.5-BACKLOG.md`, `docs/WORK-LOG.md`, `docs/AGENT-HANDOFF.md`. `docs/DECISIONS.md` unchanged (not owner-approved).

### Tests actually run
- Environment: Windows 11 10.0.26300; Ryzen AI 9 365 (10 cores/20 logical); 31.12 GiB RAM; Liberica JDK 17.0.21.1; Python 3.15.2; Maven 3.9.16.
- `C:\Python315\python.exe -u docs\benchmarks\m0.5.3\harness\run_experiments.py --suite selftest` → passed all classifier checks.
- `--suite determinism` → seq-2p ready 29.519 s / 6 games; seq-4p ready 28.660 s / 2 games; sim-call 3 calls; deterministic outcomes/logs, seeds differ.
- `--suite soak` → 36/36 games in one worker; identical per-seed outcomes/logs; slots 2→64→purge→2; clean exit 0.
- `--suite failures` (+ corrected reruns) → protocol validation rejects malformed/invalid before engine; timeout classified error (inconsistent develop output, lingering thread observed), follow-ups completed; hang killed at 2.0 s (healthy worker completed 2 games, replacement ready 56.0 s); exit-after-game unacknowledged result (orphan log 8,839 ms win, replacement ready 48.4 s); crash (halt 23)/cancel (exit 1) isolated (other worker valid games complete; replacements ready 36.9/36.8 s). All supervisor flags passed.
- `--suite measurement` → 15 fresh records (35/35 games) + 12 persistent records (58/58 games) = 93/93 completed, 0 failures/timeouts; `analyze.py` regenerated `raw/summary.json`/`.md` (38 records).
- Not run: production orchestration/protocol, full Maven suite, >4 workers, long soak beyond 36 games, non-Windows.

### Remaining
1. Owner review of PR and architecture proposal; decide merge/rebase order for PRs #6/#7/#8 vs this PR.
2. Land Stage A PR #8 (+ PR #6 classification); re-run timeout/crash scenarios on that JAR to verify clean timeout-draw/thread cleanup.
3. If direction accepted: write orchestration design/ADR; durable job ledger/idempotency/retry semantics; minimal supervisor prototype + integration tests; recycling thresholds; protocol schema/versioning.
4. Extend evidence: long multi-fixture soak (hundreds–thousands games), 6–8 worker scaling, memory/CPU profiling, fixed-power-plan re-baseline, Linux/macOS if relevant.

### Blockers and risks
- Unmerged PR #3/#6/#7/#8 overlap docs and code; docs edits based on `develop` will conflict textually with PR #7/#8 on merge.
- Timeout abort on develop leaves live non-daemon thread; worker reuse after timeout is unsafe without recycling.
- Lost result after game completion (no durable ledger) is an unsolved accounting risk.
- Cross-session timing drift; small samples (2–3 trials, K≤5); only two Commander fixtures and one Windows machine; harness protocol/classifier experimental.

### Safeguards / deliberately not changed
No application/product code, schemas, dependencies, build config, deck fixtures, resources, AI logic, or game rules were changed. No job queue, scheduler, production protocol, paid service, or deployment commitment. All experimental work is under `docs/benchmarks/m0.5.3/`. No PRs merged, no force-push, existing owner branches preserved.

### Next action
Review PR #33 for `m05/isolated-worker-proof` → `develop` (https://github.com/cody15johnson/Goldforge/pull/33); owner decides architecture proposal and merge order with PR #6/#8. After Stage A lands, re-run failure probes on the fixed build; if pool direction accepted, proceed to durable ledger + minimal supervisor design (not in this branch).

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
