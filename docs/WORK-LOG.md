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

## 2026-12-30 — M0.5.3 orchestration and durable job-ledger design

> **Revision note:** The 2026-12-31 revision entry below supersedes the “at-least-once” target wording and same-job timeout-retry allowance in this initial entry, and expands the matrix from 22 to 33 cases. The initial entry is retained as the historical first-design record.

**Agent:** Local coding agent
**Branch:** `docs/m053-orchestration-job-ledger` (from `origin/develop` at `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`; docs-only; PR #35 and PR #36 untouched)
**Tasks:** M0.5.3; GitHub #27/#31 (design summary comments)
**Pull request:** https://github.com/cody15johnson/Goldforge/pull/37 (base `develop`; open/unmerged; first commit `6b77ee519f1`)
**GitHub design summaries:** #27 https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8212065810 and #31 https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8212066252
**Code changes:** None
**Runtime validation:** Not performed (documentation-only design task); no builds, tests, or benchmarks run

### Findings
- Current `forge-worker` (open PR #35, `m05/worker-two-four-player` at `cc27cc173afb19b00f3307448b288c58a794896e`, not merged) is a single-request, one-JVM-per-invocation bridge with schema `goldforge.worker.result.v1` and statuses `COMPLETED/0`, `INVALID_INPUT/2`, `INIT_FAILURE/3`, `EXECUTION_FAILURE/4`, `TIMEOUT/5`, `CANCELLED/6`. It has no durable job ledger, dedupe, result acknowledgement/redelivery, external cancellation channel, attempt ID, crash recovery, worker pool, or Forge state reset.
- Current-worker supervision audit (Issue #27 comment <https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8211851025>; Issue #31 comment <https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8211856510>) passed all 9 scenarios and reaped all 10 worker PIDs, proving parent launch/deadline/process-tree kill/reap/replacement and sibling isolation in the tested Windows scope. It also proved that losing a valid result after completion but before parent capture leaves no durable `job_id`-keyed record, so completion cannot be recovered or proven from the current CLI.
- PR #33's persistent-runner report is based on the older `forge-gui-desktop` `SimulateMatch` runner and is prior context only, not validation or capacity evidence for the current worker.
- Recommended initial architecture (proposal): one local supervisor process + embedded local SQLite ledger (proposed new dependency requiring owner approval; zero-dependency file-store fallback documented) + filesystem evidence/artifact store + strict result validator + Windows-first Job Object process controller. Target is recoverable at-least-once computation with at-most-once accepted result recording per immutable `job_id` — not an exactly-once execution claim.

### Implemented
- Added `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` covering:
  - Part A: immutable job identity/inputs, canonical `input_fingerprint`, duplicate/conflicting submission rules.
  - Part B: durable lifecycle states (`queued`, `running`, `result_ready`, `acknowledged`, `failed`, `timed_out`, `cancelled`, `completion_unknown`), attempt records, transition contract, crash-boundary analysis, explicit edge cases (supervisor crash during execution; worker crash before result; completion before result persistence; persistence before acknowledgement; acknowledgement loss; duplicate submission; retry after unknown completion; cancellation racing completion).
  - Part C: result durability/validation, atomic acceptance, attempt identity/fencing, duplicate/conflicting result delivery, authoritative-result recovery.
  - Part D: parent supervision/launch contract, hard deadlines/process-tree termination/reaping, orphan detection/recovery, isolated per-attempt runtime paths, concurrency/resource limits.
  - Part E: retry/recovery classification matrix (only proven not-started launch failures auto-retry initially; ambiguous started attempts remain `completion_unknown`; deterministic rerun is reproduction, not proof of original completion) and startup recovery algorithm.
  - Part F: comparison of file-store launcher vs local SQLite ledger+launcher vs elaborate queue/supervisor; recommendation, boundary, minimum observability, first implementation sequence.
  - Part G: 22-case failure-injection test matrix.
  - Unresolved decisions for owner (§10) and migration path from current CLI (§9).
- Updated `docs/issues/M0.5.3-isolated-workers.md` status/session note, `docs/AGENT-HANDOFF.md`, and this work log.
- No changes to supervisor/ledger/worker protocol/schema/lifecycle/timeout, dependencies, Forge source/resources, PR #35, PR #36, or `docs/DECISIONS.md`.

### Validation actually run
- Documentation-only; no Maven builds/tests or runtime validation were run.
- Environment: Windows 11, Python 3.15.2, Git for Windows.
- `git diff --check` -> clean.
- Local Python document validation -> pass: required Parts A–G, all 8 lifecycle states, required edge cases, and key terms present; both JSON example blocks parsed successfully.
- `git diff --stat` against `origin/develop` -> 4 files changed (design doc + task record/work log/handoff; docs-only).

### Remaining / next
- Owner review of the design proposal (PR #37) and §10 decisions (including whether to approve the SQLite dependency vs file-store fallback); no decision is accepted until recorded in `docs/DECISIONS.md`.
- Implementation awaits authorization, starting with schema/validator/state tests and ledger repository, then Windows process controller/supervisor/recovery and the §8 failure-injection matrix.
- M0.5.3 remains partial/open: 1/2/4-worker concurrency comparisons, current-worker throughput/memory scaling, persistence, recovery, and safe no-loss/no-duplicate proof are not implemented.

### Safeguards
- Proposal only; no architecture decision marked accepted.
- Old PR #33 `SimulateMatch` evidence kept distinct from current-worker evidence; no current-worker performance numbers claimed.
- No PR #35/#36 edits, merges, rebases, or force-pushes; no production data or secrets touched.

## 2026-12-31 — M0.5.3 orchestration design refinement (revision 2)

**Agent:** Local coding agent
**Branch:** `docs/m053-orchestration-job-ledger` (PR #37 open/unmerged; documentation-only; PR #35 and PR #36 untouched)
**Tasks:** M0.5.3; GitHub #27/#31 refinement summaries
**Commits:** revision 2 design commit `8602d6b5620`; record/link follow-up commit at branch tip (see `git log`); no code commit
**Refinement summaries:** #27 https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8214071714 and #31 https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8214072101 (new comments; prior evidence/comments preserved)
**Code changes:** None
**Runtime validation:** Not performed (documentation-only design refinement); no builds, tests, or worker runs

### Findings
- The previous “recoverable at-least-once computation” wording implied guaranteed execution; revision 2 replaces it with explicit guarantees and non-guarantees: accepted jobs may execute zero or more times, there is no exactly-once execution claim, and only at most one authoritative result acceptance per immutable `job_id` is guaranteed.
- Same-`job_id` retry is permitted only for attempts proven `not_started` (no process created, or a suspended process terminated and verified gone before resume). Started/unverifiable outcomes become `completion_unknown`, terminal for that job; replacements use a new `job_id` + optional `supersedes_job_id`. The previous explicit same-job timeout retry was removed: `timed_out`, `failed`, `cancelled`, and `completion_unknown` are all terminal for the original job.
- A fingerprint alone cannot keep mutable resources fixed during worker loading; revision 2 defines immutable, versioned Forge resource snapshots pinned at acceptance and verified pre-launch, with read-only published snapshots, new snapshots on update, identical bytes across attempts, and reference-protected retention/GC. Worker binaries, engine binaries/JDK, AI profiles, decks, and resources are separately tracked provenance classes.
- Windows-first containment now has a complete fail-closed Job Object launch lifecycle: configure `KILL_ON_JOB_CLOSE` without breakaway, create worker suspended, assign/verify job membership before `ResumeThread`, persist PID + creation time and assignment proof before resume, terminate/reap the entire job, handle supervisor crash via handle closure/restart reconciliation, prevent PID-reuse errors, and clean handles/dirs only after zero active processes and evidence capture. Platform limitations and non-goals (no `taskkill`/PID-only containment fallback) are explicit; Linux/macOS remain future work.
- SQLite and filesystem evidence are separate systems and cannot share a transaction. Revision 2 specifies WAL/`synchronous=FULL` settings, authoritative-result storage recommendation (inline in SQLite plus content-addressed files), evidence flush/no-overwrite publication and checksum verification before SQLite commit, crash/failure matrix, orphan GC, missing/corrupt evidence detection, quiescent backup/restore, and the distinction between supervisor crash, power loss, and storage failure.
- Implementation gates are fixed: Gate 1 is the ledger/state machine tested independently of Forge with a fake process controller, fake worker outputs, simulated crash recovery, and persistence-boundary failure injection; Gate 2 integrates the real `forge-worker` CLI only after Gate 1 passes; API/UI stays outside the initial gate.
- Owner decisions are triaged in §10: pre-implementation decisions (§10.1), decisions that can wait for implementation evidence with retention/backup required before production use (§10.2), and architectural consequences that are not independent choices (§10.3). Recommendations remain unapproved; SQLite dependency approval remains with the owner, initial concurrency is recommended as one worker, Windows-first is the initial platform target, resource-snapshot semantics must be settled before implementation, and retention/backup before production use.

### Implemented
- Revised `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` to revision 2: guarantees/non-guarantees (§1.5), resource-snapshot contract and provenance (§2.5–2.7), Windows containment lifecycle (§5.2–5.4), durability boundary (§4.7), implementation gates (§7.4), 33-case failure-injection plan (§8), triaged owner decisions (§10), and unresolved technical questions (§10.4).
- Updated `docs/issues/M0.5.3-isolated-workers.md`, `docs/AGENT-HANDOFF.md`, and this work log with the refinement session.
- Posted new refinement summaries on issues #27 and #31; none of the earlier comments were edited or deleted.
- No changes to production code, dependencies, SQLite implementation, process controller, resource-snapshot implementation, worker CLI/protocol/schema/lifecycle/timeout, Forge source/resources, PR #35, PR #36, or `docs/DECISIONS.md`; no architecture decision marked accepted.

### Validation actually run
- Documentation-only; no Maven builds/tests, worker runs, or runtime benchmarks were run; no CI validation claimed.
- Environment: Windows 11, Python 3.15.2, Git for Windows.
- `git diff --check` -> clean.
- Local Python document validation -> pass: required Parts A–G, all 8 lifecycle states, required edge cases, and new guarantee/snapshot/Windows/durability/gate/decision terms present; both JSON example blocks parse; 33 failure-injection test rows detected; Markdown table column consistency check -> pass.
- No implementation or runtime recovery tests exist yet; Gate 1 tests require separate owner authorization.

### Remaining / next
- Owner review of revision 2 and §10.1 pre-implementation decisions (including SQLite dependency approval and resource-snapshot contract) plus §10.4 technical questions; nothing is accepted until recorded in `docs/DECISIONS.md`.
- Await explicit authorization; if authorized, begin only with Gate 1 independent ledger/state-machine tests, not the Forge supervisor or UI.
- M0.5.3 remains partial/open: 1/2/4-worker comparisons, persistence, recovery, snapshot store, process controller, and safe accounting remain unimplemented.

### Safeguards
- Documentation-only refinement; no architecture decision accepted; PR #37 remains open/unmerged.
- No PR #35/#36 edits, merges, rebases, or force-pushes; no production data or secrets touched.
- Old PR #33 `SimulateMatch` evidence remains distinct from current-worker evidence; no current-worker performance numbers claimed.

## 2026-12-31 — M0.5.3 orchestration design revision 3: feasibility completion, SQLite direction approval, snapshots/durability/Windows/Gate 1

**Agent:** Local coding agent
**Branch:** `docs/m053-orchestration-job-ledger` (PR #37 open/unmerged; documentation-only; PR #35 and PR #36 untouched)
**Tasks:** M0.5.3; GitHub #27/#31 feasibility/approval updates; `docs/DECISIONS.md` D-008
**Design commit:** `46103c28b260b98bd38e53578000d0bfb54af150` (`docs/architecture/m0.5.3-orchestration-and-job-ledger.md` revision 3 + D-008); record-link follow-up commit at branch tip (see `git log`)
**Issue comments:** #27 https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8265290883 and #31 https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8265291177 (prior comments preserved)
**Code changes:** None
**Runtime validation:** Not performed; documentation checks and prior disposable audit experiments only

### Findings
- **SQLite approval is architectural only:** `docs/DECISIONS.md` D-008 records SQLite as the owner-approved direction for the authoritative orchestration ledger and accepted-result store (jobs, attempts, lifecycle/events, immutable specs/fingerprints, accepted results, acknowledgements, provenance refs in SQLite; bounded accepted-result JSON + checksum inline; large evidence/snapshots/logs/quarantine/backups on local filesystem; database is acceptance boundary; filesystem file alone is never the sole authoritative completed result). It does not approve JDBC dependency/version/packaging, native library, runtime compatibility, backup/restore, power-loss durability, process controller, snapshot tooling, or implementation; runtime DB/evidence must be on local filesystem outside OneDrive/cloud/network. No dependency was added.
- **Resource snapshot:** existing `ResourceManifest` is presence-only, not a complete closure. Revision 3 adds `blockdata/printsheets.txt` (lazy `MakeCardEffect`/`Booster$` → `StaticData.getBoosters()`/BoosterGenerator path) and reachable blockdata, pins `cardsfolder/cardsfolder.zip` existence, pre-creates directories required by Forge constructors' `mkdirs()` calls, and keeps `no-images`/image temp state outside the snapshot. Independent copies only (no hard-links to mutable resources; local experiment showed hard-link mutation and advisory read-only attributes), deterministic normalized relative path/length/SHA-256 manifest, reject symlinks/junctions/path escapes, pre-launch verification, reference-protected retention/cleanup; read-only attributes are not a same-user security boundary. Minimal closure is roughly 31 MiB of tens of thousands of files vs ~304 MiB/56,399 files for all `forge-gui/res` at the audited revision.
- **SQLite/JDBC (A):** POM inspection found no SQLite/JNA dependency in the repository. Candidate `org.xerial:sqlite-jdbc:3.55.0.0` was inspected only: Maven metadata lastUpdated 2026-12-09; Java 8 bytecode; bundled Windows x86_64/aarch64/x86/armv7 native DLLs; optional `slf4j-api:1.7.36`; Apache-2.0 + `LICENSE.zentus`; SHA-256 `e3c658125a6faf6399baa84bb4418c739f4eab8266be9648c0c1a0df97ec2c0f`. Xerial extracts native DLLs to `org.sqlite.tmpdir`/`java.io.tmpdir`; local Java 17 smoke attempt failed before DB initialization with `UnsatisfiedLinkError ... An Application Control policy has blocked this file`. Runtime/WAL/locking/busy-timeout/backup/`VACUUM INTO` remain unproven. Normal pinned classpath is preferred over shading; version/native payload and license/notice handling must be verified and target-host Application Control/AV validated before dependency/packaging approval.
- **Windows containment (B):** Java 17 has no standard Job Object or suspended-creation API; `ProcessBuilder` starts the child running before assignment and cannot satisfy fail-closed containment. A JNA or native-helper mechanism is required. Candidate `net.java.dev.jna:jna:5.19.1` inspected only: Java 8 bytecode, no POM deps, LGPL-2.1-or-later/Apache-2.0, bundled `win32-x86`, `win32-x86-64`, `win32-aarch64` `jnidispatch.dll`, SHA-256 `4fb141dd8ef6b0585ffcee4a4bc49602fbc6312fa977e2c488794ea3e6aafecae`; runtime extraction/Application Control risk applies similarly. Required lifecycle remains fail-closed: Job Object with `KILL_ON_JOB_CLOSE`/no breakaway, suspended create, assign/membership verify before `ResumeThread`, durable identity/assignment proof, PID + creation time, asynchronous tree termination/reaping/zero-process verification, handle cleanup, supervisor-crash kill-on-close/restart reconciliation, nested-job handling, no PID-only/`taskkill` fallback, containment not a security sandbox.
- **Result durability:** worker `--output` is non-atomic/truncating staging only. Supervisor reaps, durably captures exit/output in SQLite (bounded raw bytes + SHA-256), validates strictly, publishes/verifies immutable filesystem evidence, then commits accepted result (JSON + checksum inline) and state transition in one SQLite transaction. Windows Java 17 experiments: `Files.move(..., ATOMIC_MOVE)` overwrote an existing target (not no-replace); `Files.createLink` failed on existing target (no-overwrite creation semantics); `FileChannel.force(true)` succeeded; directory channel open failed `AccessDeniedException`. Proposed WAL + `synchronous=FULL` subject to actual testing; online backup/`VACUUM INTO` or safe quiescent equivalent, never naive live copy; distinguish supervisor/worker process crash, OS crash/power loss, and storage failure/corruption. No power-loss/backup/restore/runtime compatibility proof claimed.
- **Gate 1:** standalone Forge-free G1-A domain/state machine/validator with fakes and no driver dependency; G1-B SQLite/filesystem adapters only after separate driver approval; concrete matrix groups (identity, lifecycle, attempts, validation, capture/acceptance, acknowledgement, recovery/fencing, persistence failure injection, fake snapshot fixtures, observability) and explicit proof limits. Gate 2 real worker/Windows/snapshot integration only after Gate 1. Initial concurrency remains one. Owner decisions D1–D13 remain unapproved (except SQLite direction AD-1/D-008); D12/D13 added for capture/inline-bound/durability and backup/restore.

### Implemented
- Revised `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` to revision 3 (audit evidence basis/limits, worker contract reconciliation, snapshot closure/construction/lifecycle, result capture/acceptance + durability boundary, SQLite/JDBC investigation §4.8, Windows mechanism assessment §5.2.1, Gate 1 standalone test matrix/proof limits/implementation sequence, 39-row failure plan, owner decision status D1–D13, updated references).
- Added `docs/DECISIONS.md` D-008 with SQLite approval scope/non-implications.
- Updated `docs/issues/M0.5.3-isolated-workers.md`, this work log, and `docs/AGENT-HANDOFF.md`; posted revision 3 comments on #27/#31.
- Documentation-only: no production code, POM/dependency, supervisor/ledger/process-controller/snapshot implementation, worker CLI/JSON schema/lifecycle/timeout, Forge source/resource, PR #35, or PR #36 changes.

### Validation actually run
- Documentation-only: no Maven builds/tests, no worker/game runs, no Gate 1/Gate 2 tests, no runtime SQLite/WAL/backup/restore/power-loss tests, no Windows Job Object tests, no CI validation claimed.
- Environment: Windows 11 amd64, BellSoft Liberica OpenJDK 17.0.21.1, Python 3.15.2, Git for Windows.
- `git diff --check` -> clean (autocrlf LF/CRLF warning only).
- Local Python documentation validation -> pass: required sections/terms present (SQLite approval scope/limits, snapshot closure `printsheets.txt`/`cardsfolder.zip`/`mkdirs()`/independent copies/attributes, SQLite/JNA candidate findings, result capture/inline/durability, Gate 1 groups/proof limits, remaining decisions, 39 failure rows); both JSON example blocks parse; Markdown table column consistency pass. No source/dependency/worker changes confirmed via `git diff --name-only`/POM grep.
- Prior disposable experiments remain as recorded (hard-link, Windows `ATOMIC_MOVE`/`Files.createLink`/`FileChannel.force`, Xerial smoke blocked by Application Control, JNA/SQLite artifact inspection); they are not Gate 1/2 validation.

### Remaining / next
- Owner review of revision 3 and explicit decisions on D1–D13/E1–E7 (notably driver/packaging, containment mechanism, snapshot contract/closure, result capture/inline size/durability policy, backup/restore). Only SQLite architectural direction approved; no implementation authorized.
- After separate explicit authorization: Gate 1-A fakes/state-machine/validator, then Gate 1-B SQLite/filesystem adapters with approved pinned driver on target Windows; Gate 2 only after Gate 1 exit criteria pass.
- M0.5.3 remains partial/open: no 1/2/4-worker comparison, persistence, snapshot store, process controller, recovery, or no-loss/no-duplicate implementation/proof.

### Safeguards
- Documentation-only; no dependencies/POMs/code/worker protocol/Forge resources changed; PR #35 and PR #36 untouched; PR #37 remains open/unmerged.
- No merge, rebase, force-push, or history rewrite; prior work-log/audit evidence and issue comments preserved; no secrets/credentials recorded.
- SQLite approval not treated as dependency/packaging/Gate 1 implementation authorization; documentation checks not presented as runtime/backup/containment validation.
