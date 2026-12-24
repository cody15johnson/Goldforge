# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: M0.5.1 baseline and Stage A correctness fix are in open PRs (#3 baseline docs, #6 fix for Issue #5); M0.5.2 pilot Commander performance benchmark is complete with raw data/report on `m05/commander-performance-benchmark` (open Stage B PR; link added after creation). M0.5.3 isolated-worker proof is next.
- Preferred deployment direction to validate: local Goldforge service with browser UI; optional remote workers later. This remains provisional; M0.5.2 pilot data supports local-first sequential/persistent-worker investigation next, not a final deployment commitment.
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

GitHub Issues are enabled on `cody15johnson/Goldforge`. Native issues include #1 Dedicated Deck Management & Editor, #2 Player Collection Management, #4 Interactive Gameplay epic, and #5 M0.5.1 headless timeout/draw and exit-code follow-up. The Markdown files under `docs/issues/` remain the detailed in-repository task specifications and collaboration records (there is no separate native issue for M0.5.2; its record is `docs/issues/M0.5.2-commander-performance.md`). Git pull requests to `develop` are the review channel; local agents must push feature branches and PRs and update the handoff. Run `gh` with `-R cody15johnson/Goldforge` because the local `origin` is the Goldforge fork while default `gh` resolution can fall back to upstream `Card-Forge/forge`.

## Latest verified checkpoint

