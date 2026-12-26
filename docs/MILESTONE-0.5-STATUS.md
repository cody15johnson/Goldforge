# Milestone 0.5 — Architecture Proof of Concept

**Status:** Source audit complete; runtime proof in progress. M0.5.2 benchmark (PR #7) and M0.5.1 Stage A/baseline work (PRs #3, #6, #8) are open/unmerged; M0.5.3 Stage B/C isolated-worker experimental proof is complete on branch `m05/isolated-worker-proof` with PR #33 to `develop` (open/unmerged: https://github.com/cody15johnson/Goldforge/pull/33; recommendation proposal pending owner direction).  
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

## Runtime proof checkpoint (2026-12-26)

- **M0.5.1 Stage A (PR #8, open/unmerged)** — CLI input-validation hardening on `fix/m05-cli-input-validation`: controlled stderr + exit 2 for missing/invalid option values (all validated before `FModel.initialize` except deferred `-f` enum check); re-applies PR #6's unmerged result/exit plumbing so exits 0/1/2 work on the branch. Tests actually run: 28 + 4 passed; rebuilt-JAR probes confirmed exit 2 malformed input and clean exit 0 valid/timeout-draw runs. PR #6 remains open/unmerged with overlapping code; owner must choose merge/rebase order. Evidence: `docs/issues/M0.5.1-headless-baseline.md`, `docs/WORK-LOG.md`.
- **M0.5.2 benchmark (PR #7, open/unmerged)** — 20 cold fresh-JVM games + 10 multi-game games on the `develop` JAR; baseline cold mean wall 42.96 s (2p) / 71.40 s (4p), game mean 8.42 s / 36.65 s, peak working set ~867 / 894 MB. Evidence: `docs/benchmarks/m0.5.2/REPORT.md` on `m05/commander-performance-benchmark`.
- **M0.5.3 Stage B/C (experimental proof; PR #33 open/unmerged: https://github.com/cody15johnson/Goldforge/pull/33)** — branch `m05/isolated-worker-proof` from `origin/develop` `fa3a4c4c220` (evidence commit `81cf79e161e`), no production changes; all work under `docs/benchmarks/m0.5.3/`. Report: `docs/benchmarks/m0.5.3/REPORT.md`; raw: `docs/benchmarks/m0.5.3/raw/` (38 records, 27 measurement trials). Measured on plain `develop` JAR `E58F80…AF8E` with M0.5.2 fixtures.
  - **Sequential persistent JVM:** 36-game soak + determinism/measurement runs: same seed reproduced identical outcomes/normalized logs; different seeds differ; heap used stable (204–209 MB 2p, 247–286 MB 4p); static state is not reset (`AITimeoutTracker.SLOTS` grows/purges at >64→2, `Game.maxId` monotonic, `FModel.reader` recreated by production `simulate`, memoized prefs/caches persist). Reuse safe only as a bounded-worker assumption on tested fixtures.
  - **Concurrency 1/2/4 workers:** 93/93 measurement games completed (0 failures/timeouts); all 140 outcome observations across suites consistent per seed. Fresh 2p games/h 74.3→127.0→196.7 (1.71×/2.65×), 4p 36.0→61.7→99.0; persistent steady derived 2p 647.7→924.5→1152.1 games/h, 4p 67.4→120.0→168.8 (short K, diminishing returns). Same-window 2p-w1 K=5 persistent 65.1 s vs derived 5×48.5 s fresh (3.72× less wall; 4p-w1 1.39×). Peak total RSS roughly linear: ~0.8 GB (1 worker), ~1.4–1.6 GB (2), ~2.7–3.25 GB (4); budget ~1 GB/worker; CPU only ~7–8.4 of 20 logical cores at 4 workers. Validated range on this machine: 1–4 workers (4 as ceiling; 8 projected only).
  - **Failure/recovery:** worker crash/hang/cancellation isolated; supervisor killed timed-out/hung workers; replacements ready cleanly (~37–56 s). Timeout on develop classified as error (inconsistent output) and leaves a live non-daemon game thread (must recycle worker); worker dying after game completion loses acknowledged result (needs durable job ledger/idempotency, not implemented).
  - **Cross-session caveat:** measurement-window timings were slower than M0.5.2 and the 2026-12-24 Stage B session for an unidentified environmental reason; within-window comparisons are the primary evidence. Details/limitations in REPORT.md §4.4.
  - **Recommendation (proposal pending owner direction):** bounded process-isolated persistent worker pool (2–4 initial workers, ~1 GB/worker budget), per-game seeds, durable `job_id` ledger, strict structured result validation, recycle on timeout/failure/cancel and bounded lifetime; no in-process threaded workers; fresh JVM only for recovery/reference. Not added to `docs/DECISIONS.md` because not owner-approved.

## Workstreams and exit criteria

### 0.5.1 — Clean headless simulation baseline

- Build from a clean checkout using documented Java/Maven versions.
- Run a small two-player smoke test and a four-player Commander pod.
- Record startup, initialization, game duration, timeout, failure, and result behavior.
- Record exact commit, Java version, OS, hardware, commands, deck fixtures, and seeds.

**Exit:** Another developer can reproduce the same baseline procedure and obtain valid structured results.

### 0.5.2 — Simulation performance benchmark

- Benchmark 10, 25, 100, and 500-game workloads where practical.
- Include representative Commander archetypes, not only simple decks.
- Compare standard Forge AI and optional Flat Monte Carlo AI.
- Record elapsed time, games/minute, median and distribution of game durations, CPU, RAM, heap/GC, timeouts, and incomplete games.
- Separate engine startup/card loading from steady-state game execution.
- Do not extrapolate from two-player Constructed tests to multiplayer Commander.

**Exit:** Publish a reproducible local performance report and a deployment recommendation based on measurements, not estimates.

### 0.5.3 — Isolated simulation workers

- Establish one-worker baseline, then test 2 and 4 workers; test higher concurrency only when resource headroom permits.
- Prefer process isolation initially unless evidence supports safe in-process concurrency.
- Test per-game seed assignment, reproducibility, crash isolation, timeout, cancellation, partial-batch recovery, and result persistence.
- Measure throughput scaling and memory per worker.

**Stage B/C checkpoint (2026-12-26):** experimental proof complete on branch `m05/isolated-worker-proof` (PR #33 to `develop`, open/unmerged: https://github.com/cody15johnson/Goldforge/pull/33); recommendation is a proposal pending owner direction. 1/2/4 worker measurements, determinism/soak, failure/cancellation isolation and Stage C answers are in `docs/benchmarks/m0.5.3/REPORT.md`. Not implemented: durable job ledger/idempotency, production supervisor/protocol.

**Exit:** Worker orchestration has demonstrated safe isolation and measured concurrency behavior. *Partially met: isolation/throughput/memory evidence exists; durable result persistence/retry accounting and owner acceptance of architecture remain open.*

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

Preferred direction to validate: local-first service with browser UI and an optional remote worker interface. This remains provisional until benchmark results are available.

## Reporting requirements

For every workstream, update:
- The associated GitHub issue with findings, commands, results, blockers, and evidence.
- `docs/WORK-LOG.md` with a dated session summary.
- `docs/AGENT-HANDOFF.md` with the latest actionable checkpoint.
- `docs/DECISIONS.md` only when an owner-approved lasting decision is made.

See `AGENTS.md` for collaboration and safety rules.
