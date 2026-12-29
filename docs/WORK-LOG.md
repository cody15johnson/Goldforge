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
