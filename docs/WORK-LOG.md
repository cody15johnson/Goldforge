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
