# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: minimal two- and four-player headless Commander worker proof exists on open PR #35 (not merged to `develop`); current-worker supervision audit completed; M0.5.3 orchestration/job-ledger design proposal (revision 2) is on `docs/m053-orchestration-job-ledger` (PR #37) pending owner review; broader M0.5 runtime proofs pending.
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

GitHub Issues are enabled in this repository. Native issues are active task trackers (#27 and #31 are the relevant open issues for the M0.5.3 worker/supervision and orchestration work); the Markdown files under `docs/issues/` remain the detailed in-repository task specifications and collaboration records. Keep task records and corresponding GitHub issues synchronized for progress, decisions, blockers, and links. Git commits and pull requests on `develop` remain the shared review channel. The local agent must push its feature branch/PR and update the handoff so ChatGPT can retrieve the latest state from Git.

## Latest verified checkpoint

- Open PR #35 (`m05/worker-two-four-player` -> `develop`, head `cc27cc173afb19b00f3307448b288c58a794896e`, **open/unmerged**) contains the single-request 2-or-4-seat `forge-worker` CLI with schema `goldforge.worker.result.v1`, exit codes `COMPLETED/0`, `INVALID_INPUT/2`, `INIT_FAILURE/3`, `EXECUTION_FAILURE/4`, `TIMEOUT/5`, `CANCELLED/6`, no persistence/dedupe/result-redelivery/pool/persistent multi-request mode, per-instance lifecycle guard only, and no Forge state reset. Last local validation on PR #35 head: `mvn -o -pl forge-worker -am clean test` -> 74 worker tests + 23 upstream `forge-game` tests passed, 0 failures/errors/skips; four-player seed-2001 fixtures reproduced across two fresh isolated JVMs on stable fields; two-player regression matched prior fields. No current-worker concurrency/pool or persistent-recovery validation exists yet.
- Open PR #36 (`fix/m05-nonstacking-keyword-normalization` -> `m05/worker-two-four-player`, head `26f75ad20edc31f00e8f966fb7d90d45174c7b6c`, **open/unmerged**) is a separate layered worker fix; it was not modified or included in this design work.
- Current-worker supervision audit completed and posted on GitHub: issue #27 evidence <https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8211851025> and issue #31 implications <https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8211856510>. Audit result: all 9 required supervision scenarios passed; one JVM per game, parent deadlines, process-tree kill/reap, fresh replacement, and sibling isolation worked in the tested Windows scope; all 10 worker PIDs were reaped; evidence manifest SHA-256 `c53b2444d3fa1515e591eac838f5805d6421c44f85720a1b97379280d7c9b349` (local temp evidence under `C:\Users\C15jo\AppData\Local\Temp\opencode\m053-supervision-validation\`). Critical finding: when a valid result was lost after worker completion but before parent capture, the current CLI left no durable `job_id`-keyed record, so completion could not be recovered or proven.
- PR #33 (`m05/isolated-worker-proof`, **open/unmerged**) measured the older `forge-gui-desktop` `SimulateMatch` runner/persistent-worker prototype. Its throughput/memory findings are background context only, not validation of the current `forge-worker`.
- M0.5.3 orchestration/job-ledger design proposal is on branch `docs/m053-orchestration-job-ledger` (PR #37 -> `develop`, https://github.com/cody15johnson/Goldforge/pull/37, **open/unmerged**, initial commits `6b77ee519f1`/`495e9001b7c`, revision 2 commit `8602d6b5620`) at `docs/architecture/m0.5.3-orchestration-and-job-ledger.md`. **Status: revision 2 proposal pending owner review; no architecture decision is accepted and `docs/DECISIONS.md` was not changed.** Revision 2 covers Parts A–G with precise execution guarantees/non-guarantees (no guaranteed at-least-once execution; same-`job_id` retry only for proven `not_started`; `completion_unknown` terminal; new-`job_id` replacement with `supersedes_job_id`; at most one accepted result; ack loss never reruns), immutable versioned resource snapshots and separate artifact provenance, complete fail-closed Windows Job Object containment lifecycle, explicit SQLite/filesystem durability boundary (WAL + `synchronous=FULL`, content-addressed evidence, crash matrix, orphan/integrity handling, backup/restore, process-crash vs power-loss/storage-failure limits), independent Gate 1 ledger/state-machine first implementation gate (fake process controller/outputs), Gate 2 real `forge-worker` integration, 33-case failure-injection plan, and triaged owner decisions (§10.1 pre-implementation, §10.2 evidence/pre-production, §10.3 architectural consequences). Recommended initial architecture remains single local supervisor + embedded local SQLite ledger (dependency approval required; zero-dependency fallback documented) + filesystem evidence + immutable snapshot store + Windows-first Job Object containment; initial concurrency one worker. Refinement summaries posted on #27 (<https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8214071714>) and #31 (<https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8214072101>). No code, schema, dependency, resource-snapshot, process-controller, Forge source/resource, or PR #35/#36 changes were made.
- Owner decisions and unresolved technical items are in §10 of `docs/architecture/m0.5.3-orchestration-and-job-ledger.md`; nothing is approved. No SQLite/process-controller/snapshot implementation is authorized.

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

**Task(s):** M0.5.3 orchestration design refinement before owner approval; GitHub #27/#31 refinement summaries; task record/work-log/handoff updates

**Branch:** `docs/m053-orchestration-job-ledger` (from `origin/develop` at `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`; PR #37 open/unmerged; PR #35 and PR #36 untouched)

**Commit:** initial docs `6b77ee519f1` / `495e9001b7c`; revision 2 `8602d6b5620`; link/record follow-up commit at branch tip (see `git log`); no code commits

**Working tree:** clean after final commit/push

### Findings
- The current `forge-worker` computes one game and exits, but owns no durable job-keyed result record, acknowledgement, dedupe, or recovery. Losing stdout/`--output` before parent capture erases evidence of completion (audit scenario 9).
- Correct guarantees must not imply every accepted job executes: zero executions are possible; no at-least-once or exactly-once execution guarantee is claimed. Same-`job_id` retry is allowed only for proven `not_started` attempts; any attempt that may have started and cannot be verified becomes `completion_unknown`, terminal for that job. Replacement requires new `job_id` + optional `supersedes_job_id`. At most one authoritative result is accepted per immutable `job_id`; ack loss/duplicate never triggers execution.
- Revision 2 removed the old same-job explicit timeout retry: `timed_out`, `failed`, `cancelled`, and `completion_unknown` are terminal for the original job; replacement is a new linked job.
- A fingerprint alone cannot stop mutable resource changes: workers must run against immutable, versioned Forge resource snapshots pinned at acceptance and verified pre-launch; updates create new snapshots, old jobs stay pinned to identical bytes, and cleanup preserves referenced snapshots. Worker binaries, engine binaries/JDK, AI profiles, decks, and Forge resources have separate provenance.
- Windows containment requires a fail-closed launch order: Job Object with kill-on-job-close/no breakaway, `CREATE_SUSPENDED`, assign/verify job membership before `ResumeThread`, record PID + creation time and assignment proof before resume, terminate/reap the whole job, handle supervisor crash via handle closure, reject PID-only/`taskkill` containment, and clean handles/dirs only after confirmation.
- SQLite and filesystem evidence are separate systems with no cross-store transaction. Revision 2 defines WAL/`synchronous=FULL` settings, evidence temp-write/flush/no-overwrite publication and checksum verification before SQLite commit, crash matrix, orphan GC, missing/corrupt evidence handling, quiescent backup/restore, and distinct process-crash/power-loss/storage-failure limits. Recommended: inline authoritative result bytes in SQLite plus content-addressed filesystem evidence.
- First implementation gate must be the ledger/state machine independently of Forge (fake process controller, fake worker outputs, persistence failure injection); only after it passes may Gate 2 integrate the real worker. UI/API is outside the initial gate.
- Owner decisions are triaged in §10: pre-implementation (10.1), evidence/pre-production (10.2), and architectural consequences (10.3). Recommendations are not approvals; SQLite dependency approval remains with the owner; initial concurrency recommended at one worker; Windows-first; resource-snapshot semantics must be settled before implementation; retention/backup before production use.

### Implemented
- Revised `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` to revision 2: guarantees/non-guarantees §1.5; immutable snapshots/provenance §2.5–2.7; full Windows containment lifecycle §5.2–5.4; durability boundary §4.7; Gate 0–3 boundaries §7.4; 33-case failure-injection plan §8; triaged decisions §10; unresolved technical questions §10.4.
- Posted new refinement summaries (historical comments preserved) on issue #27 <https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8214071714> and issue #31 <https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8214072101>.
- Updated `docs/issues/M0.5.3-isolated-workers.md`, `docs/WORK-LOG.md`, and this handoff for the revision 2 documentation session.

### Tests run
- Documentation-only change: no Maven tests, builds, worker runs, runtime benchmarks, or CI validation were run.
- Local environment: Windows 11, Python 3.15.2, Git for Windows.
- `git diff --check` -> clean (no whitespace errors).
- Local Python documentation validation -> pass: required Parts A–G, all 8 lifecycle states, required edge cases, new guarantee/snapshot/Windows/durability/gate/decision terms present; both JSON examples parse; 33 failure-injection test rows detected; Markdown table column consistency check -> pass.
- No implementation/process-controller/resource-snapshot tests exist or were claimed; Gate 1 tests remain future authorized work.

### Remaining
- Owner review of revision 2 (`docs/architecture/m0.5.3-orchestration-and-job-ledger.md`, PR #37) and the §10.1 decisions required before implementation, plus resolution of §10.4 questions. Nothing is accepted until the owner approves and records a decision in `docs/DECISIONS.md`.
- Owner review/merge decision for PR #35, PR #36, and PR #37 (all open/unmerged; do not merge without owner approval; PR #36 builds on PR #35 branch).
- After explicit authorization, start **Gate 1 only**: independent ledger/state-machine implementation and fake-controller/fake-output failure-injection tests; do not start Forge supervisor/resource-snapshot/UI work before Gate 1 passes.
- M0.5.3 remains partial/open: 1/2/4-worker measurements, persistence, snapshot store, Windows controller, recovery, and no-loss/no-duplicate proof remain unimplemented.

### Blockers and risks
- No technical blocker to documentation; implementation awaits explicit authorization and owner decisions on D1–D10 / E-items in §10.
- Unresolved technical questions remain in §10.4: snapshot storage/read-only enforcement on Windows, manifest normalization, verification strategy, `--resources` isolation/read-only worker behavior, SQLite packaging/driver, inline vs file-only evidence corruption policy, host nested-job variants, and long-term snapshot availability.
- Current worker has no external cancellation channel, durable result acknowledgment, attempt ID, or crash recovery; supervisor must own these externally.
- `engine.revision` is caller-supplied metadata and is insufficient for provenance; worker result does not echo profile/resource hashes, so pre-launch orchestration verification is required.
- PR #33 persistent-runner throughput/memory observations belong to the old `SimulateMatch` implementation and must not be used as current-worker capacity/baseline evidence.

### Safeguards / deliberately not changed
- Documentation only: no production code, supervisor, ledger, SQLite implementation, process controller, resource-snapshot implementation, worker CLI/protocol/schema/lifecycle/timeout, dependency, Forge source/resource, or runtime changes.
- PR #35 and PR #36 untouched; PR #37 remains open/unmerged; no rebase, force-push, history rewrite, or merge.
- No architecture decision marked accepted; `docs/DECISIONS.md` unchanged; previous issue comments preserved and new comments appended.
- Old PR #33 evidence still explicitly separated from current-worker evidence.

### Next action
- Owner review of revision 2 and §10.1 pre-implementation decisions (notably SQLite dependency, snapshot contract, retry/terminal semantics, ack semantics, platform/containment contract).
- Await explicit implementation authorization; if granted, begin with Gate 1 ledger/state-machine tests independently of Forge.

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
