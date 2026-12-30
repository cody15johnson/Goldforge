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

## 2026-12-27 — Minimal headless two-player Commander worker proof

**Agent:** Local coding agent  
**Branch:** `feat/m05-headless-worker-module` (from `origin/develop` at `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`)  
**Implementation commit:** `bc0ca2c66db0d304a4f16c9dae0bd099960b5876`  
**Documentation commit:** `2687906a56a3a0f747c620266a4f86c3f82ea235`  
**Pull request:** https://github.com/cody15johnson/Goldforge/pull/34 (base `develop`; not merged)  
**Tasks:** M0.5.1, M0.5.3, M0.5.4, M0.5.5; GitHub #26 ([comment](https://github.com/cody15johnson/Goldforge/issues/26#issuecomment-8139994643)), #27 ([comment](https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8139995005)), #32 ([comment](https://github.com/cody15johnson/Goldforge/issues/32#issuecomment-8139995347)) (narrow evidence only; not closed)  
**Code changes:** New `forge-worker` module and root `pom.xml` `<module>forge-worker</module>`; no Forge source or `forge-gui/res` changes.  
**Runtime validation:** Performed locally (Windows 11, LibericaJDK 17.0.21.1, Maven 3.9.16, offline).

### Findings
- Two-player AI-vs-AI Commander runs headlessly without `FModel`, `ForgeConstants`, `GamePlayerUtil`, `GuiBase`, `GuiDesktop`, Swing, or AWT by using a Goldforge-owned bootstrap and direct `LobbyPlayerAi`/`RegisteredPlayer.forCommander`/`Match` APIs.
- `forge.ImageKeys` lookup tables required initialization to avoid an `ImageKeys.CACHE_CARD_PICS_SUBDIR` NPE during deck resolution. Calling public `ImageKeys.initializeDirs(...)` with an empty temp image directory resolved it entirely in Goldforge code without Forge source changes.
- Forge engine diagnostics are written to `System.out` during bootstrap/deck loading; the CLI captures them so stdout remains one valid JSON result document (diagnostics only forwarded to stderr with `--verbose`).

### Implemented
- `forge-worker` module (depends only on `forge-ai` + TestNG test scope): resource manifest/report, GUI-free headless bootstrap, deck structural/conformance validation, seeded single-thread worker with timeout/cancellation/failure classification, direct Commander game runner, structured `goldforge.worker.result.v1` JSON, and single-request CLI.
- Contract, input/output format, exit codes, bootstrap order, resource manifest, Forge API dependency/risk/contract-test table, GUI-independence evidence, and proof results documented in `forge-worker/README.md`.
- Task records updated: `docs/issues/M0.5.1-headless-baseline.md`, `M0.5.3-isolated-workers.md`, `M0.5.4-resource-inventory.md`, `M0.5.5-engine-adapter.md`; `docs/MILESTONE-0.5-STATUS.md`, this log, and `docs/AGENT-HANDOFF.md`.

