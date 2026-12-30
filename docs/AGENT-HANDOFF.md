# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: minimal two- and four-player headless Commander worker proof exists on open PR #35 (not merged to `develop`); current-worker supervision audit completed; M0.5.3 orchestration/job-ledger design proposal added on `docs/m053-orchestration-job-ledger` and pending owner review; broader M0.5 runtime proofs pending.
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
- M0.5.3 orchestration/job-ledger design proposal added on branch `docs/m053-orchestration-job-ledger` (PR #37 -> `develop`, https://github.com/cody15johnson/Goldforge/pull/37, **open/unmerged**, first commit `6b77ee519f1`) at `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` covering Parts A–G (immutable job identity/inputs, durable lifecycle/crash boundaries, result durability/idempotency, parent supervision contract, retry/recovery policy, implementation comparison/boundary/observability, failure-injection matrix). Status is **proposal pending owner review**; no architecture decision is accepted and `docs/DECISIONS.md` was not changed. Recommended initial architecture: one local supervisor process with an embedded local SQLite ledger (proposed new dependency, requiring owner approval), filesystem evidence store, strict result validator, and Windows-first Job Object process controller. Design summaries posted on issues #27 (<https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8212065810>) and #31 (<https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8212066252>). No code, schema, dependency, Forge source/resource, or PR #35/#36 changes were made for this design.
- The design's unresolved owner decisions are listed in §10 of `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` (ledger technology/dependency, retry policy, unknown-completion semantics, retention, artifact/resource fingerprinting, acknowledgement semantics, job-id format, concurrency/resource budget, platform scope, failure mapping, cancellation-race rule, architecture acceptance).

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

**Task(s):** M0.5.3 orchestration and durable job-ledger design; GitHub #27/#31 design summaries; task record/work-log/handoff updates

**Branch:** `docs/m053-orchestration-job-ledger` (focused documentation branch from `origin/develop` at `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`; PR #37 open/unmerged; PR #35 and PR #36 untouched)

**Commit:** first docs commit `6b77ee519f1`; follow-up doc-link commit at branch tip (see `git log`); no code commit

**Working tree:** clean after commit/push

### Findings
- The current `forge-worker` computes one game and exits, but owns no durable job-keyed result record, acknowledgement, dedupe, or recovery. Losing stdout/`--output` before parent capture erases evidence of completion (audit scenario 9).
- Durable accounting must live in a supervisor-owned ledger keyed by immutable `job_id`, with canonical input fingerprinting, attempt records, atomic single-result acceptance, and idempotent acknowledgement/redelivery.
- Recommended initial architecture: single local supervisor + embedded local SQLite ledger (pending owner approval for the dependency) + filesystem evidence/artifact store + strict validator + Windows-first Job Object process controller. Fallback without new dependency: file-based ledger behind the same interfaces, with crash-consistency treated as a first-class tested subsystem.
- The worker will not be changed for this initial layer: one fresh JVM per attempt, single-request CLI, `goldforge.worker.result.v1`, no persistent worker protocol, no worker-side persistence/acks/cancel RPC, no Forge state reset.
- Recoverable at-least-once computation is paired with at-most-once accepted result recording; this is not an exactly-once execution claim. Accepted result states are `result_ready` and `acknowledged`; `failed`, `timed_out`, `cancelled`, and `completion_unknown` never imply a game result.
- Duplicate submission with same `job_id` + canonical `input_fingerprint` is idempotent; same `job_id` with a different fingerprint is rejected without mutating original job. Duplicate identical result delivery is a no-op; conflicting result delivery is rejected/quarantined without overwriting the first authoritative result.
- Acknowledgement loss is resolved by idempotent redelivery/ack, never by rerunning the game. Only proven not-started launch failures are automatically retryable in the initial policy; crashes/timeouts/cancellations/invalid output after start do not auto-retry. Deterministic seed rerun is reproduction evidence, not proof the original attempt completed.
- Cancellation racing with clean completion resolves by durable commit order: a cleanly accepted result wins; emitted-but-unverified output after forced termination becomes `completion_unknown`, not `cancelled`/win/draw.

### Implemented
- Added `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` (Parts A–G, state diagram, transition/crash-boundary tables, retry matrix, architecture comparison and recommendation, observability, migration path, 12 owner decisions, 22-case failure-injection test plan).
- Updated `docs/issues/M0.5.3-isolated-workers.md` with the 2026-12-30 design session note.
- Updated `docs/WORK-LOG.md` with a dated 2026-12-30 entry.
- Updated this handoff.
- Opened PR #37 (https://github.com/cody15johnson/Goldforge/pull/37) and posted design summaries on issues #27 (<https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8212065810>) and #31 (<https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8212066252>).

### Tests run
- Documentation-only change: no Maven tests, builds, worker runs, or runtime benchmarks were run for this design task; no CI validation claimed.
- Local environment: Windows 11, Python 3.15.2, Git for Windows.
- `git diff --check` -> clean (no whitespace errors).
- Local Python document validation script -> pass: required Parts A–G, all 8 lifecycle states, all required edge cases, and key terms present; 2 JSON example blocks parsed successfully.
- `git diff --stat` against `origin/develop` -> 4 files changed (design doc + task record/work log/handoff; docs-only).

### Remaining
- Owner review of the design proposal, PR #37, and decisions in §10; do not treat any part as accepted until the owner approves and records a decision in `docs/DECISIONS.md`.
- Owner review/merge decision for PR #35, PR #36, and PR #37 (all open/unmerged; do not merge without owner approval; PR #36 builds on PR #35 branch).
- After authorization, follow the first implementation sequence in §7.4 of the design: versioned job/result/ledger schema and validator with fake-process tests, ledger repository/atomic acceptance/ack, Windows process controller and local supervisor loop, startup recovery, then API/UI wiring.
- M0.5.3 remains partial/open: 1/2/4-worker comparisons, throughput/memory scaling, persistence, safe no-loss/no-duplicate accounting, and recovery remain unimplemented.

### Blockers and risks
- No technical blocker to the design; implementation awaits owner direction on the §10 decisions (notably the proposed SQLite dependency vs zero-dependency file store).
- Current worker has no external cancellation channel, durable result acknowledgment, attempt ID, or crash recovery; supervisor must own these externally.
- `engine.revision` is caller-supplied metadata; binary/resource provenance and pinning must be defined before reproducibility claims.
- PR #33 persistent-runner throughput/memory observations belong to the old `SimulateMatch` implementation and must not be used as current-worker capacity/baseline evidence.

### Safeguards / deliberately not changed
- Documentation only: no supervisor, ledger, launcher, worker protocol/schema/lifecycle/timeout, dependency, Forge source/resource, or runtime code changes.
- No edits, rebases, force-pushes, or merges involving PR #35 or PR #36; no merge to `develop`/`master`; no accepted decision added to `docs/DECISIONS.md`.
- Old PR #33 evidence explicitly separated from current-worker evidence; no throughput/memory numbers invented for the current worker.

### Next action
- Owner review of `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` (PR #37) and the §10 decisions; provide direction on ledger dependency and retry/recovery policies.
- Await authorization before any implementation; design summary comments are posted on issues #27 and #31.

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
