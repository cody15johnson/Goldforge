# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: minimal two- and four-player headless Commander worker proof complete; four-player seed-2001 fixtures validated and reproducible across two fresh isolated JVMs (2026-12-29); benchmark equivalence with Forge `sim` not established; broader M0.5 runtime proofs pending.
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
- GitHub issue evidence comments posted: #26 https://github.com/cody15johnson/Goldforge/issues/26#issuecomment-8139994643, #27 https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8139995005, #32 https://github.com/cody15johnson/Goldforge/issues/32#issuecomment-8139995347; newest progress comment on #27: https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8175246434; none of #26/#27/#32 is closed by this narrow proof.
- `forge-worker` depends only on `forge-ai` (transitively `forge-game`/`forge-core`) + TestNG test scope; no `forge-gui*` on runtime/test classpath and no Forge source or `forge-gui/res` changes.
- Goldforge-owned resource manifest (9 required / 6 optional), GUI-free `HeadlessBootstrap`, single-read deck hash/parse consistency, seeded single-execution worker with end-to-end deadline and per-instance reuse guard, direct `LobbyPlayerAi`/`Match` Commander execution, structured `goldforge.worker.result.v1` JSON, and single-request CLI are documented in `forge-worker/README.md`.
- Additive 2-or-4-seat support implemented on `m05/worker-two-four-player` from `e923d05110d` (code commit `cee6675781e83a9aacba6b53db7dbc508b4dbef2`; PR https://github.com/cody15johnson/Goldforge/pull/35 open against `develop`, not merged); exact 2-or-4 validation, optional `--deck3/--profile3/--deck4/--profile4`, four-seat runner/result mapping, unchanged two-player JSON (`goldforge.worker.result.v1`), per-instance lifecycle guard only (no JVM-wide guard, no Forge state reset).
- Local clean reactor test run: `mvn -o -pl forge-worker -am clean test` -> `BUILD SUCCESS`; `forge-worker` 69 tests, 0 failures/errors/skips (suite 72.34 s, total 02:16 min), upstream `forge-game` 23 tests passed; log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-full-four-player-test.log`.
- Two-player regression fresh isolated JVM (seed 1001, Default/Hard, Adaptive Enchantment + Vampiric Bloodlust): exit 0, `COMPLETED`, `player_count=2`, winner player 2 `Ai(2)-Vampiric Bloodlust [C17] [2017]`, `AllOpponentsLost`, 18 turns, life delta 15, 40 starting life, only `player1`/`player2` and `deck1`/`deck2` keys, `duration_ms=19448` (`bootstrap=8062`, `game=10475`); artifact `...\two-player-jvm-run\result.json`.
- Four-player fresh isolated JVM validation (seed `2001`, all profiles `Default`, fixtures Abzan Armor/Adaptive Enchantment/Ahoy Mateys/Animated Army, `-Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`, isolated per-run `APPDATA`/`LOCALAPPDATA`): both runs exit 0, stderr empty, `COMPLETED`, `player_count=4`, winner player 3 `Ai(3)-Ahoy Mateys [LCC] [2023]`, `AllOpponentsLost`, `turn_count=46`, `life_delta=68`, 40 starting life, all four deck hashes/99+1/0 matching and outcomes matching. Run 1 `duration_ms=53984` (`bootstrap=8463`, `game=44565`); run 2 `49552` (`7631`, `41006`); wall `54300`/`49866` ms. Complete JSON differed only at `job_id`, `duration_ms`, `bootstrap.duration_ms`, `game.play_duration_ms`; excluding job/timing fields `STABLE_DIFF_COUNT=0`, `STABLE_EQUAL_EXCLUDING_JOB_AND_TIMING=True`. Artifacts under `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\four-player-jvm-runs\run-1\` and `run-2\`.
- M0.5.2 Forge `sim` baseline comparison (investigated, not equivalence): unchanged baseline `cold-4p-seed2001` on `m05/commander-performance-benchmark` (`0ea573700a8`) has same winner/outcome and displayed `Turn 23`, corresponding to worker `turn_count=46` because Forge `GameLogFormatter` displays `ceil(rawTurn/2.0)`. Fixture hashes match and `git diff` vs `fa3a4c4...` for engine source modules is empty; differences include seed timing (`FModel.initialize` before `MyRandom.setRandom` in `sim` vs worker seed before bootstrap), AI construction (baseline `GamePlayerUtil.createAiPlayer` with empty profile reads FModel preferences and consumes `MyRandom` for sleeve index; worker direct `LobbyPlayerAi` explicit profile), baseline `setNoGUIUser()`, baseline in-game `-c 120` timeout setting draw vs worker whole-job `--timeout-ms` returning `TIMEOUT`/`game=null`, and startup/measurement context (baseline `35.851 s` startup / `43,916 ms` game / `80.012 s` wall; worker `7.6-8.5 s` bootstrap / `41,006-44,565 ms` game / `49.6-54.3 s` wall). Recommendation: do not change worker init/lifecycle/seed/timeout for parity; establish a separate worker-native performance baseline.
- Timeout/cancellation/lifecycle contract: one end-to-end deadline covers manifest validation, deck reading/parsing/hash, bootstrap, deck resolution/legality, game execution, and practical result construction; cancellation interruption is best-effort/cooperative and cannot guarantee stopping a running Forge game; parent process is responsible for hard-deadline termination of an unresponsive worker JVM (process-kill/recovery supervisor remains follow-up). A `HeadlessWorker` instance accepts exactly one execution and rejects sequential/concurrent reuse of that same instance; the class does not enforce a JVM-wide single-job restriction, multiple instances in one JVM are not supported or validated, callers embedding the worker must provide process isolation themselves, the CLI's one-request-per-process lifecycle makes separate worker JVMs the intended isolation boundary, and Forge global state is never reset.
- GUI-independence proof: POM/source/classpath tests + repeated real CLI `-Xlog:class+load` run (4,616 classes loaded; 0 matches for `forge.gui`/`forge.model`/`FModel`/`GuiBase`/`GuiDesktop`/`ForgeConstants`/`GamePlayerUtil`/Swing/AWT/FX/LWJGL).
- Broader source-audit findings remain in `docs/MILESTONE-0.5-STATUS.md` and the task records. Not yet proven: worker concurrency/recovery, process-kill supervisor, worker-native performance/memory, resource versioning/update compatibility, telemetry, controller seam, browser service, and benchmark equivalence with Forge `sim`. Do not treat this proof as broad extraction approval.
- Prior four-player validation blocker (2026-12-28) is resolved by the additive 2-or-4-seat implementation and fresh-JVM validation above; historical blocker evidence remains in `docs/issues/M0.5.1-headless-baseline.md` and `docs/WORK-LOG.md`, and GitHub comment https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8174027362 remains open/unclosed.
- PR #34 lifecycle-comment correction (Part A, separate from validation findings, 2026-12-28): posted new reply https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173944631 correcting stale "one job per worker JVM" wording in historical comment https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173227269; historical comment left unchanged. PR #34 remains open/unmerged and was not modified in this session.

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

**Date:** 2026-12-29  
**Agent:** Local coding agent  
**Task(s):** Additive two-or-four-player Commander support in `forge-worker`; four-player seed-2001 validation and benchmark-equivalence investigation (M0.5.1, M0.5.2, M0.5.3, M0.5.4, M0.5.5; GitHub #26/#27/#32 remain open)  
**Branch:** `m05/worker-two-four-player` (created from `e923d05110d`; PR #34 branch `feat/m05-headless-worker-module` untouched/open/unmerged; PR https://github.com/cody15johnson/Goldforge/pull/35 open against `develop`, not merged)  
**Commit:** code commit `cee6675781e83a9aacba6b53db7dbc508b4dbef2` (`feat(worker): support two or four commander seats`) plus documentation commit on this branch (see branch tip)  
**Working tree:** clean after commit/push (verify with `git status`)

### Findings
- Additive 2-or-4-seat support works end-to-end without changing two-player JSON shape or lifecycle contract: schema remains `goldforge.worker.result.v1`; two-player results stay `player_count=2` with only `player1`/`player2` and `deck1`/`deck2`; four-player results report `player_count=4` and add optional `player3`/`player4` and `deck3`/`deck4` fields only.
- Exact 2-or-4 validation is enforced before manifest/bootstrap/game execution: optional `--deck3/--profile3/--deck4/--profile4` must be supplied together; 3-player, incomplete third, incomplete fourth, fourth-without-third, missing/blank value, unknown option, and missing required options return `INVALID_INPUT`/exit 2.
- Four-player real fixture validation passed in two fresh isolated JVMs (seed `2001`, all profiles `Default`, `-Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`, isolated per-run `APPDATA`/`LOCALAPPDATA`): both exit `0`, stderr empty, stdout one UTF-8 JSON line (4,436 bytes), `COMPLETED`, `player_count=4`, `game.classification=WIN`, `draw=false`, winner `player_index=3` / `Ai(3)-Ahoy Mateys [LCC] [2023]`, `win_condition=AllOpponentsLost`, `turn_count=46`, `life_delta=68`, `starting_life=40`; players 1/2/4 lost at 0 life, player 3 won; all four deck SHA-256 values (`Abzan Armor` `03412144...b8903`, `Adaptive Enchantment` `a7553f18...b1821b`, `Ahoy Mateys` `a9f79c6a...6a6c98`, `Animated Army` `5e7ed7f8...75f238f`), 99 main + 1 commander + 0 sideboard, profiles, resources, bootstrap profiles, engine metadata matched.
- Four-player timings: run 1 `duration_ms=53984` (`bootstrap=8463`, `game=44565`), wall `54300 ms`; run 2 `duration_ms=49552` (`bootstrap=7631`, `game=41006`), wall `49866 ms`. Complete JSON differed at exactly four leaf paths: `job_id`, `duration_ms`, `bootstrap.duration_ms`, `game.play_duration_ms`; excluding `job_id`/durations `STABLE_DIFF_COUNT=0`, `STABLE_EQUAL_EXCLUDING_JOB_AND_TIMING=True`. Artifacts under `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\four-player-jvm-runs\run-1\` and `run-2\`.
- Two-player regression in a fresh isolated JVM (seed `1001`, `Default`/`Hard`, Adaptive Enchantment + Vampiric Bloodlust): exit `0`, `COMPLETED`, `player_count=2`, winner player 2 `Ai(2)-Vampiric Bloodlust [C17] [2017]`, `AllOpponentsLost`, `turn_count=18`, `life_delta=15`, 40 starting life, only `player1`/`player2` and `deck1`/`deck2` keys, durations `duration_ms=19448` (`bootstrap=8062`, `game=10475`); artifact `...\two-player-jvm-run\result.json`.
- Forge `sim` M0.5.2 baseline comparison investigated, not established as equivalence: unchanged `cold-4p-seed2001` on `m05/commander-performance-benchmark` (`0ea573700a8`, revision `fa3a4c4...`) has same winner/outcome and displayed `Turn 23`, which equals worker `turn_count=46` because Forge `GameLogFormatter` displays `ceil(rawTurn/2.0)`. Fixture hashes match and `git diff` vs `fa3a4c4...` for engine modules is empty, but seed timing, AI construction/sleeve randomness, `setNoGUIUser()`, timeout semantics (`-c 120` in-game draw vs worker whole-job `TIMEOUT`), and startup/measurement context differ. Recommendation: separate worker-native performance baseline; do not change worker init/lifecycle/seed/timeout for parity.
- Local risks/limitations remain: no worker pool/concurrency/recovery proof, no process supervisor/hard-kill, no worker memory/CPU/GC benchmark, no telemetry/persistence/UI/API, no resource versioning, no CI validation; draw/timeout/execution-failure tests use synthetic/injected values while real proof games ended in wins.

### Implemented
- `RequestParser`, `WorkerRequest`, `GameRunInput`, `HeadlessWorker`, `ForgeGameRunner`, `WorkerResult`, `GoldforgeWorkerCli`, `TestFixtures`: additive 2-or-4-seat model, exact validation, per-seat 40-life checks, all-seat winner mapping with package-private `mapWinnerIndex`, and optional four-seat JSON fields while preserving two-player constructor/API/JSON/behavior.
- `FourPlayerWorkerTest` (21 tests) and `FourPlayerGameExecutionTest` (1 real fixture game test); existing 47 tests retained and passing (69 total).
- Docs updated: `forge-worker/README.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/issues/M0.5.1-headless-baseline.md`, `M0.5.2-commander-performance.md`, `M0.5.3-isolated-workers.md`, `M0.5.4-resource-inventory.md`, `M0.5.5-engine-adapter.md`, `docs/WORK-LOG.md`, and this handoff.
- No Forge source (`forge-core`, `forge-game`, `forge-ai`, `forge-gui`) or `forge-gui/res` changes; PR #34 branch untouched; no merge; no schema redesign; no issue auto-close.

### Tests run
- Command: `mvn -o -pl forge-worker -am clean test`
- Environment: Windows 11 (10.0, amd64), BellSoft LibericaJDK `17.0.21.1`, Apache Maven 3.9.16, offline `-o`, `-Djava.awt.headless=true` test JVM; local only, no CI.
- Result: `BUILD SUCCESS`; `forge-worker` `Tests run: 69, Failures: 0, Errors: 0, Skipped: 0` (suite `72.34 s`, total `02:16 min`); upstream `forge-game` `Tests run: 23, Failures: 0, Errors: 0, Skipped: 0`. Log: `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-full-four-player-test.log`.
- Real CLI runs: two fresh isolated 4p JVMs and one 2p regression JVM as detailed above; artifacts under `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\`.
- Not run / limitations: no CI, no broad benchmark, no worker CPU/heap/GC/RSS measurement, no real-game draw/timeout/process-kill, no worker pool/concurrency/recovery, no benchmark equivalence.

### Remaining
- Owner review/merge decision for the `m05/worker-two-four-player` PR to `develop` (do not merge without approval); PR #34 remains open/unmerged; #26/#27/#32 remain open.
- Separate worker-native performance baseline (worker timings/timeout semantics/explicit profiles/seed) rather than forcing Forge `sim` parity; optional future compatibility mode only as a documented decision.
- M0.5.3 worker pool/1-2-4 concurrency/process-supervisor/hard-kill/recovery; M0.5.4 resource versioning/update boundary; M0.5.5 broader engine-neutral interface; telemetry/controller/browser workstreams.

### Blockers and risks
- No implementation or validation blocker remains for the authorized 2-or-4-seat worker slice and two-run four-player reproducibility; benchmark equivalence is intentionally unresolved and requires a separate performance baseline.
- Residual risks: Forge API drift, `engine.revision` caller-property metadata vs binary hash, engine stdout capture, best-effort cooperative timeout/cancellation with parent hard-kill responsibility, per-instance guard only/no JVM-wide guard, one fixture/seed reproducibility not universal determinism.

### Safeguards / deliberately not changed
No Forge source (`forge-core`, `forge-game`, `forge-ai`, `forge-gui`) or `forge-gui/res` changes; no dependency, schema, baseline report/raw data, fixture, or deck changes; no PR #34 branch edits, force-push, or merge; no out-of-scope pool/telemetry/persistence/UI/API work; no issue auto-close.

### Next action
Owner review of PR #35 (`m05/worker-two-four-player` to `develop`) without merging; keep PR #34 open/unmerged and #26/#27/#32 open. Next scoped work: worker-native performance baseline and M0.5.3 concurrency/isolation proof.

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
