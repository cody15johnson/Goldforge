# Milestone 0.5 — Architecture Proof of Concept

**Status:** Source audit complete; minimal two- and four-player headless Commander worker proof complete (two-player 2026-12-27, four-player 2026-12-29) with PR #34 review corrections applied (2026-12-28) and PR #35 narrow CLI/result review corrections applied (2026-12-29: duplicate value options rejected; invalid-input `player_count` metadata corrected). Four-player seed-2001 fixtures validated in two fresh isolated JVMs with reproducible stable JSON; benchmark equivalence with Forge `sim` is not established. Broader M0.5 proofs remain pending.

**Integration branch:** `develop`.

## Latest runtime checkpoint (2026-12-29; NonStackingKWList normalization 2026-12-30)

A narrow, additive Goldforge-owned module `forge-worker` was implemented on `feat/m05-headless-worker-module` (implementation commit `bc0ca2c66db...`, documentation commit `2687906a56a...`, review-correction code commit `3514bfb36ec...`, branched from `origin/develop` at `fa3a4c4c220...`) and remains open for review in PR #34 (https://github.com/cody15johnson/Goldforge/pull/34, base `develop`, not merged). Additive 2-or-4-seat support was implemented on `m05/worker-two-four-player` from `e923d05110d` (code commit `cee6675781e83a9aacba6b53db7dbc508b4dbef2`; review-correction code commit `45f3fb16abee0b4a41d2c7398f18a314cad480eb`; PR https://github.com/cody15johnson/Goldforge/pull/35, base `develop`, not merged). Narrow evidence comments were posted to #26/#27/#32; none of those issues is closed by this proof. Evidence and the full contract/API map are in `forge-worker/README.md` and task records `M0.5.1`, `M0.5.3`, `M0.5.4`, `M0.5.5`.