### Tests actually run
- Command: `mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false`
- Result: `Tests run: 42, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (clean reactor build of parent/core/game/ai/worker; suite time 31.33 s). A pre-clean run also passed 42/42.
- Coverage: bootstrap success/missing resource/failure, deck validation/rejection cases, CLI parsing/stdout capture/output file/help, timeout/cancellation/execution failure, synthetic draw classification, real Commander game + structured result + deterministic rerun + seed/revision handling, JSON, GUI-independence checks.
- Same-JVM rerun (same fixture/seed): identical non-timing fields; only `job_id`, `game.play_duration_ms` (`12790` vs `4825` ms), and `duration_ms` (`13316` vs `4850` ms) differed.
- Two separate JVM CLI runs (same fixtures/seed `1001`, `-Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c...`, profiles Default/Hard): both `COMPLETED`/exit 0, 40 starting life, player 2 won via `AllOpponentsLost`, 18 turns, life delta 15; run 1 total 22,334 ms (`bootstrap=8269`, `game=13128`), run 2 total 22,646 ms (`bootstrap=8445`, `game=13143`). JSON equal after removing `job_id`/durations. Decks: `Adaptive Enchantment [C18] [2018].dck` (SHA-256 `a7553f18...2181b`, Estrid) and `Vampiric Bloodlust [C17] [2017].dck` (SHA-256 `58357e4f...23061`, Edgar Markov).
- GUI runtime evidence: `-Xlog:class+load` for a real CLI run captured 4,644 loaded classes with 0 matches for `forge.gui`, `forge.model`, `FModel`, `GuiBase`, `GuiDesktop`, `ForgeConstants`, `GamePlayerUtil`, `javax.swing`, `java.awt`, `sun.awt`, `javafx`, `java.applet`, `javax.imageio`, `javax.sound`, `org.lwjgl`. CLI smoke: `--bogus x` exit 2 structured JSON error; `--help` exit 0.

### Not performed / limitations
- No four-player Commander, worker pool, concurrency, performance benchmark, memory measurement, process-kill recovery, persistence, telemetry, data migration, UI, or broad extraction.
- Real engine proof game ended in a win; genuine draw classification was tested with a synthetic `GameRunReport`, and timeout/cancellation with injected blocking runners.
- No Forge source or `forge-gui/res` changes; `forge-gui` remains host of authoritative resources. Broader audit #26/#32 is not complete.

### Next
Owner review and merge decision for the feature branch/PR. If approved, proceed to explicitly scoped follow-up tasks (four-player baseline/benchmark, deeper worker isolation, telemetry/controller seams) without treating this proof as authorization for broad extraction.

## 2026-12-28 — PR #34 review-correction pass (headless worker)

**Agent:** Local coding agent  
**Branch:** `feat/m05-headless-worker-module` (existing PR #34 to `develop`, not merged; no force-push)  
**Correction code commit:** `3514bfb36ec1bd47536e827fd786ce103f47d9d4`  
**Tasks:** M0.5.1, M0.5.3, M0.5.4, M0.5.5 (narrow corrections only)  
**Code changes:** `HeadlessWorker.java`, `DeckValidator.java`, `DeckValidationTest.java`, `HeadlessWorkerFailureTest.java`; no Forge source or `forge-gui/res` changes.  
**Runtime validation:** Performed locally (Windows 11, LibericaJDK 17.0.21.1, Maven 3.9.16, offline).

### Findings / corrections
- Timeout previously started only after synchronous manifest validation and deck structural reads. `HeadlessWorker` now opens one end-to-end deadline at `execute` entry and runs manifest validation, deck read/hash/parse, bootstrap, profile/deck resolution/legality, game execution, and practical result construction inside the seeded worker task; each stage checks the deadline before starting and after returning, preserving structured `TIMEOUT` and other failure classifications.
- `DeckValidator.readStructure` previously hashed bytes from one read but re-read the path for parsing. It now reads bytes once, computes SHA-256 from those bytes, and parses those exact bytes using Forge's UTF-8 `FileUtil.readAllLines(Reader)` + `FileSection.parseSections(List<String>)`; no second read and no replacement parser.
- `HeadlessWorker` had no reuse guard. It now rejects sequential or concurrent reuse of the same instance with `EXECUTION_FAILURE` (exit 4, `worker-reuse-rejected`, `duration_ms=0`) without interfering with the first job. This is an instance-level guard only: the class does not enforce a JVM-wide single-job restriction, multiple instances in one JVM are not supported or validated, callers embedding the worker must provide process isolation themselves, the CLI's one-request-per-process lifecycle makes separate worker JVMs the intended isolation boundary, and Forge global state is not reset.
- Cancellation docs corrected: cooperative interruption via `Future.cancel(true)`/`shutdownNow()` is best-effort and does not guarantee stopping a running Forge game; the parent process is responsible for hard-deadline termination of an unresponsive worker JVM. Process-kill/reaping/recovery supervision remains follow-up work. No concrete narrow cancellation defect required additional code change.

### Tests actually run
- Command: `mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false`
- Result: `Tests run: 47, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (clean reactor; TestNG suite 41.20 s; JVM `-Djava.awt.headless=true`).
- Added tests: manifest-validation and deck-preparation time counting toward end-to-end timeout without later stage starts; single-read deck hash/parsed-content consistency; sequential reuse rejection; concurrent second invocation rejection while the first job remains alive and completes; existing game/bootstrap timeout, caller interruption/cancellation, and execution-failure tests preserved.
- Two fresh JVM CLI proof runs repeated (`-Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`, seed `1001`, `Default`/`Hard`, same fixture decks): both `COMPLETED`/exit 0, 40 starting life, player 2 won via `AllOpponentsLost`, 18 turns, life delta 15. Run 1 `duration_ms=22220` (`bootstrap=8669`, `game=12514`); run 2 `duration_ms=20546` (`bootstrap=7936`, `game=11711`). Stable JSON equal after removing `job_id` and durations (`EQUAL_EXCLUDING_JOB_AND_TIMING=True`); run 2 stdout one JSON line, run 1 stdout/stderr empty.
- GUI runtime class-load check repeated: 4,616 loaded-class records with 0 matches for `forge.gui`, `forge.model`, `FModel`, `GuiBase`, `GuiDesktop`, `ForgeConstants`, `GamePlayerUtil`, `javax.swing`, `java.awt`, `sun.awt`, `javafx`, `java.applet`, `javax.imageio`, `javax.sound`, `org.lwjgl`.

### Documentation updated
- `forge-worker/README.md` (end-to-end timeout, single-read hash/parse, same-instance reuse guard, best-effort cancellation, parent hard-kill responsibility, updated test/proof/class-load evidence and limitations), task records `M0.5.1`, `M0.5.3`, `M0.5.4`, `M0.5.5`, `docs/MILESTONE-0.5-STATUS.md`, this log, and `docs/AGENT-HANDOFF.md`.

