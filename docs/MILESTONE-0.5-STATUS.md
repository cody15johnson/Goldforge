# Milestone 0.5 — Architecture Proof of Concept

**Status:** Source audit complete; minimal two-player headless Commander worker proof complete (2026-12-27) with PR #34 review corrections applied (2026-12-28). Four-player M0.5.2 baseline exists on branch `m05/commander-performance-benchmark`, but validation through the two-player-only `forge-worker` CLI is blocked (2026-12-28). Broader M0.5 proofs remain pending.  
**Integration branch:** `develop`.

## Latest runtime checkpoint (2026-12-28)

A narrow, additive Goldforge-owned module `forge-worker` was implemented on the feature branch
`feat/m05-headless-worker-module` (implementation commit `bc0ca2c66db...`, documentation commit
`2687906a56a...`, review-correction code commit `3514bfb36ec...`, branched from `origin/develop`
at `fa3a4c4c220...`). The work is open for
review in PR #34 (https://github.com/cody15johnson/Goldforge/pull/34, base `develop`, not merged).
Narrow evidence comments were posted to #26/#27/#32; none of those issues is closed by this proof.
Evidence and the full contract/API map are in `forge-worker/README.md` and task records `M0.5.1`,
`M0.5.3`, `M0.5.4`, `M0.5.5`.

- **Build/tests actually run (local):** `mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false` on Windows 11, JDK 17.0.21.1, Maven 3.9.16 -> 47 tests, 0 failures/errors/skips, `BUILD SUCCESS` (clean reactor; TestNG suite 41.20 s).
- **Review corrections applied (2026-12-28):** one end-to-end deadline covers manifest validation, deck reading/hashing/parsing, bootstrap, deck resolution/legality, game execution, and practical result construction, with prep-time tests showing timeout stops later stages; deck bytes are read once with SHA-256 and parsed content derived from those exact bytes via Forge's UTF-8 parser; `HeadlessWorker` rejects sequential or concurrent reuse of the same instance (`worker-reuse-rejected`) without disturbing the first job; the class does not enforce a JVM-wide single-job restriction, multiple worker instances in one JVM are not supported or validated, and callers embedding the worker must provide process isolation themselves. The CLI's one-request-per-process lifecycle makes separate worker JVMs the intended isolation boundary, and Forge global state is never reset. Cancellation is documented as best-effort cooperative interruption with parent-process responsibility for hard-killing an unresponsive worker JVM.
- **Two-player Commander proof:** two separate headless CLI JVM runs after corrections (seed `1001`, profiles `Default`/`Hard`, decks `Adaptive Enchantment [C18] [2018].dck` and `Vampiric Bloodlust [C17] [2017].dck`) completed with `COMPLETED`/exit 0, 40 starting life, player 2 winner via `AllOpponentsLost`, 18 turns, life delta 15. Non-timing JSON was identical across runs; only `job_id` and durations differed.
- **Headless initialization/resources:** Goldforge-owned manifest (9 required entries, 6 optional) validated `forge-gui/res` read-only; `HeadlessBootstrap` initialized localization, types/keywords, readers, `StaticData`, Commander predicate, mulligan, AI profiles, and AI static lists without `FModel`/`GamePlayerUtil`/desktop services. `ImageKeys.initializeDirs(...)` was the only extra dependency needed to avoid `FModel`; no Forge source or resource was modified.
- **GUI independence evidence:** no `forge-gui*` on runtime classpath; POM/source/classpath tests pass; repeated runtime `-Xlog:class+load` on a real CLI run loaded 4,616 classes with 0 GUI/AWT/Swing/FX/LWJGL matches.
- **Failure classification tested:** invalid input/deck, missing resources/bootstrap init failure, timeout (never completed; including preparation-time expiry), cancellation (never completed, best-effort interrupt), execution failure, reuse rejection, synthetic draw classification, and completion all have distinct status/exit codes.
- **Lifecycle-comment correction (Part A, separate from validation findings, 2026-12-28):** posted a new PR #34 reply (https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173944631) correcting the stale "one job per worker JVM" wording in historical comment https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173227269, which remains unedited. The correction restates the instance-level single-execution/reuse-rejection guard, absence of a JVM-wide single-job guard, unsupported/unvalidated multiple instances in one JVM, caller-provided process isolation for embedded use, and the CLI's one-request-per-process/exiting lifecycle making separate worker JVMs the intended isolation boundary. PR #34 remains open/unmerged and was not modified in this session.
- **Four-player CLI validation attempt (Part B, 2026-12-28) - BLOCKED / FAIL:** the authoritative M0.5.2 four-player seed-2001 baseline on branch `m05/commander-performance-benchmark` (`0ea573700a8`, engine revision `fa3a4c4...`, fixtures `Abzan Armor`/`Adaptive Enchantment`/`Ahoy Mateys`/`Animated Army`, baseline winner `Ai(3) Ahoy Mateys`, 23 turns, exit 0) was targeted for two fresh-JVM runs through `forge-worker` with the same fixtures/seed/config. The current worker CLI is two-player-only: a four-seat request (`--deck1..--deck4`, `--profile1..--profile4`, seed `2001`) exited `2` with stderr empty and JSON `status=INVALID_INPUT`, `error.category=unknown-option`, `error.message="unknown option: --deck3"`, `player_count=2`, `duration_ms=0`. No four-player worker game, two-run result set, reproducibility comparison, or M0.5.2 worker comparison exists; no substitute baseline or two-player substitution was made. The existing 47-test two-player suite was rerun locally on the unchanged code (`BUILD SUCCESS`). Smallest proposed change (not implemented; needs owner approval): additive 2-or-4 seat CLI/request/runner/result support preserving two-player JSON/behavior, with evidence/proposal in `docs/issues/M0.5.1-headless-baseline.md`. Four-player Commander through the worker/adapter remains unproven.
- **Deliberately not proven yet:** four-player Commander through `forge-worker` (blocked by two-player-only CLI), worker pool/concurrency/throughput/memory/crash recovery, process-kill supervisor/hard-termination implementation, gameplay UI independence in a broader engine sense, resource versioning/update compatibility proposal, real-game draw/timeout process kill, telemetry, controller seam, browser service. Do not claim broader M0.5 completion or extract/remove `forge-gui` based on this proof.