- **NonStackingKWList defensive normalization (2026-12-30):** New branch `fix/m05-nonstacking-keyword-normalization` from PR #35 head (`cc27cc173af...`; PR #35 branch untouched), code commit `5e0adc6fea34c0924b7874589ecee189cbde60d2`, PR #36 (https://github.com/cody15johnson/Goldforge/pull/36, base `develop`, stacked logically on PR #35, open/unmerged). `HeadlessBootstrap.loadNonStackingKeywords` now trims leading/trailing whitespace from `lists/NonStackingKWList.txt` entries before adding them to `CardUtil.NON_STACKING_LIST`, preserving internal whitespace and skipping blank/whitespace-only/single-character entries. Fixes confirmed upstream data defect where raw `Split Second ` made `CardUtil.isStackingKeyword("Split Second")` return `true`. Actual packaged resource and controlled fixtures covered by 4 new `NonStackingKeywordResourceTest` tests. Latest full clean reactor: `forge-worker` **78 tests**, `forge-game` **23 tests**, 0 failures/errors/skips, 0 Checkstyle violations, `BUILD SUCCESS` (log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-nonstacking-full-test.log`). Upstream `Card-Forge/forge` `master` `forge-gui/res/lists/NonStackingKWList.txt` line 34 has same trailing space; no dedicated upstream issue/PR found; no upstream change submitted; no Forge source or `forge-gui/res` changed.
- **Build/tests actually run (local):** `mvn -o -pl forge-worker -am clean test` on Windows 11, JDK 17.0.21.1, Maven 3.9.16 -> latest normalization run `forge-worker` 78 tests (prior 74 plus 4), 0 failures/errors/skips, `BUILD SUCCESS` (clean reactor; worker TestNG suite 72.53 s, total 02:24 min; upstream `forge-game` 23 tests also passed, 0 failures/errors/skips; log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-nonstacking-full-test.log`). Prior review-correction run: `forge-worker` 74 tests, `BUILD SUCCESS` (suite 66.53 s, total 02:12 min; log `mvn-review-corrections-test.log`). Prior four-player validation run: `forge-worker` 69 tests, `BUILD SUCCESS` (suite 72.34 s, total 02:16 min).
- **PR #35 narrow CLI/result review corrections (2026-12-29):** `RequestParser` now rejects duplicate occurrences of every value-taking CLI option with `INVALID_INPUT`/`invalid-argument` (`duplicate option: --<name>`) instead of overwriting values, including mixed `--option=value`/`--option value` forms while keeping similar option names distinct. `WorkerResult` no longer reports `player_count: 2` for every malformed CLI request: inferred `4` when any seat-3/4 option is supplied, inferred `2` when all four seat-1/2 options are supplied without seat-3/4 options, and `null` when incomplete/ambiguous; successful two-player and four-player result shapes and game execution are unchanged. Covered by 5 new parser/CLI/result tests (74 total locally); all real-game/four-player fixture behavior from the prior validation remains unchanged.
- **Review corrections applied (2026-12-28):** one end-to-end deadline covers manifest validation, deck reading/hashing/parsing, bootstrap, deck resolution/legality, game execution, and practical result construction, with prep-time tests showing timeout stops later stages; deck bytes are read once with SHA-256 and parsed content derived from those exact bytes via Forge's UTF-8 parser; `HeadlessWorker` rejects sequential or concurrent reuse of the same instance (`worker-reuse-rejected`) without disturbing the first job; the class does not enforce a JVM-wide single-job restriction, multiple worker instances in one JVM are not supported or validated, and callers embedding the worker must provide process isolation themselves. The CLI's one-request-per-process lifecycle makes separate worker JVMs the intended isolation boundary, and Forge global state is never reset. Cancellation is documented as best-effort cooperative interruption with parent-process responsibility for hard-killing an unresponsive worker JVM.
- **Two-player Commander proof and regression:** the original two separate headless CLI JVM runs after corrections (seed `1001`, profiles `Default`/`Hard`, decks `Adaptive Enchantment [C18] [2018].dck` and `Vampiric Bloodlust [C17] [2017].dck`) completed with `COMPLETED`/exit 0, 40 starting life, player 2 winner via `AllOpponentsLost`, 18 turns, life delta 15; non-timing JSON was identical across runs. After the 2-or-4-seat change, a final isolated fresh-JVM regression run reproduced the same outcome/turn/life fields with `player_count=2`, only `ai_profiles.player1`/`player2` and `decks.deck1`/`deck2` (no `player3`/`player4`/`deck3`/`deck4` fields), schema `goldforge.worker.result.v1`, and durations `duration_ms=19448` (`bootstrap=8062`, `game=10475`); artifact `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\two-player-jvm-run\result.json`.
- **Headless initialization/resources:** Goldforge-owned manifest (9 required entries, 6 optional) validated `forge-gui/res` read-only; `HeadlessBootstrap` initialized localization, types/keywords, readers, `StaticData`, Commander predicate, mulligan, AI profiles, and AI static lists without `FModel`/`GamePlayerUtil`/desktop services. `ImageKeys.initializeDirs(...)` was the only extra dependency needed to avoid `FModel`; no Forge source or resource was modified.
- **GUI independence evidence:** no `forge-gui*` on runtime classpath; POM/source/classpath tests pass; repeated runtime `-Xlog:class+load` on a real CLI run loaded 4,616 classes with 0 GUI/AWT/Swing/FX/LWJGL matches.
- **Failure classification tested:** invalid input/deck, missing resources/bootstrap init failure, timeout (never completed; including preparation-time expiry), cancellation (never completed, best-effort interrupt), execution failure, reuse rejection, synthetic draw classification, and completion all have distinct status/exit codes.
- **Lifecycle-comment correction (Part A, separate from validation findings, 2026-12-28):** posted a new PR #34 reply (https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173944631) correcting the stale "one job per worker JVM" wording in historical comment https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173227269, which remains unedited. The correction restates the instance-level single-execution/reuse-rejection guard, absence of a JVM-wide single-job guard, unsupported/unvalidated multiple instances in one JVM, caller-provided process isolation for embedded use, and the CLI's one-request-per-process/exiting lifecycle making separate worker JVMs the intended isolation boundary. PR #34 remains open/unmerged and was not modified in this session.
- **Four-player Commander proof (2026-12-29):** additive support now accepts exactly two or four complete seats via optional `--deck3/--profile3/--deck4/--profile4` (all-or-nothing); partial third/fourth seats, player 4 without player 3, missing values, unknown options, and three-player requests are rejected before bootstrap/game execution with `INVALID_INPUT`/exit 2. Two fresh isolated JVMs (isolated `APPDATA`/`LOCALAPPDATA`, `-Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`, seed `2001`, all profiles `Default`) ran the four M0.5.2 fixtures in pod order (`Abzan Armor`, `Adaptive Enchantment`, `Ahoy Mateys`, `Animated Army`) through the final built CLI: both exited `0` with empty stderr, `status=COMPLETED`, `player_count=4`, `game.classification=WIN`, winner `player_index=3` / `Ai(3)-Ahoy Mateys [LCC] [2023]`, `win_condition=AllOpponentsLost`, `turn_count=46`, `life_delta=68`, `starting_life=40`, all four SHA-256 hashes/99 main + 1 commander/0 sideboard matching, and all four seat outcomes (1/2/4 lost at 0 life, 3 won). Durations: run 1 `duration_ms=53984` (`bootstrap=8463`, `game=44565`), run 2 `duration_ms=49552` (`bootstrap=7631`, `game=41006`).
- **Four-player reproducibility:** comparing the two complete JSON documents, exactly four leaf paths differed: `job_id`, `duration_ms`, `bootstrap.duration_ms`, and `game.play_duration_ms`. Excluding job/timing fields gave `STABLE_DIFF_COUNT=0` and deep equality (`STABLE_EQUAL_EXCLUDING_JOB_AND_TIMING=True`); winner, outcomes, turn count, life delta, profiles, deck hashes, resources, revision, and errors matched. Artifacts: `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\four-player-jvm-runs\run-1\result.json` and `...\run-2\result.json` (with `exit_code.txt`, `wall_ms.txt`, `stderr.txt`). This proves repeatability for this fixture/seed pair across two fresh isolated JVMs, not universal determinism.
- **M0.5.2 benchmark-equivalence investigation (investigated, not resolved as equivalence):** the unchanged baseline `cold-4p-seed2001` on `m05/commander-performance-benchmark` (`0ea573700a8`, engine/data revision `fa3a4c4...`) reported the same winner and all-opponents-lost outcome; baseline displayed `Turn 23` is `ceil(rawTurn/2.0)` via Forge's `GameLogFormatter`, corresponding to worker `turn_count=46`. Fixture hashes and `git diff` against `fa3a4c4...` for Forge source modules confirmed no engine/resource changes. However the runners are not equivalent: `SimulateMatch.simulate` seeds after `FModel.initialize` while the worker seeds before bootstrap/deck work; baseline `GamePlayerUtil.createAiPlayer(..., "")` resolves `Default` via preferences and consumes `MyRandom` for avatar/sleeve selection, whereas the worker constructs direct `LobbyPlayerAi` seats without consuming that randomness and does not call `setNoGUIUser()`; baseline `-c 120` applies an in-game `TimeLimitedCodeBlock` timeout that sets `GameEndReason.Draw`, while worker `--timeout-ms` is a whole-job deadline returning `TIMEOUT`/`game=null`; startup/execution mechanisms differ (baseline `35.851 s` startup / `43,916 ms` game / `80.012 s` wall vs worker `7.6-8.5 s` bootstrap / `41,006-44,565 ms` game / `49.6-54.0 s` whole-job wall). Do not change worker initialization/lifecycle/timeout just for parity; recommend a separate worker-native performance baseline.
- **Deliberately not proven yet:** worker pool/concurrency/throughput/memory/crash recovery, process-kill supervisor/hard-termination implementation, gameplay UI independence in a broader engine sense, resource versioning/update compatibility proposal, real-game draw/timeout process kill, telemetry, controller seam, browser service, and benchmark equivalence with Forge `sim`. Do not claim broader M0.5 completion or extract/remove `forge-gui` based on this proof.

## Objective

Resolve the highest-risk architecture questions with small, independently verifiable experiments before committing to a deployment model or large-scale implementation.

M0.5 is not a mandate to build the complete application. Each work item should establish evidence, document limitations, and recommend the next step.

## Source-audit baseline

The source-level audit identified the following:

| Area | Existing foundation | Proof still required |
|---|---|---|
| Headless simulation | Forge `SimulateMatch` CLI runner | Two- and four-player Commander baseline proven in `forge-worker`; four-player seed-2001 fixtures reproducible across two fresh isolated JVMs; `SimulateMatch` comparison investigated but equivalence not established and worker-native performance baseline still required |
| Performance measurement | Per-game elapsed time and Flat Monte Carlo benchmark | Representative multiplayer workload measurements |
| Parallel execution | Separate-process integration patterns and thread-local random support | Single-request worker contract/failure classification proven; Goldforge worker concurrency, isolation, throughput and failure recovery still required |
| Runtime resources | Forge resource tree and installer packaging | Minimal manifest/headless initialization proven for two-player Commander; versioning/update boundaries and broader resource use still required |
| Engine boundary | Forge game APIs | Minimal two- and four-player adapter without gameplay UI proven, including real four-player Commander execution with structured results; broader engine-neutral boundary/replacement constraints still required |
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
