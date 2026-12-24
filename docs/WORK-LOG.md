# Goldforge Work Log

Append a dated entry for each meaningful audit, implementation session, benchmark, decision, or handoff. Keep entries factual and concise. Link relevant task IDs, PRs, branches, and commits.

## 2026-12-23 — M0.5 source audit and agent collaboration setup

**Agent:** ChatGPT  
**Branch reviewed/updated:** `develop`  
**Code changes:** None  
**Runtime validation:** Not performed

### Findings
- Forge provides headless AI simulation through `forge-gui-desktop/src/main/java/forge/view/SimulateMatch.java`.
- The existing runner's ordinary batch execution is sequential; `simulateOffthreadGame()` currently returns `null`.
- An existing Flat Monte Carlo benchmark is available, but Goldforge needs a dedicated four-player Commander benchmark.
- The simulation runner records elapsed time and applies a default per-game timeout. The timeout is not a performance estimate.
- Forge has structured game events and a `PlayerController` abstraction that can support Goldforge telemetry and an independent controller, subject to integration proof.
- Required card scripts and runtime resources are coupled to Forge application initialization; the GUI module cannot be assumed removable.
- Forge Web is a useful browser-service reference, but Goldforge needs its own analytics-oriented interface and local security boundary.

### Implemented
- Added `AGENTS.md` with shared coding-agent instructions and safeguards.
- Added `docs/AGENT-HANDOFF.md` as the cross-agent checkpoint.
- Added `docs/WORK-LOG.md` as the chronological record.
- Added `docs/MILESTONE-0.5-STATUS.md`.
- Added the M0.5 backlog index and eight Markdown task records under `docs/issues/`.

### Tracking limitation
Attempted to create native GitHub Issues, but GitHub returned HTTP 410: Issues are disabled for this repository. No native issues were created. Markdown task records are canonical until Issues are enabled.

### Not performed
- No Maven build or tests.
- No headless game execution.
- No local hardware measurements.
- No parallel worker validation.
- No application code changes.

### Next
Run M0.5.1 on the local development machine. Record exact environment, commands, fixtures, seeds, outputs and limitations before moving to the performance benchmark.

## 2026-12-24 — M0.5.2 Commander performance pilot benchmark

**Agent:** OpenCode local coding agent  
**Branches:** `m05/commander-performance-benchmark` (Stage B, from `origin/develop` at `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`; PR #7 open/unmerged); Stage A fix remains separately on `fix/m05-headless-result-classification` (Issue #5, PR #6, open/unmerged); baseline docs remain on PR #3 (open/unmerged)  
**Commit:** `ba377ddfb8c8afcfa24ff74261837b67e0e7faf2` (`bench: record M0.5.2 Commander performance pilot benchmark`), plus follow-up docs link commit  
**Runtime validation:** Performed on local Windows 11 machine; benchmark commands and projections are in `docs/benchmarks/m0.5.2/REPORT.md`.

### Findings
- Clean desktop build succeeded (`mvn -B clean package -pl forge-gui-desktop -am -DskipTests`; 0 Checkstyle violations). Built jar 34,044,519 bytes, SHA-256 `4FA001E480D1669CE6C40B040F02EC4A006CEDCF2D7246C62384E58A5AC8E3A9`.
- 20 cold fresh-JVM Commander games completed: 10 2p (seeds `1001`–`1010`) and 10 4p pod (seeds `2001`–`2010`), all exit 0, 0 timeouts, 0 failures.
  - 2p cold: wall mean/median 42.959/41.075 s (range 39.325–60.460, stdev 6.308); runner game mean/median 8.425/5.844 s; peak working set mean/median 867.4/873.4 MB.
  - 4p cold: wall mean/median 71.404/69.427 s (range 54.185–85.667, stdev 10.072); runner game mean/median 36.653/37.410 s; peak working set mean/median 893.7/886.6 MB.
  - Measured sequential cold throughput: **83.80 games/hour** (2p) and **50.42 games/hour** (4p). Startup/card loading to `Simulation mode` averaged 34.275 s (2p) / 34.491 s (4p), ~79.8% / ~48.3% of mean wall. Average CPU ~2.3 active logical cores. Bare `java -version` control mean 0.1084 s.
- Two multi-game single-JVM runs (`-n 5` each; 2p seed 9001, 4p seed 9002) completed all 10 games with exit 0 and 0 timeouts. Steady-state incremental intervals (games 2–5) averaged 3.582 s (2p, range 2.748–4.707) and 49.392 s (4p, median 40.153, range 26.876–90.386, high variance); peak working set reached 1,214.3 MB (2p) and 927.9 MB (4p).
- Repeated baseline seeds 1001 and 2001 reproduced M0.5.1 winners/turns with similar game times but 6–8 s higher session startup than the earlier single baseline runs (uncontrolled OS/session state).
- 100/500/1000-game times are projections from measured statistics, not measured batches (100/500/1000 2p cold mean wall: 1.193/5.966/11.933 h; 4p: 1.983/9.917/19.834 h). No 25/100/500-game batches or Flat Monte Carlo comparison were run. Outcome frequencies are not authoritative win rates until Stage A PR #6 merges.

### Implemented
- Added reproducible sequential harness `docs/benchmarks/m0.5.2/run_benchmark.py` (cold, multi-game, and JVM control modes; isolated profiles; timestamp parsing; Windows process peak working-set/CPU sampling; raw CSV/JSON and summary generation).
- Added raw artifacts under `docs/benchmarks/m0.5.2/raw/` (`raw_runs.json`, `raw_runs.csv`, `raw_games.csv`, `jvm_control.csv`, `summary.json`, sanitized `logs/*.log`) and human-readable `docs/benchmarks/m0.5.2/REPORT.md`.
- Updated `docs/issues/M0.5.2-commander-performance.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/WORK-LOG.md`, and `docs/AGENT-HANDOFF.md`.

### Not performed / safeguards
- No application/model code, AI/rules/cards/decks, build config, dependencies, parallel execution, or resource extraction changes. No paid services. No PR merged. Raw/log artifacts checked for local absolute paths (none found).
- Full 25/100/500/1000-game batches, multi-seed steady-state repeats, Flat Monte Carlo, heap/GC instrumentation, worker concurrency/memory scaling, and non-Windows runs were not executed. No Maven tests were run for this docs/data-only branch.

### Next
Review Stage B PR #7 (owner approval required; do not merge), then proceed to M0.5.3 isolated worker proof using these fixtures and baseline while accounting for the unmerged Stage A correctness fix.
