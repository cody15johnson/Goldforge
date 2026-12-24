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

## 2026-12-24 - M0.5.1 Stage A CLI input validation

**Agent:** OpenCode local coding agent  
**Branch:** `fix/m05-cli-input-validation`, branched from `origin/develop` at `fa3a4c4c220`; PR #8 open/unmerged (https://github.com/cody15johnson/Goldforge/pull/8)  
**Commits:** `f9993218496` (cherry-pick/re-apply of PR #6 implementation `456cdf4de2d`), `904cab0c6c5` (validation + tests), `d8a66ddb2fc` (docs), plus PR-link docs follow-up  
**Code changes:** `SimulateMatch` CLI validation; new `SimulateMatchCliValidationTest`; extended `HeadlessSimulationExitCodeTest`  
**Runtime validation:** Yes, targeted tests and rebuilt-JAR process probes

### Findings
- `origin/develop` still lacks PR #6's exit-code/result-classification plumbing (PR #6 open/unmerged at `27ade497256`). Re-applied `456cdf4de2d` onto the Stage A branch so exit statuses 0/1/2 are real on the branch based on `develop`.
- Original parser indexed option lists (`-n`, `-m`, `-c`, `-s`, `-f`, `-D`, etc.) without checking missing values and let `NumberFormatException`/`IndexOutOfBoundsException`/`IllegalArgumentException` escape. Rebuilt-JAR probes reproduced exit 1 stack traces for missing `-n` and `-n abc`.
- `GameType` enum initialization depends on `Localizer`; `-f` validation must run after `FModel.initialize`, while all other option validation can run before card-DB startup.

### Implemented
- `parseAndValidateArguments` validates missing option values, positive integers (`-n`, `-m`, `-c`, `-p`), `Long` seed (`-s`), required deck source, and enum format (`-f`, post-init).
- Controlled stderr diagnostics + argument help + exit 2; no stack trace or `Game Result:` for invalid input. Valid simulations preserved.
- Added 19 malformed-option unit cases, valid match/tournament option cases, process-level malformed-option matrix, and valid two-player Commander process probe.

### Tests run
- `mvn -B -pl forge-gui-desktop -am test -Dtest=SimulateMatchCliValidationTest,SimulateMatchResultTest -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false`: 28 tests passed, Checkstyle 0 violations.
- `mvn -B -pl forge-gui-desktop -am test -Dtest=HeadlessSimulationExitCodeTest -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false`: 4 process tests passed in 142.4 s.
- `mvn -B -pl forge-gui-desktop -am package -DskipTests`: `BUILD SUCCESS`; JAR SHA-256 `8e68a234...af8860d2`, 34,048,798 bytes.
- Rebuilt-JAR probes: 10 malformed option cases exit 2 in <1 s; invalid `-f` exit 2 (30.0 s); missing deck exit 2 (28.1 s); valid 2p Commander seed 1001 exit 0 (34.268 s, 4680 ms game, Ai(1) won); `-c 1` timeout draw exit 0 (29.425 s, `Timeout Draw`, 0–0, no winner).
- Not run: full Maven suite, tournament process probes, `forge-game` tests in this session (PR #6 ran them previously).

### Remaining
- Open PR for Stage A against `develop`; owner decides review/merge order with overlapping PR #6.
- Proceed with M0.5.3 on a separate branch from `origin/develop`.

### Blockers and risks
- Stage A branch duplicates unmerged PR #6 implementation; both cannot merge cleanly without rebase/choosing one.
- Invalid `-f` and deck failures still load Forge card DB (~30 s) before exit 2.
- Bare `-mc` remains accepted as `on`; values starting with `-` are parsed as options.

### Safeguards / deliberately not changed
No dependency/build/deck/resource/AI/game-rule changes; no parser redesign beyond validation; no merge/force-push; PRs #3, #6, #7 preserved.
