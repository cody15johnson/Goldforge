# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: minimal two-player headless Commander worker proof complete; four-player M0.5.2 baseline validation through the two-player-only `forge-worker` CLI is blocked (2026-12-28); broader M0.5 runtime proofs pending.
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
- Broader source-audit findings remain in `docs/MILESTONE-0.5-STATUS.md` and the task records. Not yet proven: four-player Commander through `forge-worker`, worker concurrency/recovery, process-kill supervisor, performance/memory, resource versioning/update compatibility, telemetry, controller seam, browser service. Do not treat this proof as broad extraction approval.
- Four-player worker validation attempt (2026-12-28) - **FAIL / blocked before execution**: attempted replay of the M0.5.2 four-player seed-2001 baseline (branch `m05/commander-performance-benchmark` at `0ea573700a8`; engine revision `fa3a4c4...`; fixtures `Abzan Armor`/`Adaptive Enchantment`/`Ahoy Mateys`/`Animated Army`; baseline exit 0, winner `Ai(3) Ahoy Mateys`, 23 turns, 43,916 ms game / 80.012 s wall) through `forge-worker` CLI in two fresh JVMs. Current CLI is two-player-only: four-seat probe exited `2` with stderr empty and JSON `status=INVALID_INPUT`, `error.category=unknown-option`, `error.message="unknown option: --deck3"`, `player_count=2`, `duration_ms=0`. No four-player worker game/results/reproducibility or M0.5.2 worker comparison exists. Smallest proposed change (not implemented; owner approval needed): additive 2-or-4 seat support preserving two-player JSON/behavior. Evidence in `docs/issues/M0.5.1-headless-baseline.md`; GitHub comment https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8174027362.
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

