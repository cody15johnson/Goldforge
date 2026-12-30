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
- PR #35 narrow CLI/result review corrections implemented on `m05/worker-two-four-player` (code commit `45f3fb16abee0b4a41d2c7398f18a314cad480eb`): `RequestParser` rejects duplicate occurrences of every value-taking option with `INVALID_INPUT`/`invalid-argument` (`duplicate option: --<name>`) instead of overwriting, including mixed `--option=value`/`--option value` forms while keeping distinct option names separate; `WorkerResult.cliInputFailure` + `RequestParser.inferPlayerCount` infer invalid-input `player_count` conservatively (`4` if any seat-3/4 option supplied, `2` if all four seat-1/2 options supplied without seat-3/4 options, else `null`; inferred 4 emits null seat-3/4 fields, null emits no seat-3/4 fields); successful two-/four-player JSON and game execution unchanged.
- Defensive `NonStackingKWList.txt` normalization implemented on new branch `fix/m05-nonstacking-keyword-normalization` from PR #35 head (`cc27cc173af...`; PR #35 branch untouched), code commit `5e0adc6fea34c0924b7874589ecee189cbde60d2`, PR #36 https://github.com/cody15johnson/Goldforge/pull/36 (base `develop`, stacked logically on PR #35, open/unmerged). `HeadlessBootstrap.loadNonStackingKeywords` trims leading/trailing whitespace before adding entries to `CardUtil.NON_STACKING_LIST` while preserving internal whitespace and skipping empty/whitespace-only/single-character entries; actual resource and fixtures covered by 4 new `NonStackingKeywordResourceTest` tests. Latest full clean reactor: `mvn -o -pl forge-worker -am clean test` -> `forge-worker` **78 tests**, `forge-game` **23 tests**, 0 failures/errors/skips, 0 Checkstyle violations, `BUILD SUCCESS`; log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-nonstacking-full-test.log`. Upstream `Card-Forge/forge` `master` `forge-gui/res/lists/NonStackingKWList.txt` line 34 has same trailing space; no dedicated upstream issue/PR found; no upstream change submitted; no Forge source or `forge-gui/res` changed.
- Local clean reactor test run (latest correction pass): `mvn -o -pl forge-worker -am clean test` -> `BUILD SUCCESS`; `forge-worker` 74 tests, 0 failures/errors/skips (suite 66.53 s, total 02:12 min), upstream `forge-game` 23 tests passed (0 failures/errors/skips), checkstyle 0 violations; log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-review-corrections-test.log`. Prior four-player validation run: `forge-worker` 69 tests, `BUILD SUCCESS` (suite 72.34 s, total 02:16 min), log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-full-four-player-test.log`.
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

**Date:** 2026-12-30

**Agent:** Local coding agent