- **M0.5.1 baseline (PR #3, open/unmerged):** clean build and headless 2p seed 1001 / 4p pod seed 2001 runs succeeded on Windows 11 / AMD Ryzen AI 9 365 / ~31.12 GiB RAM / BellSoft LibericaJDK 17.0.21.1 / Maven 3.9.16; repeatable winners/turns. Baseline surfaced timeout/draw misclassification (reported player wins) and missing/invalid-deck/failure exit 0.
- **Stage A fix (Issue #5, PR #6, open/unmerged; implementation commit `456cdf4de2d64a3e8ce2b85de1046550dbc94b74`):** timeout draws report `Timeout Draw`/0–0/no winner and exit 0; ordinary draws preserve loss reasons and exit 0; missing/invalid/unloadable decks exit 2; execution failures exit 1; normal wins preserve behavior. Tests passed: 7 result tests, 2 forked-JVM exit-code tests, 15-test desktop subset, 23 forge-game tests. Limitation: timeout vs ordinary draw cause only distinguished at runner status/output (`TIMEOUT_DRAW` vs `DRAW`), not engine `GameEndReason`; proposed adapter result-schema draw-cause field is the smallest extension.
- **M0.5.2 pilot benchmark (branch `m05/commander-performance-benchmark` from `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`; docs/data only):** clean build succeeded, jar SHA-256 `4FA001E480D1669CE6C40B040F02EC4A006CEDCF2D7246C62384E58A5AC8E3A9`; raw data and report in `docs/benchmarks/m0.5.2/`. 20 cold fresh-JVM runs (10 2p seeds 1001–1010, 10 4p pod seeds 2001–2010) and 10 games in two 5-game single-JVM runs all completed exit 0 with 0 timeouts/failures. 2p cold wall median 41.075 s / game median 5.844 s / throughput 83.80 games/hour; 4p cold wall median 69.427 s / game median 37.410 s / throughput 50.42 games/hour; startup mean ~34.3–34.5 s; peak RSS median ~873–887 MB (up to 1,214 MB in 2p multi-game run); average CPU ~2.3 active logical cores. Single-JVM steady-state intervals (games 2–5) mean 3.582 s (2p) and 49.392 s (4p, high variance). 100/500/1000-game times are projections only; no 25/100/500-game batches, Flat Monte Carlo, heap/GC instrumentation, or parallel workers were tested.
- Outcome labels in M0.5.2 are sanity checks only, not authoritative win rates, because Stage A PR #6 is unmerged.
- No PR has been merged; stage branches are `m0.5.1-headless-baseline` (PR #3), `fix/m05-headless-result-classification` (PR #6), and `m05/commander-performance-benchmark` (PR pending link).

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

**Date:** 2026-12-24  
**Agent:** OpenCode local coding agent  
**Task(s):** M0.5.2 Commander performance pilot benchmark (Stage B); cross-references M0.5.1 baseline/Stage A PRs #3 and #6  
**Branch:** `m05/commander-performance-benchmark`, created from `origin/develop` at `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`  
**Commit:** benchmark commit plus follow-up docs link commit (see branch head)  
**PR:** open to `develop` (URL recorded in follow-up docs commit; unmerged, owner approval required)  
**Working tree:** clean after follow-up docs commit

### Findings
- Clean build and 20 cold fresh-JVM Commander games (10 2p seeds 1001–1010; 10 4p pod seeds 2001–2010) completed with exit 0, 0 timeouts, 0 failures; 10 games in two `-n 5` single-JVM pilot runs also completed exit 0, 0 timeouts.
- 2p cold wall mean/median 42.959/41.075 s (min 39.325, max 60.460, stdev 6.308); game execution mean/median 8.425/5.844 s; peak RSS mean/median 867.4/873.4 MB; measured sequential throughput 83.80 games/hour.
- 4p cold wall mean/median 71.404/69.427 s (min 54.185, max 85.667, stdev 10.072); game execution mean/median 36.653/37.410 s; peak RSS mean/median 893.7/886.6 MB; measured sequential throughput 50.42 games/hour.
- Startup to `Simulation mode` averaged 34.275 s (2p) / 34.491 s (4p) and dominated 2p wall (~79.8%) but not 4p (~48.3%); bare `java -version` control mean 0.1084 s. Average CPU ~2.3 active logical cores in cold runs.
- Multi-game single-JVM steady-state intervals (games 2–5) averaged 3.582 s (2p; median 3.4365; range 2.748–4.707) and 49.392 s (4p; median 40.153; range 26.876–90.386, 1 outlier 90.386, stdev 29.977). Only one 5-game run per configuration; 4p reuse estimate is low-confidence.
- 100/500/1000-game times in the report are projections only, not measured batches. 25/100/500-game batches and optional Flat Monte Carlo comparison were not run.
- Repeated seeds 1001/2001 matched baseline winners/turns; game times changed −1.3%/+4.8%, while this session's startup was 6.148 s / 8.041 s slower than the single earlier baseline runs (uncontrolled OS/session state; source/resources unchanged since baseline, only docs commits).
- Outcome labels are not authoritative win rates because Stage A PR #6 is unmerged, though no timeouts/failures occurred in this benchmark.

### Implemented
- `docs/benchmarks/m0.5.2/run_benchmark.py`: sequential cold/multi-game/JVM-control benchmark harness with isolated temp profiles, timestamp event parsing, Windows process peak working-set/CPU sampling, raw CSV/JSON, logs, summary/projections, resume/summarize support.
- `docs/benchmarks/m0.5.2/raw/`: `raw_runs.json`, `raw_runs.csv`, `raw_games.csv`, `jvm_control.csv`, `summary.json`, `logs/*.log` (20 cold + 2 multi-game logs; sanitized of local absolute paths).
- `docs/benchmarks/m0.5.2/REPORT.md`: full environment, methodology, statistics, baseline comparison, projections, reuse interpretation, limitations.
- Updated `docs/issues/M0.5.2-commander-performance.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/WORK-LOG.md`, and `docs/AGENT-HANDOFF.md`.

### Tests and validation actually run
- Clean build: `mvn -B clean package -pl forge-gui-desktop -am -DskipTests` (JAVA_HOME BellSoft LibericaJDK 17, Maven 3.9.16) -> `BUILD SUCCESS`, 2:34 min; 0 Checkstyle violations per built module; 2 recorded warnings (platform locale date/time formatting, `jre.path not set`). Jar 34,044,519 bytes; SHA-256 `4FA001E480D1669CE6C40B040F02EC4A006CEDCF2D7246C62384E58A5AC8E3A9`.
- Benchmark: `C:\Python315\python.exe docs/benchmarks/m0.5.2/run_benchmark.py --mode all --out-dir docs/benchmarks/m0.5.2/raw` -> exit 0; 10 JVM controls + 22 simulator process runs; 30 completed games; 0 timeouts; 0 nonzero exits; sequential only.
- Re-summary: `--mode summarize --out-dir docs/benchmarks/m0.5.2/raw` -> exit 0.
- Environment: Windows 11 Home 10.0.26300 64-bit, AMD Ryzen AI 9 365 w/ Radeon 880M (10 cores/20 logical, reported 2000 MHz), 33,412,730,880 bytes RAM, Balanced power plan, BellSoft LibericaJDK 17.0.21.1+5-LTS, Maven 3.9.16, Python 3.15.2; standard Forge resources unchanged (34,491 card files, 865 token files read per cold JVM); `-c 120`.
- Not run / limitations: no Maven tests for this docs/data branch (no product code changed); no 25/100/500/1000-game batches, Flat Monte Carlo, heap/GC profiling, parallel workers, resource-minimized runs, non-Windows runs. 10 cold runs/config and only 4 steady-state intervals/config from one run.

### Remaining
- Review/open merge decisions for PR #3, Stage A PR #6 (Issue #5), and this Stage B PR (do not merge without owner approval).
- Rebase Stage B after Stage A/baseline docs merge if needed to resolve shared edits in status/work-log/handoff.
- Proceed to M0.5.3 isolated worker proof using these fixtures/baseline: per-game reseeding, clean reset/isolation, 2/4-worker scaling, memory per worker, timeout/cancellation, crash recovery.
- Optional later: larger sequential batches, multi-seed steady-state repeats, Flat Monte Carlo comparison, heap/GC telemetry, resource-minimized startup.

### Blockers and risks
- No execution blockers. Small sample sizes and uncontrolled machine state limit tail-confidence; 4p steady-state reuse estimate has high variance.
- Stage A correctness fix is unmerged; do not present benchmark outcomes as win rates.
- Portions of 0.5.2 scope (25/100/500 measured batches, Flat Monte Carlo, final local-vs-hosted deployment recommendation) remain open; current recommendation is provisional local-first plus persistent-worker prototype next.

### Safeguards / deliberately not changed
- No application/result-model/architecture refactor, AI/rules/cards/decks, dependencies, build configuration, parallel execution, persistent worker, or paid services. No PR merged; no production data/secrets touched.

### Next action
- Owner review of Stage B PR and Stage A PR #6. After decisions, merge in owner-approved order and start M0.5.3 worker proof from updated `develop`; use `docs/benchmarks/m0.5.2/REPORT.md` and raw JSON/CSV as the baseline evidence.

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
