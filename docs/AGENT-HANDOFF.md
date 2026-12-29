# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: minimal two-player headless Commander worker proof complete; broader M0.5 runtime proofs pending.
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

GitHub Issues are enabled in this repository (HTTP 410 from the earlier disabled state no longer applies). Native issues are active task trackers; the Markdown files under `docs/issues/` remain the detailed in-repository task specifications and collaboration records. Keep task records and corresponding GitHub issues synchronized for progress, decisions, blockers, and links. Git commits and pull requests on `develop` remain the shared review channel. The local agent must push its feature branch/PR and update the handoff so ChatGPT can retrieve the latest state from Git.

## Latest verified checkpoint

- Minimal additive `forge-worker` module implemented on `feat/m05-headless-worker-module` from `origin/develop` (`fa3a4c4c220...`); implementation commit `bc0ca2c66db0d304a4f16c9dae0bd099960b5876`, documentation/proof commit `2687906a56a3a0f747c620266a4f86c3f82ea235`, review-correction code commit `3514bfb36ec1bd47536e827fd786ce103f47d9d4`; PR https://github.com/cody15johnson/Goldforge/pull/34 open against `develop` (not merged).
- GitHub issue evidence comments posted: #26 https://github.com/cody15johnson/Goldforge/issues/26#issuecomment-8139994643, #27 https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8139995005, #32 https://github.com/cody15johnson/Goldforge/issues/32#issuecomment-8139995347; none of #26/#27/#32 is closed by this narrow proof.
- `forge-worker` depends only on `forge-ai` (transitively `forge-game`/`forge-core`) + TestNG test scope; no `forge-gui*` on runtime/test classpath and no Forge source or `forge-gui/res` changes.
- Goldforge-owned resource manifest (9 required / 6 optional), GUI-free `HeadlessBootstrap`, single-read deck hash/parse consistency, seeded single-job worker with end-to-end deadline and reuse guard, direct `LobbyPlayerAi`/`Match` Commander execution, structured `goldforge.worker.result.v1` JSON, and single-request CLI are documented in `forge-worker/README.md`.
- Local clean reactor test run after corrections: 47 tests passed, 0 failures/errors/skips (`mvn -o -pl forge-worker -am clean test ...`); real two-player Commander proof (seed 1001, Default/Hard, 40 life) repeated twice in separate JVMs with identical non-timing JSON: player 2 (`Vampiric Bloodlust`, Edgar Markov) won via `AllOpponentsLost`, 18 turns, life delta 15.
- Timeout/cancellation contract: one end-to-end deadline covers manifest validation, deck reading/parsing/hash, bootstrap, deck resolution/legality, game execution, and practical result construction; cancellation interruption is best-effort/cooperative and cannot guarantee stopping a running Forge game; parent process is responsible for hard-deadline termination of an unresponsive worker JVM (process-kill/recovery supervisor remains follow-up). One job per worker instance/JVM; separate JVMs are the isolation boundary and Forge global state is never reset.
- GUI-independence proof: POM/source/classpath tests + repeated real CLI `-Xlog:class+load` run (4,616 classes loaded; 0 matches for `forge.gui`/`forge.model`/`FModel`/`GuiBase`/`GuiDesktop`/`ForgeConstants`/`GamePlayerUtil`/Swing/AWT/FX/LWJGL).
- Broader source-audit findings remain in `docs/MILESTONE-0.5-STATUS.md` and the task records. Not yet proven: four-player Commander, worker concurrency/recovery, process-kill supervisor, performance/memory, resource versioning/update compatibility, telemetry, controller seam, browser service. Do not treat this proof as broad extraction approval.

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

