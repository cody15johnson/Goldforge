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

- Minimal additive `forge-worker` module implemented on `feat/m05-headless-worker-module` from `origin/develop` (`fa3a4c4c220...`); implementation commit `bc0ca2c66db0d304a4f16c9dae0bd099960b5876`, documentation commit `2687906a56a3a0f747c620266a4f86c3f82ea235`; PR https://github.com/cody15johnson/Goldforge/pull/34 open against `develop` (not merged).
- GitHub issue evidence comments posted: #26 https://github.com/cody15johnson/Goldforge/issues/26#issuecomment-8139994643, #27 https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8139995005, #32 https://github.com/cody15johnson/Goldforge/issues/32#issuecomment-8139995347; none of #26/#27/#32 is closed by this narrow proof.
- `forge-worker` depends only on `forge-ai` (transitively `forge-game`/`forge-core`) + TestNG test scope; no `forge-gui*` on runtime/test classpath and no Forge source or `forge-gui/res` changes.
- Goldforge-owned resource manifest (9 required / 6 optional), GUI-free `HeadlessBootstrap`, deck validation, seeded single-thread worker with timeout/cancellation/failure classification, direct `LobbyPlayerAi`/`Match` Commander execution, structured `goldforge.worker.result.v1` JSON, and single-request CLI are documented in `forge-worker/README.md`.
- Local clean reactor test run: 42 tests passed, 0 failures/errors/skips (`mvn -o -pl forge-worker -am clean test ...`); real two-player Commander proof (seed 1001, Default/Hard, 40 life) completed twice in separate JVMs with identical non-timing JSON: player 2 (`Vampiric Bloodlust`, Edgar Markov) won via `AllOpponentsLost`, 18 turns, life delta 15.
- GUI-independence proof: POM/source/classpath tests + real CLI `-Xlog:class+load` run (4,644 classes loaded; 0 matches for `forge.gui`/`forge.model`/`FModel`/`GuiBase`/`GuiDesktop`/`ForgeConstants`/`GamePlayerUtil`/Swing/AWT/FX/LWJGL).
- Broader source-audit findings remain in `docs/MILESTONE-0.5-STATUS.md` and the task records. Not yet proven: four-player Commander, worker concurrency/recovery, performance/memory, resource versioning/update compatibility, telemetry, controller seam, browser service. Do not treat this proof as broad extraction approval.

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

**Date:** 2026-12-27  
**Agent:** Local coding agent  
**Task(s):** M0.5.1, M0.5.3, M0.5.4, M0.5.5 (minimal headless worker proof); evidence comments for #26/#27/#32  
**Branch:** `feat/m05-headless-worker-module` (from `origin/develop` `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`)  
**Commit:** `bc0ca2c66db0d304a4f16c9dae0bd099960b5876` (implementation), `2687906a56a3a0f747c620266a4f86c3f82ea235` (proof docs), plus follow-up documentation link commit; PR #34 https://github.com/cody15johnson/Goldforge/pull/34 open against `develop`, not merged  
**Working tree:** clean after the follow-up documentation link commit (verify with `git status`)

### Findings
- Two-player AI-vs-AI Commander can run headlessly through `forge-ai`/`forge-game`/`forge-core` with direct `LobbyPlayerAi` seats and `Match` without `FModel`, `GuiBase`, `GuiDesktop`, `ForgeConstants`, `GamePlayerUtil`, Swing, or AWT.
- Headless deck resolution requires `ImageKeys.initializeDirs(...)` because `ImageKeys.CACHE_CARD_PICS_SUBDIR` is normally initialized by `FModel`; all image dirs are pointed at an empty temp path in Goldforge-owned `HeadlessBootstrap`, so card images/audio/network are not used and no Forge source change was needed.
- Forge prints bootstrap/deck diagnostics to `System.out`; CLI capture is required to keep stdout a single JSON document.
- `forge-gui/res` remains the authoritative resource tree read as data; no resources were moved/modified and `forge-gui` was not removed.

### Implemented
- New additive module `forge-worker` (root `pom.xml` adds `<module>forge-worker</module>` after `forge-ai`): `HeadlessBootstrap`, `ResourceManifest`/`ManifestReport`, `DeckValidator`, `HeadlessWorker`, `ForgeGameRunner`, `WorkerRequest`/`WorkerResult`/`GameRunReport`/`WorkerStatus`, `RequestParser`, `GoldforgeWorkerCli`, JSON serializer, engine revision handling; 7 TestNG test classes (42 tests).
- Documentation: `forge-worker/README.md` (CLI input/output/exit codes, bootstrap order, required/optional manifest, Forge API dependency/risk/contract-test table, GUI evidence, proof results, limitations); updated `docs/issues/M0.5.1-headless-baseline.md`, `M0.5.3-isolated-workers.md`, `M0.5.4-resource-inventory.md`, `M0.5.5-engine-adapter.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/WORK-LOG.md`, and this handoff.

