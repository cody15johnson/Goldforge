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

## 2026-12-23 — M0.5.1 clean headless simulation baseline executed

**Agent:** OpenCode local coding agent  
**Branch:** `m0.5.1-headless-baseline` (from `origin/develop` at `10e1e55d35dcc634e47037b5f12334977cda3a59`; baseline docs commit `51f014743fc`; PR https://github.com/cody15johnson/Goldforge/pull/3)  
**Implemented:** Documentation only; no application/build/deck/runtime changes.

### Environment
- Windows 11 Home 10.0.26300 amd64; AMD Ryzen AI 9 365 w/ Radeon 880M (10 cores / 20 logical); 33,412,730,880 bytes RAM (~31.12 GiB).
- BellSoft LibericaJDK 17.0.21.1+5-LTS; Apache Maven 3.9.16 (staged outside repo because not on PATH); Git 2.55.0.windows.5.
- Clean build: `mvn -U -B clean package -pl forge-gui-desktop -am -DskipTests` -> `BUILD SUCCESS` in 225,910 ms; 3 non-fatal warnings (platform locale, no `forge-` tags so empty CHANGES.txt, launch4j `jre.path` default). Full `-P windows-linux install` build was not run.

### Runtime baseline
- Fixed 100-card precons from `forge-gui/res/quest/commanderprecons/`: `Abzan Armor [TDC] [2025]` (Felothar the Steadfast), `Adaptive Enchantment [C18] [2018]` (Estrid, the Masked), `Ahoy Mateys [LCC] [2023]` (Admiral Brass, Unsinkable), `Animated Army [BLC] [2024]` (Bello, Bard of the Brambles). Paths and SHA-256 hashes are recorded in the M0.5.1 ticket.
- Two-player Commander seed 1001: startup/card load 28.634 s, runner game 5,958 ms, wall 34.809 s, exit 0; Ai(1) Abzan Armor won turn 8. Fresh-profile repeat: startup 27.626 s, game 5,635 ms, wall 33.425 s; identical outcome.
- Four-player Commander pod seed 2001: startup 27.810 s, game 41,889 ms, wall 69.902 s, exit 0; Ai(3) Ahoy Mateys won turn 23. Fresh-profile repeat: startup 27.536 s, game 45,014 ms, wall 72.747 s; identical outcome.
- `HeadlessStartupTest`: `mvn -U -B test -pl forge-gui-desktop -am -Dtest=HeadlessStartupTest -Dsurefire.failIfNoSpecifiedTests=false` -> 5 tests run, 0 failures/errors/skipped (4.453 s test time).

### Findings
- The existing headless runner works from the clean desktop build for both two-player and four-player Commander runs, with reproducible outcomes for the tested seeds.
- **Timeout misclassification:** `-c 1` and `-c 5` print `Stopping slow match as draw`, but then report both players won and the first player as Match Result winner (1–0) with exit 0. Source: `Game.setGameOver(Draw)` calls `Player.onGameOver()` (which assigns `PlayerOutcome.win()` for null outcomes), and `GameOutcome.isDraw()` ignores `winCondition == Draw`.
- **Failure exit code:** a missing deck prints `Could not load deck ... match cannot start` and exits 0 with no Game Result. Crashes/exception handling were source-inspected only; no crash was induced.
- Stripped `-q` output still prints startup/card-load warnings (19 unassigned `A-*`/other cards; upcoming MDD set) and four-player AI warnings (`confirmAction` missing for Felothar/Bello; invalid AI attack declaration defaulted once per run). Non-fatal.
- Startup/card load (~27–29 s) dominates single-game wall time; four-player game time was 42–45 s, within the default 120 s timeout for these single samples.

### Not performed / safeguards
- No application, build, dependency, deck, or runtime changes; no parallelization, refactoring, AI changes, or merge.
- No full distribution profile build, no crash/fault-injection test, no throughput benchmark (M0.5.2), no timeout/draw fix yet. The M0.5.1 acceptance criterion “Timeout, draw, crash and incomplete game are distinct” remains unchecked pending follow-up.

### Next
Open/review PR from `m0.5.1-headless-baseline` to `develop`; decide/authorize a scoped fix for timeout/draw classification and failure exit status; then proceed to M0.5.2 using the recorded fixtures and seeds.
