# Milestone 0.5 — Architecture Proof of Concept

**Status:** M0.5.1 baseline and Stage A correctness fix are in open PRs (#3 and #6); M0.5.2 pilot Commander benchmark completed with raw data and report in open Stage B PR #7. M0.5.3 worker proof is next.  
**Integration branch:** `develop`.

## Objective

Resolve the highest-risk architecture questions with small, independently verifiable experiments before committing to a deployment model or large-scale implementation.

M0.5 is not a mandate to build the complete application. Each work item should establish evidence, document limitations, and recommend the next step.

## Source-audit baseline

The source-level audit identified the following:

| Area | Existing foundation | Proof still required |
|---|---|---|
| Headless simulation | Forge `SimulateMatch` CLI runner | Clean build and reproducible Commander runs |
| Performance measurement | Per-game elapsed time and Flat Monte Carlo benchmark | Representative multiplayer workload measurements |
| Parallel execution | Separate-process integration patterns and thread-local random support | Goldforge worker lifecycle, isolation, throughput and failure recovery |
| Runtime resources | Forge resource tree and installer packaging | Minimal manifest and headless initialization |
| Engine boundary | Forge game APIs | Goldforge-owned adapter independent of Forge UI |
| Telemetry | Game event bus and game log | Stable Goldforge event/result schema |
| AI integration | Abstract `PlayerController` and Forge AI | Goldforge controller factory/injection proof |
| Browser service | Forge Web Java server and browser client | Goldforge local API/UI boundary and localhost security |

These are source observations, not runtime validation results.

## Workstreams and exit criteria

### 0.5.1 — Clean headless simulation baseline

- Build from a clean checkout using documented Java/Maven versions.
- Run a small two-player smoke test and a four-player Commander pod.
- Record startup, initialization, game duration, timeout, failure, and result behavior.
- Record exact commit, Java version, OS, hardware, commands, deck fixtures, and seeds.

**Exit:** Another developer can reproduce the same baseline procedure and obtain valid structured results.

**Status (2026-12-24):** Baseline completed on Windows 11 / AMD Ryzen AI 9 365 / ~31.12 GiB RAM / BellSoft LibericaJDK 17.0.21.1 / Maven 3.9.16; PR #3 (open/unmerged). Baseline defects (timeout/draw misclassified as player win; missing/invalid decks and execution failures exited 0) are fixed and tested on `fix/m05-headless-result-classification` (Issue #5; implementation commit `456cdf4de2d64a3e8ce2b85de1046550dbc94b74`; PR #6, open/unmerged). Tests passed: 7 result-classification tests, 2 forked-JVM exit-code tests, 15-test desktop subset, and 23 forge-game tests. Timeout vs ordinary draw cause is distinguished only at runner status/output (`TIMEOUT_DRAW` vs `DRAW`), not as a distinct engine `GameEndReason`; a draw-cause field in the future adapter result schema is the proposed smallest extension.

### 0.5.2 — Simulation performance benchmark

- Benchmark 10, 25, 100, and 500-game workloads where practical.
- Include representative Commander archetypes, not only simple decks.
- Compare standard Forge AI and optional Flat Monte Carlo AI.
- Record elapsed time, games/minute, median and distribution of game durations, CPU, RAM, heap/GC, timeouts, and incomplete games.
- Separate engine startup/card loading from steady-state game execution.
- Do not extrapolate from two-player Constructed tests to multiplayer Commander.

**Exit:** Publish a reproducible local performance report and a deployment recommendation based on measurements, not estimates.

**Status (2026-12-24):** Pilot benchmark completed on branch `m05/commander-performance-benchmark` from `develop` at `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`; report and raw artifacts at `docs/benchmarks/m0.5.2/` (Stage B PR #7 open/unmerged; docs/data-only, no product code). Clean build succeeded; 20 cold fresh-JVM Commander games (10 2p seeds `1001`–`1010`, 10 4p pod seeds `2001`–`2010`) and 10 games in two 5-game single-JVM runs all completed with exit 0, 0 timeouts, 0 failures. Measured sequential cold throughput: 2p **83.80 games/hour** (wall median 41.075 s; game median 5.844 s; peak RSS median 873.4 MB), 4p **50.42 games/hour** (wall median 69.427 s; game median 37.410 s; peak RSS median 886.6 MB). Startup to `Simulation mode` averaged ~34.3–34.5 s and was ~79.8% of 2p mean wall / ~48.3% of 4p mean wall; average CPU was ~2.3 active cores. Multi-game single-JVM steady-state intervals (games 2–5) averaged 3.582 s (2p) and 49.392 s (4p, high variance) in one pilot run per config. 100/500/1000-game times are projections only, not measured batches; 25/100/500-game batches and Flat Monte Carlo were not run. Outcome labels are not authoritative win rates until Stage A PR #6 merges. Provisional direction: local-first sequential execution with a process-isolated persistent-worker proof (M0.5.3) next; final local-vs-hosted choice awaits worker concurrency/memory scaling and larger batches.

### 0.5.3 — Isolated simulation workers

- Establish one-worker baseline, then test 2 and 4 workers; test higher concurrency only when resource headroom permits.
- Prefer process isolation initially unless evidence supports safe in-process concurrency.
- Test per-game seed assignment, reproducibility, crash isolation, timeout, cancellation, partial-batch recovery, and result persistence.
- Measure throughput scaling and memory per worker.

**Exit:** Worker orchestration has demonstrated safe isolation and measured concurrency behavior.

### 0.5.4 — Runtime resource inventory and isolation

- Trace required scripts, card definitions, tokens, edition data, formats, AI profiles, and initialization services.
- Identify dependencies on Forge GUI abstractions and unrelated game modes.
- Produce a versioned resource manifest and initialization map.
- Determine which resources can update independently from engine code.

**Exit:** A tested minimum runtime resource set and a compatibility/update proposal exist. Do not remove `forge-gui` merely to satisfy a desired module boundary.

### 0.5.5 — Goldforge engine adapter

- Define a Goldforge-owned engine/session interface.
- Initialize Forge, load a deck, construct a Commander pod, execute a game, and return a structured result through that interface.
- Keep Forge UI types out of the public Goldforge boundary where practical.
- Document unavoidable Forge coupling.

**Exit:** A minimal end-to-end game executes through the adapter without invoking Forge's gameplay UI.

### 0.5.6 — Structured telemetry

- Define stable experiment, game, player, event, decision, and result records.
- Capture seed, engine/data versions, deck and AI versions, seat, pod, format/configuration, outcome, turn count, and timing.
- Capture structured game events and a minimal AI decision trace.
- Separate information visible to an AI from hidden engine state.

**Exit:** A completed game produces a reproducible, queryable record with documented information boundaries.

### 0.5.7 — Independent AI controller seam

- Demonstrate selection between Forge AI and a Goldforge-owned controller through an explicit factory/adapter.
- Keep Forge AI available as the baseline.
- Do not attempt to implement the complete strategic AI in this proof-of-concept.

**Exit:** A minimal Goldforge controller can be injected and execute legal decisions in a test game; integration limitations are documented.

### 0.5.8 — Local browser service and packaging evaluation

- Compare a Goldforge-owned local service with selective reuse of Forge Web infrastructure.
- Prototype API lifecycle and browser connectivity.
- Default to localhost binding, no automatic port forwarding, and local data storage.
- Document desktop packaging, updates, service startup/shutdown, and optional future remote workers.

**Exit:** A deployment architecture decision is supported by a working local connectivity proof and security review.

## Recommended execution order

1. 0.5.1 baseline.
2. 0.5.2 performance benchmark.
3. 0.5.3 worker proof.
4. 0.5.4 resource inventory (can proceed in parallel with benchmark research).
5. 0.5.5 engine adapter.
6. 0.5.6 telemetry.
7. 0.5.7 AI controller seam.
8. 0.5.8 local browser service evaluation (research can proceed earlier; final choice should use measured workload data).

## Deployment decision criteria

Do not select hosted execution merely because a workload takes 30 minutes. Evaluate:
- Typical and high-percentile local job duration.
- Local throughput and resource use.
- Whether users can leave jobs running asynchronously.
- Worker concurrency and memory scaling.
- Expected workload frequency and acceptable turnaround.
- Cost and operational burden of remote execution.
- Privacy, offline use, and user-data handling.

Preferred direction to validate: local-first service with browser UI and an optional remote worker interface. This remains provisional; the M0.5.2 pilot supports local-first and a persistent-worker proof next, while final deployment architecture awaits M0.5.3 worker scaling plus larger batch measurements.

## Reporting requirements

For every workstream, update:
- The associated GitHub issue with findings, commands, results, blockers, and evidence.
- `docs/WORK-LOG.md` with a dated session summary.
- `docs/AGENT-HANDOFF.md` with the latest actionable checkpoint.
- `docs/DECISIONS.md` only when an owner-approved lasting decision is made.

See `AGENTS.md` for collaboration and safety rules.
