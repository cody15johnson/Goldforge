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

- Minimal additive `forge-worker` module implemented on `feat/m05-headless-worker-module` from `origin/develop` (`fa3a4c4c220...`); implementation commit `bc0ca2c66db0d304a4f16c9dae0bd099960b5876`, documentation/proof commit `2687906a56a3a0f747c620266a4f86c3f82ea235`, review-correction code commit `3514bfb36ec1bd47536e827fd786ce103f47d9d4`, correction docs commit `b6e6be9e369bd5de2a436be394e9323cad6d6dc4`, plus the final documentation/contract cleanup commit on the same branch; PR https://github.com/cody15johnson/Goldforge/pull/34 open against `develop` (not merged).
- GitHub issue evidence comments posted: #26 https://github.com/cody15johnson/Goldforge/issues/26#issuecomment-8139994643, #27 https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8139995005, #32 https://github.com/cody15johnson/Goldforge/issues/32#issuecomment-8139995347; none of #26/#27/#32 is closed by this narrow proof.
- `forge-worker` depends only on `forge-ai` (transitively `forge-game`/`forge-core`) + TestNG test scope; no `forge-gui*` on runtime/test classpath and no Forge source or `forge-gui/res` changes.
- Goldforge-owned resource manifest (9 required / 6 optional), GUI-free `HeadlessBootstrap`, single-read deck hash/parse consistency, seeded single-execution worker with end-to-end deadline and per-instance reuse guard, direct `LobbyPlayerAi`/`Match` Commander execution, structured `goldforge.worker.result.v1` JSON, and single-request CLI are documented in `forge-worker/README.md`.
- Local clean reactor test run after corrections: 47 tests passed, 0 failures/errors/skips (`mvn -o -pl forge-worker -am clean test ...`); real two-player Commander proof (seed 1001, Default/Hard, 40 life) repeated twice in separate JVMs with identical non-timing JSON: player 2 (`Vampiric Bloodlust`, Edgar Markov) won via `AllOpponentsLost`, 18 turns, life delta 15.
- Timeout/cancellation/lifecycle contract: one end-to-end deadline covers manifest validation, deck reading/parsing/hash, bootstrap, deck resolution/legality, game execution, and practical result construction; cancellation interruption is best-effort/cooperative and cannot guarantee stopping a running Forge game; parent process is responsible for hard-deadline termination of an unresponsive worker JVM (process-kill/recovery supervisor remains follow-up). A `HeadlessWorker` instance accepts exactly one execution and rejects sequential/concurrent reuse of that same instance; the class does not enforce a JVM-wide single-job restriction, multiple instances in one JVM are not supported or validated, callers embedding the worker must provide process isolation themselves, the CLI's one-request-per-process lifecycle makes separate worker JVMs the intended isolation boundary, and Forge global state is never reset.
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
**Task(s):** PR #34 final worker lifecycle contract and documentation cleanup (M0.5.1, M0.5.3, M0.5.5)  
**Branch:** `feat/m05-headless-worker-module` (existing PR #34 to `develop`, not merged; no force-push)  
**Commit:** final documentation/contract cleanup commit on `feat/m05-headless-worker-module` (see PR #34 branch tip); executable code remains at `3514bfb36ec1bd47536e827fd786ce103f47d9d4`; prior commits `bc0ca2c66db...` (initial worker), `2687906a56a...` (proof docs), `a5dc60a1c7d...` (PR/issue links), `b6e6be9e369...` (correction docs); PR #34 https://github.com/cody15johnson/Goldforge/pull/34 open against `develop`  
**Working tree:** clean after cleanup commit (verify with `git status`)

### Findings
- The prior wording said "one job per JVM" while the `AtomicBoolean` guard only rejects reuse of the same `HeadlessWorker` instance; another `HeadlessWorker` instance in the same JVM is not prevented from executing.
- No concrete correctness requirement justified adding a JVM-wide static guard: the CLI is already one request per process and exits, and callers embedding the worker can supply their own process isolation. The existing instance guard was retained and the documented guarantee narrowed.
- Prior timeout/deck-byte/same-instance corrections and local verification remain intact; no executable code changed in this cleanup.

### Implemented
- Updated `forge-worker/src/main/java/goldforge/worker/HeadlessWorker.java` Javadoc and `GoldforgeWorkerCli.java` Javadoc to state the accurate lifecycle contract.
- Adopted consistent contract wording across `forge-worker/README.md`, `docs/issues/M0.5.1-headless-baseline.md`, `M0.5.3-isolated-workers.md`, `M0.5.5-engine-adapter.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/WORK-LOG.md`, and this handoff: a `HeadlessWorker` instance accepts exactly one execution; sequential or concurrent reuse of that same instance is rejected; the class does not enforce a JVM-wide single-job restriction; callers embedding the worker must provide process isolation themselves; the CLI's one-request-per-process lifecycle makes separate worker JVMs the intended isolation boundary; multiple worker instances in one JVM are not supported or validated; Forge process-global state is never reset.
- Refreshed the existing PR #34 description to match the corrected implementation, limitations, verification figures, and complete commit history; PR remains open/unmerged.

### Tests run
- This cleanup changed documentation/Javadoc/comments only; the worker test suite was **not rerun** and no new test result is claimed. Final diff and cross-file contract wording were inspected.
- Prior local verification on the unchanged executable code (2026-12-28): `mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false` -> `Tests run: 47, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (Windows 11, LibericaJDK 17.0.21.1, Maven 3.9.16, offline, headless test JVM; clean reactor; TestNG suite 41.20 s).
- Prior two-JVM CLI proof on the unchanged code: both runs `COMPLETED`/exit 0, seed `1001`, Default/Hard, 40 starting life, player 2 won via `AllOpponentsLost`, 18 turns, life delta 15; run 1 `duration_ms=22220` (`bootstrap=8669`, `game=12514`), run 2 `duration_ms=20546` (`bootstrap=7936`, `game=11711`); stable JSON equal excluding `job_id` and durations; run 2 stdout one JSON line, run 1 stdout/stderr empty.
- Prior GUI class-load evidence on the unchanged code: 4,616 loaded-class records, 0 matches for GUI/FModel/ForgeConstants/GamePlayerUtil/Swing/AWT/FX/LWJGL patterns.
- Not run/not proven: four-player Commander, worker pool/multiple instances in one JVM, process supervisor/OS process-kill recovery on a real game JVM, memory/throughput comparison, real-game draw observation. Timeout/cancellation/prep tests use injected synthetic stages/runners. No CI validation claimed.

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
- A `HeadlessWorker` instance accepts exactly one execution; the class does not enforce a JVM-wide single-job restriction. Multiple worker instances in one JVM are not supported or validated because Forge process-global state is not reset; callers embedding the worker must provide process isolation themselves (separate worker JVMs are the intended isolation boundary).

### Safeguards / deliberately not changed
No Forge source (`forge-core`, `forge-game`, `forge-ai`, `forge-gui`) or `forge-gui/res` changes; no dependency removals; no four-player, pool, concurrent jobs in one JVM, telemetry, persistence, UI, performance tuning, or licensing/dependency changes; no merging of any PR and no force-push. Existing experimental branches/PRs #6, #8, #33 were not reused or modified.

### Next action
Push the final documentation/contract cleanup commit to existing PR #34 (normal push, no force-push) and request owner review; PR description has been refreshed and PR #34 remains open/unmerged. GitHub #26/#27/#32 remain open; narrow evidence comments exist. Follow-up work should be separately scoped and approved (four-player baseline/benchmark, process-isolation/recovery supervisor, resource versioning, telemetry/controller seams).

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
