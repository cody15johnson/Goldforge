# Milestone 0.5 — Architecture Proof of Concept

**Status:** M0.5.1 clean headless baseline executed; timeout/draw classification and failure-exit defects diagnosed; M0.5.2+ pending.  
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

## M0.5.1 executed baseline (2026-12-23)

- Environment: Windows 11 Home 10.0.26300 amd64; AMD Ryzen AI 9 365 w/ Radeon 880M (10 cores / 20 logical); ~31.12 GiB RAM; BellSoft LibericaJDK 17.0.21.1+5-LTS; Apache Maven 3.9.16; Git 2.55.0.windows.5.
- Clean build from `develop` commit `10e1e55d35dcc634e47037b5f12334977cda3a59`: `mvn -U -B clean package -pl forge-gui-desktop -am -DskipTests` -> `BUILD SUCCESS` (225,910 ms; 3 non-fatal warnings). Full `-P windows-linux install` distribution build was not run.
- Fixtures: four 100-card precons under `forge-gui/res/quest/commanderprecons/` (`Abzan Armor`, `Adaptive Enchantment`, `Ahoy Mateys`, `Animated Army`); paths and SHA-256 hashes in `docs/issues/M0.5.1-headless-baseline.md`.
- Two-player Commander seed 1001: startup/card load 28.634 s, game 5,958 ms, wall 34.809 s, exit 0; repeat 27.626 s / 5,635 ms / 33.425 s; identical winner (Ai(1) Abzan Armor, turn 8) and loss reason.
- Four-player Commander pod seed 2001: startup 27.810 s, game 41,889 ms, wall 69.902 s, exit 0; repeat 27.536 s / 45,014 ms / 72.747 s; identical winner (Ai(3) Ahoy Mateys, turn 23) and loss reasons.
- Existing `forge.HeadlessStartupTest`: 5 tests run, 0 failures/errors/skipped.
- **Open defect:** timeout probes (`-c 1`, `-c 5`) print `Stopping slow match as draw` but report both players as winners and the first player as Match Result winner (1–0), exit 0. Source: `Game.setGameOver(Draw)` marks null-outcome players as `PlayerOutcome.win()`, and `GameOutcome.isDraw()` ignores `winCondition == Draw`.
- **Open defect:** missing deck prints `Could not load deck ... match cannot start` and exits 0 with no Game Result; crash/exception path is source-inspected only.
- Acceptance item “Timeout, draw, crash and incomplete game are distinct” remains unchecked pending a scoped follow-up fix or wrapper-level classification. No application code was changed in M0.5.1.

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

Preferred direction to validate: local-first service with browser UI and an optional remote worker interface. This remains provisional until benchmark results are available.

## Reporting requirements

For every workstream, update:
- The associated GitHub issue with findings, commands, results, blockers, and evidence.
- `docs/WORK-LOG.md` with a dated session summary.
- `docs/AGENT-HANDOFF.md` with the latest actionable checkpoint.
- `docs/DECISIONS.md` only when an owner-approved lasting decision is made.

See `AGENTS.md` for collaboration and safety rules.