### Not performed / limitations
- No worker pool, concurrent jobs in one JVM, four-player Commander, process-kill/recovery supervisor, performance/memory benchmark, persistence, telemetry, UI/API, or Forge source/resource changes.
- Timeout/cancellation tests still use injected runners; real-game forced termination and recovery are not implemented/proven. No CI run claimed (local Maven execution only).

### Next
Push correction commits to existing PR #34 (normal push, no force-push), keep PR open/unmerged for owner review, and proceed only with explicitly scoped follow-up work (four-player baseline/benchmark, process-isolation/recovery supervisor, resource versioning, telemetry/controller seams).

## 2026-12-28 — PR #34 final worker lifecycle contract and PR description cleanup

**Agent:** Local coding agent  
**Branch:** `feat/m05-headless-worker-module` (existing PR #34 to `develop`, not merged; no force-push)  
**Tasks:** M0.5.1, M0.5.3, M0.5.5 (contract wording only)  
**Code changes:** None (comments/Javadoc and documentation only; no executable code changed).  
**Runtime validation:** Not rerun because no executable code changed; prior verified local result on this same code remains 47 tests, 0 failures/errors/skips.

### Contract correction
- Resolved the mismatch between "one job per JVM" wording and the actual `AtomicBoolean` guard, which only applies per `HeadlessWorker` instance. Retained the instance guard; no JVM-wide static guard added because the CLI's one-request-per-process lifecycle provides the intended isolation and callers embedding the worker can provide process isolation themselves.
- Adopted contract wording: a `HeadlessWorker` instance accepts exactly one execution; sequential or concurrent reuse of that same instance is rejected; the class does not enforce a JVM-wide single-job restriction; multiple worker instances in one JVM are not supported or validated; callers embedding the worker must provide process isolation themselves; the CLI's one-request-per-process lifecycle makes separate worker JVMs the intended isolation boundary; Forge process-global state is never reset.
- Updated Javadoc/comments in `HeadlessWorker.java` and `GoldforgeWorkerCli.java` plus `forge-worker/README.md`, `docs/issues/M0.5.1-headless-baseline.md`, `M0.5.3-isolated-workers.md`, `M0.5.5-engine-adapter.md`, `docs/MILESTONE-0.5-STATUS.md`, and `docs/AGENT-HANDOFF.md` to use consistent wording.
- Refreshed the existing PR #34 description to match corrected implementation, verification results, limitations, and complete commit history; PR remains open/unmerged.

### Verification
- Documentation-only cleanup: inspected final diff and consistency across worker Javadoc/README/task records/status/handoff; no tests rerun and no new test results claimed.
- Prior local verification (unchanged executable code, 2026-12-28): 47 tests passed, 0 failures/errors/skips; two-JVM CLI proof identical on stable fields (player 2 win via `AllOpponentsLost`, 18 turns, life delta 15; run 1 `duration_ms=22220`, run 2 `duration_ms=20546`); GUI class-load check 4,616 records / 0 GUI matches. No CI validation claimed.

### Remaining / limitations
- No JVM-wide static execution guard, worker pool, supported multiple instances in one JVM, process supervisor/hard-kill/reaping/recovery, four-player proof, benchmark, persistence, telemetry, UI/API, or Forge source/resource changes.

## 2026-12-28 - PR #34 lifecycle-comment correction and four-player worker CLI validation attempt (blocked)

**Agent:** Local coding agent  
**Branch:** `m05/four-player-worker-validation` (created from `feat/m05-headless-worker-module` at `0b98c450fbbe997e4239815e0e654fcbee719a77`; PR #34 open/unmerged and not modified; no new PR; no force-push)  
**Tasks:** M0.5.1, M0.5.2, M0.5.3, M0.5.5  
**Code changes:** None (validation evidence and documentation only).  
**Runtime validation:** Local CLI probe and existing worker test suite run; four-player worker validation blocked before execution.

### Part A - PR #34 lifecycle-contract comment correction (separate from validation findings)

- Posted new PR #34 reply: https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173944631.
- Historical comment https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173227269 was left unchanged (body and update timestamp verified after posting).
- Correction states: one execution per `HeadlessWorker` instance; sequential or concurrent reuse of the same instance rejected; no JVM-wide single-job guard; multiple instances in one JVM not prevented from executing but unsupported/unvalidated; embedded callers must provide process isolation; CLI handles one request per process and exits, making separate worker JVMs the intended isolation boundary. References docs/Javadoc correction commit `0b98c450fbbe997e4239815e0e654fcbee719a77`; no executable behavior changed.

### Part B - Four-player M0.5.2 baseline validation through `forge-worker` CLI - FAIL / BLOCKED

#### Baseline reused unchanged

- Source branch `m05/commander-performance-benchmark` at `0ea573700a8`; report `docs/benchmarks/m0.5.2/REPORT.md`; raw `docs/benchmarks/m0.5.2/raw/raw_runs.json` run `cold-4p-seed2001`.
- Engine/data revision `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`; seed `2001`; Commander; 4 players; baseline runner Forge `sim` (`forge-gui-desktop-2.0.17-SNAPSHOT-jar-with-dependencies.jar`, SHA-256 `4FA001E480D1669CE6C40B040F02EC4A006CEDCF2D7246C62384E58A5AC8E3A9`); `-c 120`, `-n 1`, `-q`, isolated `APPDATA`/`LOCALAPPDATA`, JVM args `-Xmx4096m -Dio.netty.tryReflectionSetAccessible=true -Dfile.encoding=UTF-8`.
- Pod order / SHA-256:
  - `Abzan Armor [TDC] [2025].dck` - `03412144B6F363F83873AA012E3AC77E5ECEA84C45D944B497190362195B8903`
  - `Adaptive Enchantment [C18] [2018].dck` - `A7553F18CF544A6440D67CE8698D9283566463533B33F838A4CE8D5D60B1821B`
  - `Ahoy Mateys [LCC] [2023].dck` - `A9F79C6AD83FEBB330DACFA3F7B9D839CB3403615E406365FB47F4FD486A6C98`
  - `Animated Army [BLC] [2024].dck` - `5E7ED7F8587387D2765915BC5B490D660B8C49FE9D8BE83C2A744D29975F238F`
- Baseline seed-2001 result: exit `0`; completed; winner `Ai(3)-Ahoy Mateys [LCC] [2023]`; 23 turns; game `43,916 ms`; wall `80.012 s`; startup `35.851 s`; peak RSS `888.0 MB`; all four seats effectively `Default` profile.

#### Blocker evidence (actually executed)

- Intended four-player worker request: baseline four decks/pod order, seed `2001`, profiles `Default` for all four seats, `-Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`, two fresh JVMs, worker whole-job timeout `--timeout-ms 300000`.
- Exact probe command (classpath extracted from `forge-worker/target/surefire-reports/TEST-TestSuite.xml`):
  `java -Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633 -cp <worker runtime classpath> goldforge.worker.GoldforgeWorkerCli --job-id m052-four-player-probe --resources forge-gui/res --deck1 "forge-gui/res/quest/commanderprecons/Abzan Armor [TDC] [2025].dck" --profile1 Default --deck2 "forge-gui/res/quest/commanderprecons/Adaptive Enchantment [C18] [2018].dck" --profile2 Default --deck3 "forge-gui/res/quest/commanderprecons/Ahoy Mateys [LCC] [2023].dck" --profile3 Default --deck4 "forge-gui/res/quest/commanderprecons/Animated Army [BLC] [2024].dck" --profile4 Default --seed 2001 --timeout-ms 300000`
- Observed: exit code `2`; stderr empty; stdout:
  `{"schema":"goldforge.worker.result.v1","status":"INVALID_INPUT","completed":false,"exit_code":2,"termination_reason":"invalid_input","job_id":null,"seed":null,"game_type":"Commander","player_count":2,"mulligan":null,"timeout_ms":null,"ai_profiles":{"player1":null,"player2":null},"decks":{"deck1":null,"deck2":null},"resources":null,"bootstrap":null,"game":null,"error":{"category":"unknown-option","message":"unknown option: --deck3","exception":null},"warnings":[],"engine":{"revision":"fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633","version":"GIT","java_version":"17.0.21.1","os_name":"Windows 11","os_version":"10.0","os_arch":"amd64"},"duration_ms":0}`
- `--help` on same classpath: exit `0`, usage lists only `--deck1`/`--deck2` and `--profile1`/`--profile2`.
- Cause: `forge-worker` is two-player-only in `RequestParser`, `WorkerRequest`, `GameRunInput`, `ForgeGameRunner`, `HeadlessWorker`, and `WorkerResult` (hardcoded `player_count=2`, deck1/deck2 only).

#### Assessment, limitations, and next step

- **Assessment:** **FAIL / blocked before execution.** No four-player worker game/timing result, no two fresh-JVM four-player result set, no reproducibility comparison, and no M0.5.2 worker comparison exist. Two-player runs were not substituted; no new baseline/fixtures were invented.
- **Discrepancies to resolve before any future run:** baseline `-c 120` is an in-game simulation timeout while worker `--timeout-ms` is a whole-job deadline; baseline `sim` seeds after Forge initialization whereas worker seeds before bootstrap and uses direct `LobbyPlayerAi` seats.
- **Smallest proposed change (not implemented; needs owner approval):** additive 2-or-4 seat support: optional `--deck3/--profile3/--deck4/--profile4` complete pairs only; request/runner seat handling generalized while preserving existing two-player API/JSON/behavior/lifecycle; optional seat-3/4 fields in result JSON; tests for 2/4/partial CLI, four-player real game with M0.5.2 fixtures and seed `2001`, and unchanged two-player tests. Full details in `docs/issues/M0.5.1-headless-baseline.md`.
- **Tests run this session:** `mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false` -> `Tests run: 47, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`, suite time `33.32 s`, total `1:47 min` (Windows 11, LibericaJDK 17.0.21.1, Maven 3.9.16, offline; local only, no CI). Probe CLI commands as above. No code changes; no tests added.
- **Safeguards:** No edits to PR #34 branch, no new PR, no force-push, no merge, no Forge source or `forge-gui/res` changes, no schema or fixture changes, no substitute decks or benchmark rerun.
- **Next action:** Owner decision on the proposed additive 2/4-seat worker support; only after approval implement it and rerun the two fresh-JVM four-player validation against the unchanged M0.5.2 baseline.

## 2026-12-29 - Additive two-or-four-seat worker support and four-player seed-2001 validation

**Agent:** Local coding agent  
**Branch:** `m05/worker-two-four-player` (created from `e923d05110d`; PR #34 branch `feat/m05-headless-worker-module` untouched/open/unmerged)  
**Code commit:** `cee6675781e83a9aacba6b53db7dbc508b4dbef2` (`feat(worker): support two or four commander seats`; documentation updates in a subsequent commit on this branch)  
**Pull request:** https://github.com/cody15johnson/Goldforge/pull/35 (base `develop`; not merged)  
**GitHub issue progress comment:** https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8175246434 (narrow evidence only; #26/#27/#32 remain open)  
**Tasks:** M0.5.1, M0.5.2, M0.5.3, M0.5.4, M0.5.5; GitHub #26/#27/#32 remain open (not closed)  
**Code changes:** Additive 2-or-4-seat support in `WorkerRequest`, `RequestParser`, `GameRunInput`, `HeadlessWorker`, `ForgeGameRunner`, `WorkerResult`, `GoldforgeWorkerCli`; new `FourPlayerWorkerTest` and `FourPlayerGameExecutionTest`; `TestFixtures` additions. No Forge source or `forge-gui/res` changes.  
**Runtime validation:** Performed locally (Windows 11, LibericaJDK 17.0.21.1, Maven 3.9.16, offline); two fresh isolated JVM four-player CLI runs and one two-player regression run. Local only; no CI validation claimed.

### Findings
- Additive 2-or-4-seat support works end-to-end with unchanged two-player JSON shape (`goldforge.worker.result.v1`, `player_count=2`, only `player1`/`player2` and `deck1`/`deck2`). Four-player results report `player_count=4` and add only optional `ai_profiles.player3`/`player4` and `decks.deck3`/`deck4` fields.
- The authoritative M0.5.2 four-player seed-2001 pod (`Abzan Armor [TDC] [2025].dck`, `Adaptive Enchantment [C18] [2018].dck`, `Ahoy Mateys [LCC] [2023].dck`, `Animated Army [BLC] [2024].dck`) ran through the worker CLI in two fresh isolated JVMs with isolated `APPDATA`/`LOCALAPPDATA`, seed `2001`, all profiles `Default`, and `-Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`. Both runs exited `0`, stderr empty, stdout one UTF-8 JSON line (4,436 bytes), `status=COMPLETED`, `completed=true`, `player_count=4`, `game.classification=WIN`, `draw=false`, `win_condition=AllOpponentsLost`, winner `player_index=3` / `Ai(3)-Ahoy Mateys [LCC] [2023]`, `turn_count=46`, `life_delta=68`, `starting_life=40`; players 1/2/4 lost at 0 life and player 3 won because all opponents lost; all four deck SHA-256 values/99 main + 1 commander + 0 sideboard, profiles, resources, bootstrap profiles, engine revision/version/Java/OS matched.
- Fixture SHA-256 values confirmed: Abzan `03412144b6f363f83873aa012e3ac77e5ecea84c45d944b497190362195b8903`; Adaptive `a7553f18cf544a6440d67ce8698d9283566463533b33f838a4ce8d5d60b1821b`; Ahoy `a9f79c6ad83febb330dacfa3f7b9d839cb3403615e406365fb47f4fd486a6c98`; Animated `5e7ed7f8587387d2765915bc5b490d660b8c49fe9d8be83c2a744d29975f238f`.
- Reproducibility across the two fresh isolated 4p JVMs: complete JSON differed at exactly four leaf paths: `job_id` (`m052-four-player-run-1` vs `m052-four-player-run-2`), `duration_ms` (`53984` vs `49552`), `bootstrap.duration_ms` (`8463` vs `7631`), and `game.play_duration_ms` (`44565` vs `41006`). Excluding `job_id` and durations: `STABLE_DIFF_COUNT=0`, `STABLE_EQUAL_EXCLUDING_JOB_AND_TIMING=True`. Wall times `54300`/`49866` ms. Evidence is reproducibility for this fixture/seed/config pair across two fresh isolated JVMs, not universal determinism.
- Two-player regression in a fresh isolated JVM (seed `1001`, `Default`/`Hard`, `Adaptive Enchantment` + `Vampiric Bloodlust`) exited `0`, `COMPLETED`, `player_count=2`, winner player 2 `Ai(2)-Vampiric Bloodlust [C17] [2017]`, `AllOpponentsLost`, `turn_count=18`, `life_delta=15`, `starting_life=40`, only `player1`/`player2` and `deck1`/`deck2` keys, no seat-3/4 strings, durations `duration_ms=19448` (`bootstrap=8062`, `game=10475`), stderr empty; matches prior proof fields.
- M0.5.2 benchmark-equivalence investigation (not established): baseline `cold-4p-seed2001` on `m05/commander-performance-benchmark` (`0ea573700a8`) reported the same winner/outcome and displayed `Turn 23`; worker `turn_count=46` equals the underlying turn count because Forge's `GameLogFormatter` displays `ceil(rawTurn/2.0)` (`GameLogFormatter.java:44`). Fixture hashes match; `git diff` against `fa3a4c4...` for `forge-core`, `forge-game`, `forge-ai`, `forge-gui`, `forge-gui-desktop`, `forge-gui-mobile` is empty (`forge-gui/res` unchanged). Worker `engine.revision` is caller-provided metadata; local `BuildInfo` reports `GIT`.
- Benchmark-equivalence differences: baseline `SimulateMatch.simulate` calls `FModel.initialize(null, null)` (line 45) before `MyRandom.setRandom(new Random(seed))` (line 120), while the worker seeds before manifest/deck/bootstrap; baseline `GamePlayerUtil.createAiPlayer(name, i - 1, profile)` with empty profile resolves `Default` via `FModel` preferences and consumes `MyRandom` for a random sleeve index per seat, while the worker constructs direct `LobbyPlayerAi` seats with explicit profiles and no avatar/sleeve draw; baseline calls `g1.setNoGUIUser()` (line 247), worker does not; baseline `-c 120` uses in-game `TimeLimitedCodeBlock.runWithTimeout` and sets `GameEndReason.Draw` on timeout (lines 254-268), while worker `--timeout-ms` is a whole-job deadline returning `TIMEOUT`/exit 5/`game=null`; startup/measurement context differs (baseline desktop fat jar `FModel` startup `35.851 s`, game `43,916 ms`, wall `80.012 s`, peak RSS `888.0 MB`; worker headless bootstrap `7.6-8.5 s`, game `41,006-44,565 ms`, whole-job wall `49.6-54.3 s`). Flat Monte Carlo off by default in both. Single-run timings are not an equivalent performance benchmark.
- Recommendation: do not change worker init/lifecycle/seed/timeout just for parity with Forge `sim`; retain the forge `sim` baseline as desktop reference and establish a separate worker-native performance baseline. No broad benchmark was run.

### Implemented
- `RequestParser`/`WorkerRequest`: accepted optional `--deck3/--profile3/--deck4/--profile4`, all-or-nothing; exact 2-or-4 seat validation before bootstrap/game; 3-player, incomplete third, incomplete fourth, fourth-without-third, missing/blank value, unknown option, and missing required argument rejected with `INVALID_INPUT`/exit 2. Existing two-player constructor/API retained.
- `GameRunInput`, `HeadlessWorker`, `GoldforgeWorkerCli`: list-based seat handling across validation, profile checks, deck resolution, progress tracking, and CLI output; existing per-instance `AtomicBoolean` lifecycle guard retained (no JVM-wide static guard, no Forge state reset, no supported multi-instance claim).
- `ForgeGameRunner`: builds every requested seat with direct `LobbyPlayerAi`, asserts 40 starting life for every seat, maps winner across all seats via package-private `mapWinnerIndex` helper (all four seats + lobby fallback).
- `WorkerResult`: schema preserved; dynamic `player_count` (2/4); optional `player3`/`player4` and `deck3`/`deck4` JSON fields only for four-player results; two-player JSON unchanged.
- Tests: `FourPlayerWorkerTest` (21) for parser/request validation, 2p/4p configs, invalid configs, four-seat JSON/CLI, P1-P4 wins, draw, timeout, execution failure, missing fourth deck, unknown fourth profile, same-instance reuse, unchanged 2p JSON, all-seat mapping; `FourPlayerGameExecutionTest` (1) for real four-player Commander game with exact fixtures/seed `2001`. `TestFixtures` additions.
- Documentation: `forge-worker/README.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/issues/M0.5.1-headless-baseline.md`, `M0.5.2-commander-performance.md`, `M0.5.3-isolated-workers.md`, `M0.5.4-resource-inventory.md` (acceptance wording), `M0.5.5-engine-adapter.md`, this log, and `docs/AGENT-HANDOFF.md`.

### Tests actually run
- Command: `mvn -o -pl forge-worker -am clean test` (final run after all code/mapping changes)
- Environment: Windows 11 (10.0, amd64), BellSoft LibericaJDK `17.0.21.1`, Apache Maven 3.9.16, offline `-o`, `-Djava.awt.headless=true` test JVM; local only, no CI.
- Result: `BUILD SUCCESS`; `forge-worker` `Tests run: 69, Failures: 0, Errors: 0, Skipped: 0`, suite `72.34 s`, total `02:16 min`; upstream `forge-game` `Tests run: 23, Failures: 0, Errors: 0, Skipped: 0`. Log: `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-full-four-player-test.log`.
- Suite composition: `HeadlessBootstrapTest` 7, `DeckValidationTest` 11, `HeadlessGameExecutionTest` 5, `FourPlayerWorkerTest` 21, `FourPlayerGameExecutionTest` 1, `HeadlessWorkerFailureTest` 9, `CliTest` 8, `GuiIndependenceTest` 5, `JsonTest` 2 = 69.
- Real CLI artifacts under `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\`: `two-player-jvm-run\result.json`, `four-player-jvm-runs\run-1\result.json`, `four-player-jvm-runs\run-2\result.json` (each accompanied by `exit_code.txt`, `wall_ms.txt`, `stderr.txt` and isolated `appdata`/`localappdata`; 4p stdout 4,436 bytes, stderr 0 bytes, exit 0).
- Not run / limitations: no CI; no broad benchmark or worker CPU/heap/GC/RSS measurement; no real-game draw or real-game timeout/hard-kill; no worker pool/concurrency/recovery; no process supervisor; no persistence/telemetry/API/UI; benchmark equivalence not established. Real proof games ended in wins; draw/timeout/execution failure classified via synthetic/injected tests.

### Next
Owner review/merge decision for `m05/worker-two-four-player` PR to `develop` (do not merge without approval); keep PR #34 open/unmerged and #26/#27/#32 open. Follow-up: worker-native performance baseline separate from Forge `sim`; worker concurrency/pool/process-supervision proof; resource versioning; telemetry/controller/browser workstreams.

## 2026-12-29 - PR #35 narrow CLI/result reliability corrections

**Agent:** Local coding agent

**Branch:** `m05/worker-two-four-player` (existing PR #35 branch; no new branch/PR; PR #34 untouched)

**Code commit:** `45f3fb16abee0b4a41d2c7398f18a314cad480eb` (`fix(worker): reject duplicate options and correct invalid player count`); documentation updates in a subsequent commit on this branch

**Pull request:** https://github.com/cody15johnson/Goldforge/pull/35 (base `develop`; open, not merged)

**Tasks:** M0.5.1/M0.5.5 result/CLI contract correction pass for PR #35; #26/#27/#32 remain open

**Scope:** Only the two review findings; no game execution, seeding, timeout/cancellation, lifecycle, schema, dependency, Forge source, or resource changes.

### Root causes
- `RequestParser` stored parsed value options in a `Map` with `values.put(key, value)`, so a repeated value option silently replaced the earlier value (for example `--deck3 first.dck --deck3 second.dck` selected the second deck).
- `WorkerResult.cliInputFailure()` hardcoded `player_count=2` and two-seat null profile/deck lists, mislabeling malformed requests that supplied seat-3/4 options.

### Implemented
- Duplicate detection in `RequestParser.parse` before storing any value option: exact option-key duplicates are rejected with `InvalidInputException("invalid-argument", "duplicate option: --<name>")` (`INVALID_INPUT`/exit 2). Applies to all value options (`job-id`, `resources`, `deck1..4`, `profile1..4`, `seed`, `timeout-ms`, `mulligan`, `output`) for both `--option value` and `--option=value` forms; similar distinct option names remain distinct. No first/last value is used.
- Added conservative `RequestParser.inferPlayerCount(args)` and wired `GoldforgeWorkerCli`/`WorkerResult.cliInputFailure(...)` to accept nullable `Integer playerCount`: `4` if any seat-3/4 option was supplied, `2` if all four seat-1/2 options were supplied without seat-3/4 options, otherwise `null`. Four-player inferred failures emit null `player3`/`player4`/`deck3`/`deck4` fields; unknown renders `"player_count":null` without seat-3/4 fields. Successful two-player/four-player JSON and `goldforge.worker.result.v1` are unchanged.
- `WorkerResult.playerCount()` now returns nullable `Integer`; successful/failure request results still carry `2`/`4`.
- README updated with duplicate-option validation and invalid-input metadata rules.

### Tests actually run
- Focused: `mvn -o -pl forge-worker -am test "-Dtest=goldforge.worker.CliTest,goldforge.worker.FourPlayerWorkerTest,goldforge.worker.JsonTest" "-Dsurefire.failIfNoSpecifiedTests=false"` -> 36 tests, 0 failures/errors/skips, `BUILD SUCCESS` (worker suite 12.23 s, total 44.325 s), checkstyle 0 violations.
- Full clean reactor: `mvn -o -pl forge-worker -am clean test` -> `BUILD SUCCESS`; `forge-worker` **74 tests**, 0 failures/errors/skips (suite 66.53 s, total 02:12 min); upstream `forge-game` **23 tests**, 0 failures/errors/skips; checkstyle 0 violations. Log: `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-review-corrections-test.log`.
- New tests (5 methods): duplicate deck/profile/seed/timeout/mulligan options including mixed equals syntax at parser+CLI boundaries; duplicate four-player `--deck3`/`--profile4`; malformed two-player metadata (`player_count=2`); malformed four-player metadata (`player_count=4` with null seat-3/4 fields); ambiguous/incomplete input (`player_count=null`). Existing successful two/four-player parser and JSON tests retained and passing.
- Environment: Windows 11, BellSoft LibericaJDK 17.0.21.1, Maven 3.9.16, offline, headless test JVM; local only, no CI.
- Not run: CI; fresh real-game JVM reruns (unchanged execution path) or broad benchmarks; real-game draw/timeout. No GitHub CI result available/claimed.

### Limitations / safeguards
No three-player/arbitrary count, pooling, process supervision, multi-job reuse, lifecycle change, seeding/timeout/cancellation/winner-classification change, Forge source/resource change, dependency change, schema version change, PR #34 edit, or merge. Metadata inference is intentionally conservative: malformed requests without all four seat-1/2 options and without any seat-3/4 option report `null` rather than guessing.

## 2026-12-30 - Normalize NonStackingKWList entries (defensive Goldforge fix)

**Agent:** Local coding agent

**Branch:** `fix/m05-nonstacking-keyword-normalization` (new focused branch from PR #35 head `cc27cc173afb19b00f3307448b288c58a794896e`; PR #35 branch untouched)

**Code commit:** `5e0adc6fea34c0924b7874589ecee189cbde60d2` (`fix(worker): normalize non-stacking keyword entries`)

**Pull request:** https://github.com/cody15johnson/Goldforge/pull/36 (base `develop`; stacked on PR #35 until #35 merges; open, not merged)

**Tasks:** M0.5.4 resource follow-up; GitHub #27/#32 to be updated with implementation/upstream-maintenance evidence.

**Scope:** Only defensive whitespace normalization of `lists/NonStackingKWList.txt` entries loaded by `HeadlessBootstrap`; no manifest redesign, other resource validation, Forge source, `forge-gui/res`, lifecycle, process-isolation, or unrelated changes.

### Findings / implementation
- Confirmed M0.5 audit defect: real `forge-gui/res/lists/NonStackingKWList.txt` line 34 contains `Split Second ` (trailing space), causing `CardUtil.isStackingKeyword("Split Second") == true`.
- `HeadlessBootstrap.loadNonStackingKeywords(ResourceManifest)` (package-private loader path extracted from `loadDynamicGameData`) now trims leading/trailing whitespace from each entry before adding to `CardUtil.NON_STACKING_LIST`; preserves internal whitespace; skips empty/whitespace-only and existing single-character entries; retains existing empty/`produced no keywords` `invalid-resource` errors. Bootstrap order/behavior otherwise unchanged.
- Upstream investigation (read-only): `Card-Forge/forge` `master` `forge-gui/res/lists/NonStackingKWList.txt` line 34 is `Split Second `; Goldforge file matches upstream content after CRLF-to-LF normalization (SHA-256 `66c658bd0f7762a909b7598a202643af00da257bf3bb528d7892c978ba058fe4`; local CRLF hash `30cdec7f...`). No existing upstream issue/PR specifically fixes the trailing space; meta issue #3307 mentions future keyword-class replacement but not this line. Proposed upstream minimal edit is removing the trailing space; not submitted/pushed (awaits owner approval).
- No Forge source or `forge-gui/res` files modified.

### Tests actually run
- Focused: `mvn -o -pl forge-worker -am test "-Dtest=goldforge.worker.NonStackingKeywordResourceTest" "-Dsurefire.failIfNoSpecifiedTests=false"` -> 4 tests, 0 failures/errors/skips, 0 Checkstyle violations, `BUILD SUCCESS` (47.728 s total; log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-nonstacking-focused-test.log`).
- Full clean reactor: `mvn -o -pl forge-worker -am clean test` -> `BUILD SUCCESS`; `forge-worker` **78 tests** (prior 74 plus 4), 0 failures/errors/skips (suite 72.53 s, total 02:24 min); `forge-game` **23 tests**, 0 failures/errors/skips; 0 Checkstyle violations; log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-nonstacking-full-test.log`.
- New `NonStackingKeywordResourceTest` (4): real resource via full bootstrap (`Split Second` normalized/classified non-stacking, `Flying`/`Lifelink` non-stacking, `Kicker` stacking); fixture edge space/tab trimming + internal whitespace preservation with classification checks; blank/whitespace-only lines skipped; whitespace-only file still `invalid-resource`/`produced no keywords`.
- Environment: Windows 11, BellSoft LibericaJDK 17.0.21.1, Maven 3.9.16, offline, headless test JVM; local only, no CI.

### Limitations / safeguards
No CI; no fresh real-game CLI rerun (classification tested through actual bootstrap/resource and focused fixtures); no manifest/resource-content validation expansion, lifecycle/isolation change, Forge source/`forge-gui/res` edits, dependency changes, or merge. Defensive normalization remains even if upstream fix later lands.

### Next
Update #27 and #32 with implementation/validation and upstream-maintenance implication; owner review of PR #36 without merging. Broader M0.5 audit follow-ups remain separate pending approval.