## Objective

Resolve the highest-risk architecture questions with small, independently verifiable experiments before committing to a deployment model or large-scale implementation.

M0.5 is not a mandate to build the complete application. Each work item should establish evidence, document limitations, and recommend the next step.

## Source-audit baseline

The source-level audit identified the following:

| Area | Existing foundation | Proof still required |
|---|---|---|
| Headless simulation | Forge `SimulateMatch` CLI runner | Two-player baseline proven in `forge-worker`; four-player M0.5.2 baseline exists on a branch, but four-player run through `forge-worker` is blocked by its two-player-only CLI and `SimulateMatch` comparison still required |
| Performance measurement | Per-game elapsed time and Flat Monte Carlo benchmark | Representative multiplayer workload measurements |
| Parallel execution | Separate-process integration patterns and thread-local random support | Single-request worker contract/failure classification proven; Goldforge worker concurrency, isolation, throughput and failure recovery still required |
| Runtime resources | Forge resource tree and installer packaging | Minimal manifest/headless initialization proven for two-player Commander; versioning/update boundaries and broader resource use still required |
| Engine boundary | Forge game APIs | Minimal two-player adapter without gameplay UI proven; four-player adapter acceptance blocked by two-player-only worker CLI and broader engine-neutral boundary/replacement constraints still required |
| Telemetry | Game event bus and game log | Stable Goldforge event/result schema (minimal worker result exists; gameplay event telemetry not implemented) |
| AI integration | Abstract `PlayerController` and Forge AI | Goldforge controller factory/injection proof |
| Browser service | Forge Web Java server and browser client | Goldforge local API/UI boundary and localhost security |

These are source observations, not runtime validation results. The 2026-12-27 runtime checkpoint above supersedes only the narrow two-player worker slice; all other proof-required items remain open.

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