**Task(s):** Defensive `NonStackingKWList.txt` normalization (M0.5.4 audit follow-up; GitHub #27/#32 updated; #26/#27/#32 remain open)

**Branch:** `fix/m05-nonstacking-keyword-normalization` (new focused branch from PR #35 head `cc27cc173afb19b00f3307448b288c58a794896e` because `forge-worker` is not on `develop`; PR #35 branch `m05/worker-two-four-player` untouched; PR #34 branch untouched)

**Commit:** code commit `5e0adc6fea34c0924b7874589ecee189cbde60d2` (`fix(worker): normalize non-stacking keyword entries`) plus documentation commit on this branch (see branch tip)

**Pull request:** https://github.com/cody15johnson/Goldforge/pull/36 (base `develop`; open, not merged; stacked logically on PR #35 until #35 merges)

**Working tree:** clean after commit/push (verify with `git status`)

### Findings
- Confirmed defect: real `forge-gui/res/lists/NonStackingKWList.txt` line 34 contains `Split Second ` (trailing space); `HeadlessBootstrap` copied raw lines into `CardUtil.NON_STACKING_LIST`, so `CardUtil.isStackingKeyword("Split Second")` returned `true` instead of `false`.
- Upstream repo `Card-Forge/forge` (`master`) path `forge-gui/res/lists/NonStackingKWList.txt` line 34 has the same trailing space; Goldforge copy is content-identical after CRLF-to-LF normalization (SHA-256 `66c658bd0f7762a909b7598a202643af00da257bf3bb528d7892c978ba058fe4`; local CRLF hash `30cdec7f...`). No existing upstream issue/PR specifically corrects the trailing space; open meta issue #3307 mentions future keyword-class replacement but not this line.
- No Forge source or `forge-gui/res` changes; no manifest redesign, other resource validation, lifecycle, or process-isolation changes.

### Implemented
- `HeadlessBootstrap.loadNonStackingKeywords(ResourceManifest)` (package-private loader path extracted from `loadDynamicGameData`): trims leading/trailing whitespace from each entry before adding to `CardUtil.NON_STACKING_LIST`, preserves internal whitespace, skips empty/whitespace-only entries (and existing single-character skip), and preserves existing empty/`produced no keywords` `invalid-resource` errors and bootstrap order.
- Added `NonStackingKeywordResourceTest` (4 tests): actual real resource via full `TestFixtures.bootstrap()` verifies `Split Second` is normalized/not padded, `CardUtil.isStackingKeyword("Split Second") == false`, ordinary non-stacking `Flying`/`Lifelink` remain non-stacking, and `Kicker` remains stacking; fixture tests verify edge space/tab trimming, preserved internal spaces/tabs with classification checks, blank/whitespace-only lines skipped, and whitespace-only file still failing `invalid-resource`/`produced no keywords`.
- Docs updated: `forge-worker/README.md`, `docs/issues/M0.5.4-resource-inventory.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/WORK-LOG.md`, this handoff.

### Tests run
- Focused: `mvn -o -pl forge-worker -am test "-Dtest=goldforge.worker.NonStackingKeywordResourceTest" "-Dsurefire.failIfNoSpecifiedTests=false"` -> 4 tests, 0 failures/errors/skips, 0 Checkstyle violations, `BUILD SUCCESS` (47.728 s total; log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-nonstacking-focused-test.log`).
- Full clean reactor: `mvn -o -pl forge-worker -am clean test` -> `BUILD SUCCESS`; `forge-worker` **78 tests**, 0 failures/errors/skips (suite 72.53 s, total 02:24 min); upstream `forge-game` **23 tests**, 0 failures/errors/skips; 0 Checkstyle violations; log `C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\mvn-nonstacking-full-test.log`.
- Environment: Windows 11, BellSoft LibericaJDK 17.0.21.1, Maven 3.9.16, offline `-o`, headless test JVM; local only, no CI.
- Real resource file exercised by full bootstrap test; fixture content used for isolated whitespace variants.

### Remaining
- Owner review/merge decision for PR #36 and PR #35; do not merge without approval. Keep PR #34 open/unmerged and #26/#27/#32 open.
- Upstream `Card-Forge/forge` correction (remove trailing space at `forge-gui/res/lists/NonStackingKWList.txt` line 34) awaits owner approval; no upstream push/PR created.
- Broader M0.5 audit follow-ups (content preflight, optional diagnostics, isolation documentation, versioned resource manifest) remain separate pending approval.

### Blockers and risks
- No blocker for this narrow fix. Defensive normalization intentionally remains even if an upstream fix later lands. No CI result available; no fresh real-game CLI rerun (gameplay path unchanged; classification verified by actual bootstrap + focused tests).

### Safeguards / deliberately not changed
No Forge source or `forge-gui/res` edits, manifest redesign, other resource validation, lifecycle/isolation changes, dependencies, PR #34/#35 edits, or merges. Tests were not weakened; no broad extraction claimed.

### Next action
Owner review of PR #36 without merging; issue #27 (implementation/validation) and issue #32 (upstream-maintenance implication) updated; await owner approval before any upstream correction.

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
