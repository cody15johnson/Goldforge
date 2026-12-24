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

## 2026-12-24 — M0.5.1 headless baseline fix and verification

**Agent:** OpenCode local coding agent  
**Branches:** `m0.5.1-headless-baseline` (PR #3, open/unmerged baseline docs) and `fix/m05-headless-result-classification` (Issue #5; PR #6; implementation commit `456cdf4de2d64a3e8ce2b85de1046550dbc94b74`)  
**Runtime validation:** Performed on local Windows 11 machine (AMD Ryzen AI 9 365, 31.12 GiB RAM, BellSoft LibericaJDK 17.0.21.1, Maven 3.9.16)

### Findings
- Prior baseline session (PR #3) proved clean desktop build and 2p seed 1001 / 4p pod seed 2001 Commander runs return exit 0 with repeatable outcomes; startup/card loading (~27–35 s) dominates game time (~6 s 2p, ~42–43 s 4p).
- `Game.setGameOver(Draw)` + `GameOutcome.isDraw()` misclassified timeout draws: both players were marked winners and Match Result printed 1–0.
- Missing deck printed diagnostics with no Game Result and exited 0; game execution exceptions were swallowed as draws with exit 0.
- GitHub Issues are enabled on `cody15johnson/Goldforge`; created Issue #5 for the correctness follow-up.

### Implemented
- `Game.setGameOver(Draw)` now uses `intentionalDraw()` for null/winning outcomes and preserves recorded loss outcomes; `GameOutcome` draw queries honor `GameEndReason.Draw`.
- `SimulateMatch` now reports `Timeout Draw` / `Draw` / winner distinctly, exposes `SimulationStatus` and a package-private runner seam, returns exit 0 (completed win/draw/timeout draw), 1 (execution failure), or 2 (invalid input/deck), and propagates status through batch and tournament paths; `Main` calls `System.exit(exitCode)`.
- Added `SimulateMatchResultTest` (7 tests) and `HeadlessSimulationExitCodeTest` (2 forked-JVM process tests).
- Updated `docs/issues/M0.5.1-headless-baseline.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/WORK-LOG.md`, and `docs/AGENT-HANDOFF.md`.

### Tests actually run
- `mvn -B test -pl forge-gui-desktop -am "-Dtest=SimulateMatchResultTest" "-Dsurefire.failIfNoSpecifiedTests=false"` -> BUILD SUCCESS; 7 run, 0 failures/errors/skipped.
- `mvn -B test -pl forge-gui-desktop -am "-Dtest=HeadlessSimulationExitCodeTest" "-Dsurefire.failIfNoSpecifiedTests=false"` -> BUILD SUCCESS; 2 run, 0 failures/errors/skipped.
- `mvn -B test -pl forge-gui-desktop -am "-Dtest=SimulateMatchResultTest,HeadlessSimulationExitCodeTest,HeadlessStartupTest,MandatoryLoopTest" "-Dsurefire.failIfNoSpecifiedTests=false"` -> BUILD SUCCESS; 15 run, 0 failures/errors/skipped.
- `mvn -B test -pl forge-game -am` -> BUILD SUCCESS; forge-game 23 run, 0 failures/errors/skipped (forge-core no tests).
- `mvn -B package -pl forge-gui-desktop -am -DskipTests` -> BUILD SUCCESS; jar 34,047,553 bytes, SHA-256 `C61D338DA3A0639987CADCB96C2D9C5396905B82C7A7F19A2604D969C72C9091`.
- Stage A probes on rebuilt jar: `-c 1` and `-c 5` exit 0 with `Timeout Draw`/Match Result 0–0 and no winner; missing deck and invalid deck exit 2 with diagnostics and no Game Result; 2p seed 1001 exit 0 (Ai(1) won, 6,138 ms game); 4p seed 2001 exit 0 (Ai(3) won, 43,055 ms game).

### Not performed / limitations
- Full `-P windows-linux install` build, true OS/JVM crash injection, dedicated tournament process probe, and M0.5.2 performance benchmark were not run here.
- Timeout draws and ordinary draws share engine `GameEndReason.Draw`; runner status distinguishes them. A structured adapter/result-schema draw-cause field is the proposed smallest safe extension.

### Next
Review/merge PR #3 and the Stage A PR for Issue #5 (owner approval required). Then run M0.5.2 controlled Commander benchmark on a separate branch/PR.