**Date:** 2026-12-28  
**Agent:** Local coding agent  
**Task(s):** Part A - PR #34 lifecycle-comment correction; Part B - four-player M0.5.2 baseline validation through `forge-worker` CLI (M0.5.1, M0.5.2, M0.5.3, M0.5.5)  
**Branch:** `m05/four-player-worker-validation` (created from `feat/m05-headless-worker-module` at `0b98c450fbbe997e4239815e0e654fcbee719a77`; PR #34 open/unmerged and not modified; no new PR; no force-push)  
**Commit:** documentation/evidence commit(s) on `m05/four-player-worker-validation` (see branch tip; no application code changes)  
**Working tree:** clean after commit/push (verify with `git status`)

### Findings

#### Part A - PR #34 lifecycle-contract comment correction (separate from validation findings)
- Posted a new PR #34 reply: https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173944631, correcting the stale "one job per worker JVM" wording in historical comment https://github.com/cody15johnson/Goldforge/pull/34#issuecomment-8173227269. Historical comment left unchanged (body/update timestamp verified).
- Correction states: one execution per `HeadlessWorker` instance; sequential or concurrent reuse of the same instance rejected (`EXECUTION_FAILURE`, exit 4, `worker-reuse-rejected`); no JVM-wide single-job guard; multiple instances in one JVM not prevented from executing but unsupported/unvalidated; Forge global state not reset so embedded callers must provide process isolation; CLI handles one request per process and exits, making separate worker JVMs the intended isolation boundary. Cites docs/Javadoc commit `0b98c450fbbe997e4239815e0e654fcbee719a77`; no executable behavior changed.

#### Part B - Four-player M0.5.2 baseline validation through `forge-worker` CLI - **FAIL / BLOCKED**
- Authoritative baseline reused unchanged: branch `m05/commander-performance-benchmark` at `0ea573700a8`; report/raw `docs/benchmarks/m0.5.2/REPORT.md`, `raw/raw_runs.json` run `cold-4p-seed2001`; engine/data revision `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`; seed `2001`; Commander; 4 players; pod order and SHA-256: `Abzan Armor [TDC] [2025].dck` (`03412144B6F363F83873AA012E3AC77E5ECEA84C45D944B497190362195B8903`), `Adaptive Enchantment [C18] [2018].dck` (`A7553F18CF544A6440D67CE8698D9283566463533B33F838A4CE8D5D60B1821B`), `Ahoy Mateys [LCC] [2023].dck` (`A9F79C6AD83FEBB330DACFA3F7B9D839CB3403615E406365FB47F4FD486A6C98`), `Animated Army [BLC] [2024].dck` (`5E7ED7F8587387D2765915BC5B490D660B8C49FE9D8BE83C2A744D29975F238F`). Baseline seed-2001 result: exit `0`, winner `Ai(3)-Ahoy Mateys [LCC] [2023]`, 23 turns, `43,916 ms` game, `80.012 s` wall, `35.851 s` startup, `888.0 MB` peak RSS; effective profiles all `Default`.
- Concrete blocker: `forge-worker` CLI/request/runner/result is two-player-only (`RequestParser`, `WorkerRequest`, `GameRunInput`, `ForgeGameRunner`, `HeadlessWorker`, `WorkerResult`; README declares four-player pods out of scope). Four-seat probe with `--deck1..--deck4` / `--profile1..--profile4`, seed `2001`, `-Dgoldforge.engineRevision=fa3a4c4...` exited `2` with stderr empty and structured JSON `status=INVALID_INPUT`, `error.category=unknown-option`, `error.message="unknown option: --deck3"`, `player_count=2`, `duration_ms=0`; no bootstrap/deck/game ran. `--help` exited `0` listing only deck1/deck2 and profile1/profile2.
- Consequence: no four-player worker game, no two fresh-JVM four-player results, no reproducibility comparison, no M0.5.2 worker comparison. No substitute decks/baseline; two-player runs were not substituted.
- Secondary discrepancies for any future run: baseline `-c 120` is in-game simulation timeout while worker `--timeout-ms` is a whole-job deadline; baseline `sim` seeds after Forge initialization whereas worker seeds before bootstrap and uses direct `LobbyPlayerAi` seats.

### Implemented
- Part A: posted PR #34 correction reply only; no repository code change, no PR #34 branch change/merge.
- Part B: recorded blocker evidence, baseline reference, limitations, and smallest proposed change in `docs/issues/M0.5.1-headless-baseline.md` (canonical), `M0.5.2-commander-performance.md`, `M0.5.3-isolated-workers.md`, `M0.5.5-engine-adapter.md`, `docs/MILESTONE-0.5-STATUS.md`, `docs/WORK-LOG.md`, and this handoff. Posted GitHub issue evidence/blocker comment on #27: https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8174027362. No code/schema/fixture/baseline/Forge changes.
- Smallest proposed change (NOT implemented; needs owner approval): additive 2-or-4 seat support via optional `--deck3/--profile3/--deck4/--profile4` complete pairs only; request/runner generalized to 2/4 seats while preserving existing two-player API/JSON/behavior/lifecycle; optional seat-3/4 fields in result JSON; tests for 2/4/partial CLI and four-player real game with the M0.5.2 fixtures and seed `2001`. Full details in `M0.5.1` task record.

### Tests run
- Command: `mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false`
- Environment: Windows 11, BellSoft LibericaJDK 17.0.21.1, Apache Maven 3.9.16, offline `-o`, headless test JVM; local only, no CI.
- Result: `Tests run: 47, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (clean reactor; suite `33.32 s`; total `1:47 min`).
- CLI probe: `--help` exit `0`; four-seat probe exit `2`, stdout structured JSON `INVALID_INPUT`/`unknown-option` (`unknown option: --deck3`), stderr empty (exact command/JSON in `M0.5.1` and `WORK-LOG`).
- Not run / limitations: no four-player worker execution or two fresh-JVM four-player result comparison (blocked at argument parsing); no broad M0.5.2 benchmark repeat; no four-player result fields to compare; no CI validation claimed.

### Remaining
- Owner decision on the proposed additive 2/4-seat worker support; if approved, implement it in an separately authorized code change and rerun the two fresh-JVM four-player validation against the unchanged M0.5.2 baseline.
- Owner review of PR #34 to `develop` (do not merge without approval).
- Worker pool/multi-JVM scaling and process supervisor/hard-kill/recovery proof (M0.5.3); versioned resource/update compatibility proposal (M0.5.4); four-player engine-adapter acceptance and broader interface (M0.5.5); telemetry/controller/browser workstreams; #26/#27/#32 remain open.

### Blockers and risks
- Concrete Part B blocker: two-player-only `forge-worker` CLI/request/runner/result; four-player acceptance unproven and validation assessment FAIL/blocked.
- Secondary risk for future comparison: baseline in-game timeout vs worker whole-job deadline and differing seed/boot ordering; verify rather than assume outcome reproduction.
- Existing risks remain: Forge API drift, classpath revision fallback `GIT`, engine stdout capture, best-effort cooperative timeout/cancellation with parent hard-kill responsibility, per-instance guard only/no JVM-wide guard.

### Safeguards / deliberately not changed
No Forge source (`forge-core`, `forge-game`, `forge-ai`, `forge-gui`) or `forge-gui/res` changes; no dependency, schema, deck, fixture, baseline, or worker code changes; no PR #34 branch edits, new PR, force-push, or merge; no substitute for the four-player baseline; no out-of-scope pool/telemetry/persistence/UI work.

### Next action
Obtain owner direction on the smallest proposed additive 2/4-seat worker change before implementing anything. Keep the current Part B result documented as FAIL/blocked until four-player support is authorized, implemented, tested, and validated in two fresh JVMs against the unchanged M0.5.2 seed-2001 baseline. Keep PR #34 open/unmerged and #26/#27/#32 open.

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