### Tests run
- Command: `mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false`
- Environment: Windows 11 (10.0, amd64), BellSoft LibericaJDK 17.0.21.1, Apache Maven 3.9.16, offline `-o`.
- Result: `Tests run: 42, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (clean reactor built parent/core/game/ai/worker; suite 31.33 s). A pre-clean run also passed 42/42.
- Real CLI proof in two fresh JVMs (`-Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`): both `COMPLETED`/exit 0; seed 1001; Commander, 2 players, 40 starting life, London; profiles Default/Hard; decks `Adaptive Enchantment [C18] [2018].dck` (SHA-256 `a7553f18cf544a6440d67ce8698d9283566463533b33f838a4ce8d5d60b1821b`, Estrid, 99+1) and `Vampiric Bloodlust [C17] [2017].dck` (SHA-256 `58357e4fab627cfbf001f0a3b694a810dfe6d4a8768f8aba123384e20b723061`, Edgar Markov, 99+1); player 2 won via `AllOpponentsLost`, 18 turns, life delta 15, player 1 lost at 0 life. Run 1 total 22,334 ms (bootstrap 8,269 / game 13,128); run 2 total 22,646 ms (bootstrap 8,445 / game 13,143). JSON equal after removing `job_id` and durations; run 2 stdout was one JSON line with empty stderr.
- Same-JVM rerun test: identical non-timing fields; only `job_id`, `game.play_duration_ms` (12790 vs 4825 ms), `duration_ms` (13316 vs 4850 ms) differed.
- GUI runtime evidence: `-Xlog:class+load` on real CLI run recorded 4,644 loaded classes with 0 matches for `forge.gui`, `forge.model`, `FModel`, `GuiBase`, `GuiDesktop`, `ForgeConstants`, `GamePlayerUtil`, `javax.swing`, `java.awt`, `sun.awt`, `javafx`, `java.applet`, `javax.imageio`, `javax.sound`, `org.lwjgl`.
- Not run: four-player Commander, concurrency/worker-pool benchmark, memory/throughput comparison vs `SimulateMatch`, OS-level process-kill recovery, real-game draw/timeout observation. Genuine draw classification was covered by a synthetic runner test; timeout/cancellation by injected blocking runners.

### Remaining
- Owner review of PR #34 to `develop` (do not merge without approval).
- Four-player baseline/performance benchmark (M0.5.2) and deeper isolated-worker/concurrency/recovery proof (M0.5.3), versioned resource/update compatibility proposal (M0.5.4), broader engine-neutral adapter/four-player acceptance (M0.5.5), then telemetry/controller/browser workstreams.
- Broader #26/#32 architecture audits and extraction decisions remain open; do not claim full M0.5 completion.

### Blockers and risks
- No implementation blocker observed for the two-player proof.
- Upstream Forge API drift risk is concentrated in bootstrap/static initialization (`ImageKeys.initializeDirs`, `StaticData` 12-arg constructor, AI static list hooks) and is mapped with contract tests in `forge-worker/README.md`.
- Classpath runs without `-Dgoldforge.engineRevision` fall back to `BuildInfo` version `GIT`; packaging/proofs should pass the explicit revision property.
- Engine stdout diagnostics must remain captured by the CLI to avoid JSON corruption.
- Process-level timeout/cancellation/crash behavior of a full game JVM is not yet proven; current timeout/cancel tests use injected runners.

### Safeguards / deliberately not changed
No Forge source (`forge-core`, `forge-game`, `forge-ai`, `forge-gui`) or `forge-gui/res` changes; no dependency removals; no four-player, pool, concurrency, telemetry, persistence, UI, performance tuning, or licensing/dependency changes; no merging of any PR. Existing experimental branches/PRs #6, #8, #33 were not reused or modified.

### Next action
Review PR #34 (https://github.com/cody15johnson/Goldforge/pull/34) from `feat/m05-headless-worker-module` to `develop` and decide acceptance/next scoped task. GitHub #26/#27/#32 evidence comments are posted. Keep the feature branch unmerged until owner approval; any follow-up should start from latest `develop` with a focused branch.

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