**Date:** 2026-12-28  
**Agent:** Local coding agent  
**Task(s):** PR #34 review-correction pass for M0.5.1, M0.5.3, M0.5.4, M0.5.5  
**Branch:** `feat/m05-headless-worker-module` (existing PR #34 to `develop`, not merged; no force-push)  
**Commit:** `3514bfb36ec1bd47536e827fd786ce103f47d9d4` (code/tests), followed by documentation commit on the same branch; prior commits `bc0ca2c66db...` (initial worker), `2687906a56a...` (proof docs), `a5dc60a1c7d...` (PR/issue links); PR #34 https://github.com/cody15johnson/Goldforge/pull/34 open against `develop`  
**Working tree:** clean after documentation commit (verify with `git status`)

### Findings
- Existing timeout was not end-to-end: manifest validation and deck structural reads ran synchronously before the timed `Future`. The correction moves all preparation/execution stages onto the single seeded worker task under one deadline, with checks before and after each stage.
- Existing deck validation hashed one read of the bytes but re-read the path for parsing. It now hashes and parses the same byte array via Forge's UTF-8 `FileUtil.readAllLines(Reader)` + `FileSection.parseSections(List<String>)`; no replacement parser.
- The worker had no reuse guard despite Forge's process-global static state. It now has an `AtomicBoolean` single-use guard rejecting sequential/concurrent second calls without touching the first job's execution.
- Existing cancellation behavior was preserved; no narrow code defect required a change beyond deadline integration. Documentation now states interruption is best-effort/cooperative and cannot guarantee stopping a running Forge game; the parent process must hard-kill an unresponsive worker JVM. Process-kill/recovery implementation remains follow-up work.

### Implemented
- `forge-worker/src/main/java/goldforge/worker/HeadlessWorker.java`: single end-to-end deadline over manifest validation, deck reading/hashing/parsing, bootstrap, profile resolution, deck legality, gameplay, and practical result construction; structured partial-progress timeout results; preserved failure classifications; single-use `AtomicBoolean` guard returning `EXECUTION_FAILURE`/`worker-reuse-rejected` (`duration_ms=0`) without disrupting an active first job.
- `forge-worker/src/main/java/goldforge/worker/DeckValidator.java`: single byte read, SHA-256 over those bytes, UTF-8 line/section parsing of the exact same bytes through Forge `FileUtil.readAllLines(Reader)` and `FileSection.parseSections(List)`.
- Tests: `HeadlessWorkerFailureTest` (manifest-prep and deck-prep time counting toward end-to-end deadline with no later-stage progression; sequential reuse rejection; concurrent second invocation rejection without disrupting the first; existing timeout/cancellation/execution-failure tests retained) and `DeckValidationTest.recordedHashMatchesExactlyParsedDeckBytes`.
- Documentation: updated `forge-worker/README.md`, `docs/issues/M0.5.1-headless-baseline.md`, `M0.5.3-isolated-workers.md`, `M0.5.4-resource-inventory.md`, `M0.5.5-engine-adapter.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/WORK-LOG.md`, and this handoff with end-to-end timeout, single-job-per-JVM, deck consistency, cooperative cancellation limits, parent hard-kill responsibility, and remaining process-kill/recovery work.

### Tests run
- Command: `mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false`
- Environment: Windows 11 (10.0, amd64), BellSoft LibericaJDK 17.0.21.1, Apache Maven 3.9.16, offline `-o`; test JVM `-Djava.awt.headless=true`.
- Result: `Tests run: 47, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (clean reactor built parent/core/game/ai/worker; TestNG suite 41.20 s). All seven test classes passed (Bootstrap 7, DeckValidation 11, GameExecution 5, WorkerFailure 9, Cli 8, GuiIndependence 5, Json 2).
- Repeated two-JVM CLI proof (`-Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`, same fixtures/seed `1001`, Default/Hard): both `COMPLETED`/exit 0, Commander 2 players, 40 starting life, London; player 2 (`Vampiric Bloodlust [C17] [2017]`, Edgar Markov) won via `AllOpponentsLost`, 18 turns, life delta 15. Run 1 `duration_ms=22220` (`bootstrap=8669`, `game=12514`); run 2 `duration_ms=20546` (`bootstrap=7936`, `game=11711`). JSON equal after removing `job_id` and durations (`EQUAL_EXCLUDING_JOB_AND_TIMING=True`); run 2 stdout was one JSON line with empty stderr; run 1 stdout/stderr empty.
- GUI runtime evidence repeated: `-Xlog:class+load` recorded 4,616 loaded classes with 0 matches for `forge.gui`, `forge.model`, `FModel`, `GuiBase`, `GuiDesktop`, `ForgeConstants`, `GamePlayerUtil`, `javax.swing`, `java.awt`, `sun.awt`, `javafx`, `java.applet`, `javax.imageio`, `javax.sound`, `org.lwjgl`.
- Not run: four-player Commander, concurrency/worker-pool scaling, process supervisor/OS process-kill recovery on a real game JVM, memory/throughput comparison, real-game draw observation. Timeout/cancellation/prep tests use injected synthetic stages/runners; no CI validation claimed (local Maven only).

### Remaining
- Owner review of PR #34 to `develop` (do not merge without approval).
- Four-player baseline/performance benchmark (M0.5.2); worker pool/multi-JVM scaling and process supervisor/hard-kill/recovery proof (M0.5.3); versioned resource/update compatibility proposal (M0.5.4); broader engine-neutral adapter/four-player acceptance (M0.5.5); telemetry/controller/browser workstreams.
- Broader #26/#32 architecture audits and extraction decisions remain open; do not claim full M0.5 completion.

### Blockers and risks
- No implementation blocker observed for the two-player proof/review corrections.
- Upstream Forge API drift risk remains concentrated in bootstrap/static initialization (`ImageKeys.initializeDirs`, `StaticData` 12-arg constructor, AI static list hooks) and is mapped with contract tests in `forge-worker/README.md`.
- Classpath runs without `-Dgoldforge.engineRevision` fall back to `BuildInfo` version `GIT`; packaging/proofs should pass the explicit revision property.
- Engine stdout diagnostics must remain captured by the CLI to avoid JSON corruption.
- Timeout/cancellation interruption is best-effort; a running Forge game is not guaranteed to stop on `Future.cancel(true)`. Until a parent-process kill/recovery supervisor is implemented, callers must terminate an unresponsive worker JVM themselves for a hard deadline.
- A `HeadlessWorker`/JVM handles one job only because Forge global state is not reset.

### Safeguards / deliberately not changed
No Forge source (`forge-core`, `forge-game`, `forge-ai`, `forge-gui`) or `forge-gui/res` changes; no dependency removals; no four-player, pool, concurrent jobs in one JVM, telemetry, persistence, UI, performance tuning, or licensing/dependency changes; no merging of any PR and no force-push. Existing experimental branches/PRs #6, #8, #33 were not reused or modified.

### Next action
Push correction commits to existing PR #34 (normal push) and request owner review; keep PR #34 open/unmerged. GitHub #26/#27/#32 remain open; narrow evidence comments exist. Follow-up work should be separately scoped and approved (four-player baseline/benchmark, process-isolation/recovery supervisor, resource versioning, telemetry/controller seams).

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
