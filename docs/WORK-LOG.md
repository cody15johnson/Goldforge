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

## 2026-12-31 - Product/governance documentation and clean upstream reference

**Agent:** OpenCode local agent
**Branch updated:** `docs/governance-and-forge-upstream` (from `origin/develop` `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`)
**Implementation commit:** `91797ae1d269885e9d14143f0b12a6a863eecd56` (documentation/governance only; follow-up documentation update on same branch)
**PR:** #40 to `develop` (open, unmerged)
**Code changes:** None (documentation only)
**Runtime validation:** Not performed (not applicable to documentation/governance scope)

### Findings
- Local and remote `main` do not exist; the repository default branch is `master`, which includes Goldforge documentation commits and is not a clean upstream mirror.
- `upstream` remote is `https://github.com/Card-Forge/forge.git`; verified upstream default `master` at `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` (tree `e03e7057005d795aad0c5d1faebd7d5c16c61df1`) and latest release `forge-2.0.16` (commit `583714b8bfbd9cb04f8bc39ad95861190caf7691`). The previous local tracking ref for `upstream/master` was stale.
- `origin/develop` and upstream share base `5429141cb5913e434b19b03bf34c7562fa1b11fc`; at audit `origin/develop` was 25 commits ahead and upstream had 66 commits not in Goldforge.
- No branch protections or rulesets were configured; default workflow token permission was read; Actions enabled. Existing upstream workflows are present; no upstream-sync workflow existed.
- Existing open PRs #3, #6, #7, #8, #33, #34, #35, #36, #37 were unmerged; #36 targets `m05/worker-two-four-player`, others target `develop`. No PR bases were changed.
- Native GitHub Issues are enabled (28 open issues covering product epics, M0.5 follow-ups, research/design, foundation extraction, orchestration, upstream sync/risk). Most map cleanly to the proposed roadmap; some M0.5 task specs lack dedicated native issues, and no dedicated governance-transition issue existed.

### Implemented
- Created `forge-upstream` as a new local branch at exact upstream `master` commit `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` and pushed new remote branch `origin/forge-upstream`; verified exact commit/tree match, empty diff against `upstream/master`, and no Goldforge-specific files. Local `forge-upstream` tracks `origin/forge-upstream`.
- Added/updated governance docs on `docs/governance-and-forge-upstream`: `docs/PRODUCT-VISION.md` (new authoritative vision), `docs/PROJECT-VISION.md` (compatibility pointer), `docs/ROADMAP.md` (six proposed milestones, accurate M0.5 status, monthly upstream sync maintenance), `docs/FEATURE-CATALOG.md`, `docs/SCOPE.md`, `docs/DECISIONS.md` (D-001–D-007 preserved; D-008 copied architectural SQLite direction; D-009/D-010 governance/sync), `docs/REPOSITORY-GOVERNANCE.md` (branch model, sync record/procedure, automation evaluation, deviation register, issue/PR reconciliation), and `docs/AGENT-HANDOFF.md` (compact agent-governance rules, read-first list, tracking-state correction).
- Evaluated GitHub Actions upstream sync: not enabled because repository has read-only default token, no branch protections/rulesets, unresolved default branch (`master` vs `main`), and no live-testable safe configuration. Manual monthly sync procedure documented; automation safeguards and required follow-ups documented and tracked in proposal issue #41.
- Reconciled existing missing-issue/tracking gaps in `docs/REPOSITORY-GOVERNANCE.md` section 8; posted governance-link comments to existing issues #1, #2, #4, #21, #25, #29, #32; created proposal issue #41 for owner decisions on default-branch/protection/automation/tracking transition. No historical issues closed/deleted; no duplicate M0.5 issues created.

### Validation (actually performed)
- `git rev-parse 'forge-upstream^{commit}' 'forge-upstream^{tree}' 'upstream/master^{commit}' 'upstream/master^{tree}' 'origin/forge-upstream'`: commit/tree equality at `e13175b6b7e...` / `e03e7057005...`.
- `git diff --stat upstream/master forge-upstream`: empty.
- `git ls-remote origin refs/heads/forge-upstream`: matches verified upstream SHA.
- Markdown relative-link check across changed docs: no broken local links (verified at first commit; re-run before opening PR). No `\ufffd` replacement characters.
- `git diff --check`: clean.
- Branch/base audit via GitHub API/`git`: default `master`, no `main`, no protections/rulesets, open PR bases unchanged after governance work.
- No Maven build/headless/runtime/automation live test run; no application, worker, M0.5.3, schema, dependency, workflow, or production code changes.

### Remaining / next
- Owner review and approval of PR #40; do not merge without approval.
- Owner decisions tracked in proposal issue #41 (default branch/`main` transition, branch protections/rulesets, sync automation, native tracking gaps).
- Continue M0.5 work on existing branches/PRs; do not treat governance docs as implementation authorization.
- Run first monthly upstream sync check per `docs/REPOSITORY-GOVERNANCE.md` and record in the sync table/issue #29.


## 2026-12-31 — Owner decision: production, testing, and reference branches

**Decision:** The owner confirmed that `master` should remain the Goldforge production/release branch and GitHub default; `develop` is the testing/integration branch; and `forge-upstream` remains the clean upstream reference mirror. No `main` branch creation or migration is planned.

**Documentation updated:** `docs/REPOSITORY-GOVERNANCE.md`, `docs/ROADMAP.md`, `docs/DECISIONS.md` (D-011), and `docs/AGENT-HANDOFF.md`. Proposal issue #41 is being narrowed to the remaining questions of branch protections/rulesets, upstream-sync automation, and native tracking gaps.

**Boundaries:** No branches, default-branch settings, protections, workflows, PR bases, tags, or release state were changed. No PR was merged and no production release was authorized. Existing PR #40 remains open for review.


## 2026-12-31 — PR #37 merged; PR #40 documentation reconciliation

**Agent:** ChatGPT
**Integration branch:** `develop`
**PR #37:** merged by owner approval; merge commit `b192d01260bc03c52894bef0c9cbd2dfea0b9142`.
**PR #40:** remains open/unmerged; branch `docs/governance-and-forge-upstream`.

### Findings
- PR #37 revision 3 was merged into `develop`; its design and D-008 are now integrated documentation. SQLite approval remains architectural direction only, not dependency, packaging, Gate 1, or runtime implementation authorization.
- PR #40 had diverged from the updated `develop` because both PRs changed `docs/DECISIONS.md`, `docs/AGENT-HANDOFF.md`, `docs/WORK-LOG.md`, and `docs/issues/M0.5.3-isolated-workers.md`.
- The PR #40 branch contained stale statements that PR #37 was still open and that the SQLite decision was copied from an unmerged PR. Those were corrected; the M0.5.3 task record now retains the merged revision 3 evidence/history from `develop`.

### Reconciliation
- Brought the current `develop` history into the PR #40 branch with a merge commit, preserving PR #40's existing history and the #37 merge parent.
- Preserved the PR #40 product vision, roadmap, feature catalog, scope, repository governance, and project-vision compatibility pointer.
- Preserved D-008 from merged `develop` and PR #40's approved D-009/D-010/D-011 governance decisions.
- Updated roadmap/catalog status to reflect PR #37 merged and removed the obsolete proposal to migrate to `main`; the approved branch model remains `master` / `develop` / `forge-upstream`.
- Updated the current handoff and work log; appended a current-state note to repository governance while retaining its earlier audit snapshot as history.
- Updated the M0.5.3 issue record's current status; retained the detailed revision 3 findings and prior revision history.

### Validation and limits
- GitHub PR/branch metadata was refreshed before reconciliation. PR #33, #34, #35, #36 remain open/unmerged; PR #37 is merged; PR #40 remains open/unmerged.
- This is documentation-only. No Maven build, runtime simulation, worker test, Gate 1/Gate 2 test, SQLite runtime test, or Windows containment test was run.
- No PR #40 merge, production promotion, branch protection change, workflow/automation change, force-push, or history rewrite was performed.

## 2026-12-31 — PR #37 merged; PR #40 documentation reconciliation

**Agent:** ChatGPT
**Integration branch:** `develop`
**PR #37:** merged by owner approval; merge commit `b192d01260bc03c52894bef0c9cbd2dfea0b9142`.
**PR #40:** remains open/unmerged; branch `docs/governance-and-forge-upstream`, reconciled head `cc4ccb5efdedd69b017f6eba025acf0fd4c4363d`.

### Findings and reconciliation
- PR #37 revision 3 was merged into `develop`; its design and D-008 are now integrated documentation. SQLite approval remains architectural direction only, not dependency, packaging, Gate 1, or runtime implementation authorization.
- PR #40 had diverged from updated `develop` because both PRs changed `docs/DECISIONS.md`, `docs/AGENT-HANDOFF.md`, `docs/WORK-LOG.md`, and `docs/issues/M0.5.3-isolated-workers.md`.
- Merged the current `develop` history into the PR #40 branch with a two-parent merge commit, preserving the existing PR branch history and the #37 merge parent.
- Preserved PR #40 product vision, roadmap, feature catalog, scope, repository governance, project-vision compatibility pointer, and D-009/D-010/D-011. Preserved D-008 from merged `develop`.
- Updated current roadmap/catalog/handoff/task status to show PR #37 merged, removed the obsolete proposed `main` migration, and retained `master` / `develop` / `forge-upstream` branch roles.
- Repository governance retains its original audit snapshot and adds a dated current-state note. Historical work-log and M0.5.3 revision-3 evidence from both branches is retained.

### Validation and limits
- GitHub metadata confirms PR #33, #34, #35, #36 remain open/unmerged; PR #37 is merged; PR #40 remains open/unmerged.
- Branch comparison after reconciliation: `docs/governance-and-forge-upstream` is 15 commits ahead of `develop`, 0 behind; the merge base is the current `develop` SHA.
- Documentation-only. No Maven build, runtime simulation, worker test, Gate 1/Gate 2 test, SQLite runtime test, or Windows containment test was run.
- No PR #40 merge, production promotion, branch protection change, workflow/automation change, force-push, or history rewrite was performed.


## 2026-12-31 — PR #40 final documentation reconciliation review

**Agent:** ChatGPT  
**PR:** #40, branch `docs/governance-and-forge-upstream` → `develop`  
**Task type:** Documentation reconciliation/review only

### Owner direction
- The owner confirmed that ChatGPT project guidelines already live in the ChatGPT Project instructions; a duplicate repository file is unnecessary.
- The owner accepted the remaining PR #40 reconciliation recommendations: canonical root-level documentation, desktop-first preference clarification, and current-state/history corrections.

### Changes in this review
- Restored the strongly preferred polished desktop experience as the preferred initial product experience; final UI technology, runtime boundary, installer, and updater remain unresolved. Browser deployment remains exploratory.
- Clarified that M0.5 source/dependency/resource audit work is not equivalent to completing the combined #26/#32 review or approving the foundation boundary.
- Updated repository governance to identify PR #40 as reconciled and PR #38 as superseded, and to explain that no duplicate ChatGPT guidelines or parallel `docs/product/` document set is required.
- Updated the agent handoff to warn against merging PR #38 independently.

### Validation and limits
- Final reviewed head after the documentation edits: `a1d44456f2fc0a113661e7b232fcdde58f2b1889` (subsequent work-log/governance status-only follow-up commits may advance this head). Branch comparison at that head was 22 commits ahead / 0 behind `develop`. PR #38 was closed unmerged as superseded. Four Java checks for the final documentation head were still running when last queried; recheck the newest head before merge.
- Documentation-only. No source code, build files, dependencies, runtime behavior, branches/default settings/protections, workflows, releases, or production state changed.
- PR #38 was closed unmerged as superseded. PR #40 was not merged and remains subject to owner approval.


## 2027-01-01 - Combined #26/#32 foundation and Forge integration audit

**Agent:** OpenCode local agent
**Task(s):** Combined M0.5 research/design audit for issues #26 and #32 (no application/worker/Forge code changes)
**Branch / commit inspected:** `develop` at `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6` (working tree clean at start; ahead/behind state `develop...origin/develop` showed no divergence)
**Reference mirror:** `origin/forge-upstream` at `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` (`master` local at `2a9c0fb37947faab8b6733be16a1e34e1621b4fd`)
**Files changed (documentation only):**
- `docs/M0.5-FOUNDATION-AUDIT.md` (new combined report)
- `docs/WORK-LOG.md` (this entry)
- `docs/AGENT-HANDOFF.md` (current checkpoint and stale PR #40 current-state correction)

### Findings and delivered report

- Created `docs/M0.5-FOUNDATION-AUDIT.md` as the single durable synthesis of #26 and #32, readable without the issue threads. It includes: executive findings/overall assessment; a nine-area capability matrix (rules/game execution; card DB/identity/editions/scripts/tokens/format legality; deck loading/serialization/validation/Commander; AI controllers/profiles/role data/multi-seat; headless bootstrap/resource loading/runtime init; events/logs/telemetry/diagnostics/decision traces; determinism/RNG/IDs/seeds/repeatability; tests/fixtures/regression/rules invariants; desktop UI/local human-vs-AI/reusable presentation); eight separate upstream-conflict areas (bootstrap/static init; resource manifests/loading; AI configuration/controller construction; deck loading/validation; game lifecycle/event/telemetry access; build files/module dependencies; GUI dependencies/desktop packaging; card data/scripts/formats/artwork metadata update channels); eight ranked unresolved assumptions; a minimum foundation boundary explicitly labeled **PROVISIONAL — NOT APPROVED**; smallest next proof tasks tied to #27/#28 with allowed/prohibited changes and explicit non-claims; decision register separating accepted decisions from pending M0.5.3 decisions and provisional proposals; and conclusion on evidence sufficiency/blocking proofs.
- Evidence basis clearly labeled: **Inspected** (source/docs/live metadata read this session), **Reported** (historical issue/PR build/test results, not rerun), **Experimentally verified (prior, reported)** (prior disposable experiments with recorded command/environment, not this session), and **Inferred**. Prior commands, test scopes, environment (Windows 11 amd64, LibericaJDK 17.0.21.1, Maven 3.9.16 offline, Python 3.15.2), and limitations are cited; no current-session Maven/Java/harness/runtime/CI/SQLite/containment tests were run.
- Live GitHub metadata verified: PR #33 (`c90d9917ae9d0f9b421c706b4b52105c4933d63d`), #34 (`0b98c450fbbe997e4239815e0e654fcbee719a77`), #35 (`cc27cc173afb19b00f3307448b288c58a794896e`), and #36 (`26f75ad20edc31f00e8f966fb7d90d45174c7b6c`, live base `m05/worker-two-four-player`) remain open/unmerged; #37 merged at `b192d01260bc03c52894bef0c9cbd2dfea0b9142`; #40 merged at `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6`. #36 is stacked on #35; the #27 comment saying its base was `develop` is noted as a reporting discrepancy. #26/#27/#28/#32/#41 remain open; #28 has only the initial dependency-audit hypothesis comment.
- Worker branch source was inspected read-only via `git show origin/fix/m05-nonstacking-keyword-normalization:...`, not checked out. No Forge/worker/protocol/POM/resource/runtime files were modified.
- Key unresolved findings: headless resource closure/content validation is unproven (presence-only manifest; `blockdata/printsheets.txt` absent from worker manifest; malformed/optional resource behavior documented from prior audit); Forge process-global static state, static IDs, RNG and caches require fresh-JVM isolation; `HeadlessBootstrap` duplicates a subset of `FModel` initialization with future upstream drift risk; additive event/telemetry/AI-decision-trace seams are unproven; #28 local human-vs-AI remains a separate GUI-coupled capability with no implementation proof; worker proof covers only narrow fresh-JVM 2/4-seat Commander AI-vs-AI; upstream sync manageability for the worker has not been rehearsed. No evidence supports broad extraction/rewrite or `forge-gui` removal. The report's proposed proofs (P27-1/P27-2/P27-3/P28-1/then P28-2) and proposals A-01–A-08 are provisional and not authorized.

### Canonical-document conflict flagged

- `docs/AGENT-HANDOFF.md` current-state wording previously said PR #40 remained open/unmerged and that final review/merge was pending; live GitHub confirms PR #40 merged at `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6`. Current-state handoff text was corrected; historical work-log entries are preserved.
- `docs/REPOSITORY-GOVERNANCE.md` still contains a stale "Current checkpoint after PR #37 merge and PR #40 reconciliation" statement saying PR #40 remains open/unmerged, while its dated "Open PRs at audit" snapshot is historical. This file was not edited because the task's allowed documentation updates were limited to the report/work log/handoff; correction is proposed as a separate documentation follow-up (completed in the same-day P27-1 documentation follow-up entry below).
- `docs/MILESTONE-0.5-STATUS.md` "Source audit complete; runtime proof pending" wording should not be read as #26/#32 boundary approval; owner disposition remains open.
- `docs/DECISIONS.md` D-001–D-011 remain at their stated approved scope; no audit proposal or M0.5.3 D1–D13/E1–E7 pending owner decision was promoted to approved.

### Commands run and results (current session)

Environment: Windows 11 amd64, PowerShell, Git for Windows, Python 3.15.2, GitHub CLI. Source/doc/metadata inspection only; **no Maven/Java/game/worker/CI execution**.

- `git status --short --branch`; `git rev-parse HEAD`, `git rev-parse master`, `git rev-parse origin/forge-upstream`; `git log -1 --oneline` — confirmed `develop` clean at `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6` at start; mirror/master SHAs recorded above.
- `gh api repos/cody15johnson/Goldforge/issues/<n>` and `/comments`; `gh api repos/cody15johnson/Goldforge/issues/comments/<id>`; `gh api repos/cody15johnson/Goldforge/pulls/<n>` — inspected issue/PR live state and cited comments (no writes).
- `git show origin/fix/m05-nonstacking-keyword-normalization:<path>` and resource inventory/search commands over `forge-core`, `forge-game`, `forge-ai`, `forge-gui`, `forge-gui-desktop`, `forge-gui/res`, root and module POMs — source/metadata inspection only.
- Python read-only report check over `docs/M0.5-FOUNDATION-AUDIT.md`: 735 lines; 0 replacement characters; 11 total links (all external, 0 local/broken); bad-domain check false; 0 inconsistent table blocks; all eight required section headings present.
- `git diff --check` — passed with no output after removing trailing spaces introduced in the handoff update.
- `git status --short --branch` after edits — only `docs/M0.5-FOUNDATION-AUDIT.md` (untracked/new), `docs/AGENT-HANDOFF.md` (modified), and `docs/WORK-LOG.md` (modified) expected; no code/resource/POM changes.

### Remaining work and next actions

- Owner review of `docs/M0.5-FOUNDATION-AUDIT.md` and disposition of proposals A-01–A-08 and unresolved M0.5.3 decisions; no boundary is frozen.
- If separately authorized, run at most the smallest next proof first: P27-1 (resource/bootstrap closure/content regression) or P28-1 (read-only local-play dependency map). P27-2, P27-3, and P28-2 remain conditional/not authorized.
- Separate documentation follow-up should correct the stale PR #40 current-state wording in `docs/REPOSITORY-GOVERNANCE.md` without rewriting historical records.
- No issue/PR was created, closed, retargeted, merged, or commented on; no branch/workflow/protection/release changes were made. At the time this entry was first written, no commit or PR had been created for this report. Subsequently, as separately authorized, the audit was committed and pushed to `develop` as commit `2b244dd8f8b6cc809436af050f759cde8e069754` (`docs: add combined M0.5 foundation audit`); `develop` and `origin/develop` aligned at that commit and no PR was opened for it.

## 2027-01-01 - P27-1 follow-up: canonical-doc corrections and resource/bootstrap closure design

**Agent:** OpenCode local agent
**Task(s):** Combined #26/#32 audit follow-up: Part A canonical-document corrections and gate categories; Part B P27-1 resource/bootstrap closure, validation, bootstrap differential, and failure-classification research/design (documentation/research only)
**Branch / starting commit:** `docs/m05-p27-1-resource-bootstrap`, created from `develop` at `2b244dd8f8b6cc809436af050f759cde8e069754` (the audit commit; documentation branch; no PR opened)
**Files changed (documentation/research only):**
- `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md` (new P27-1 research/design report)
- `docs/M0.5-FOUNDATION-AUDIT.md` (gate categories, PR #40/governance follow-up wording, typo fix, link to P27-1 report, appendix/validation history)
- `docs/REPOSITORY-GOVERNANCE.md` (stale PR #40 current checkpoint corrected; dated historical snapshot preserved)
- `docs/AGENT-HANDOFF.md` (current state and checkpoint updated)
- `docs/WORK-LOG.md` (audit no-commit state clarified; this entry appended)

### Findings and delivered work

- **Part A corrections:** Clarified that the combined-audit entry originally had no commit/PR, and that the audit was subsequently committed and pushed to `develop` at `2b244dd8f8b6cc809436af050f759cde8e069754` with no PR. Corrected `docs/REPOSITORY-GOVERNANCE.md` to record PR #40 merged at `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6` (head `0ff3b11c817477d1b0d19e1b6beaf8876c42a9cf`) while preserving the dated audit snapshot. Aligned handoff/audit wording, fixed the `single-game result` typo, and revalidated all PR/branch references read-only. No issue or decision status changed.
- **Gate categories clarified (proposed, not approved):** Foundation blockers = resource closure/validation, supported Commander workflow, and fresh-JVM isolation/repeatability contract. Capability investigations = event telemetry/AI decision tracing, and local human-vs-AI dependency/presentation. Operational/integration gates = upstream synchronization rehearsal, and M0.5.3 implementation/dependency/containment decisions. Auditors/agents must not imply every capability or operational gate must complete before a narrow headless foundation.
- **Part B report delivered:** `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md` includes labeled evidence basis, executive findings, resource closure matrix, validation matrix, bootstrap differential (`HeadlessBootstrap` vs `FModel.initialize`/`loadDynamicGamedata`), failure-classification proposal, unresolved assumptions/risks, smallest recommended future proof sequence, explicit separate closure and validation acceptance criteria, evidence references, and freeze-sufficiency conclusion. It is linked from `docs/M0.5-FOUNDATION-AUDIT.md`.
- **Closure conclusion:** not proven. Current worker manifest covers required/optional presence but leaves reachable reads outside it, including `blockdata/printsheets.txt`/Booster paths, conditional `cardsfolder/cardsfolder.zip`, lazy `blockdata/starters.txt`/`boosters-special.txt`, and embedded edition print-sheet data; optional/tag policy is unresolved.
- **Validation conclusion:** not complete. `ResourceManifest` is presence/structure-only; prior-reported fixtures show empty/readme-only cardsfolder misclassified as user input (`deck-unknown-card`), readme-only tokenscripts failing mid-game as execution failure, empty `en-US.properties` producing `INVALID PROPERTY` lines, unknown-only `TypeLists.txt` shrinking types, malformed editions raising raw exceptions, and missing optional AI lists/printtags altering counts/tags without bootstrap failure. These prior tests were not rerun in this session.
- **Bootstrap differential / failure classification / future proof:** report records shared init, intentionally omitted desktop init, unproven necessities, and upstream drift points; does not recommend extraction/rewrite without evidence. It proposes five failure classes with detection stages/diagnostics (not implemented) and a future proof sequence beginning with owner closure/validation policy decisions and test-only baseline revalidation. No freeze recommendation; evidence is not sufficient to freeze the resource/bootstrap portion of the provisional boundary.
- **PR/branch revalidation (read-only `gh api` this session):** PR #33 (`c90d9917ae9d0f9b421c706b4b52105c4933d63d`), #34 (`0b98c450fbbe997e4239815e0e654fcbee719a77`), #35 (`cc27cc173afb19b00f3307448b288c58a794896e`), and #36 (`26f75ad20edc31f00e8f966fb7d90d45174c7b6c`, base `m05/worker-two-four-player`) remain open/unmerged; #37 merged at `b192d01260bc03c52894bef0c9cbd2dfea0b9142`; #40 merged at `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6`; issues #26/#27/#28/#32/#41 remain open. #35/#36 are not on `develop`; `forge-upstream` was not changed. No issue/PR writes were made.

### Commands run and results (current session)

Environment: Windows 11 amd64, PowerShell, Git for Windows, Python 3.15.2, GitHub CLI (read-only). **No Maven/Java/worker/game/harness/CI/SQLite/containment/browser execution** was performed; all runtime/test behavior above is prior-reported, inspected, or inferred as labeled.

- `git branch --show-current` / `git rev-parse HEAD` / `git rev-parse develop` / `git rev-parse origin/develop` — branch `docs/m05-p27-1-resource-bootstrap`; all three commit SHAs `2b244dd8f8b6cc809436af050f759cde8e069754`.
- `gh api repos/cody15johnson/Goldforge/pulls/<n> --jq ...` for #33, #34, #35, #36, #37, #40 and `gh api repos/cody15johnson/Goldforge/issues/<n> --jq ...` for #26, #27, #28, #32, #41 — read-only metadata confirmed states/heads/bases/merges recorded above.
- `git show 26f75ad20edc31f00e8f966fb7d90d45174c7b6c:...` and `rg`/read-only inspection of worker and Forge source/resources — source evidence for matrices; no files modified.
- `git diff --check` — exit 0; only working-copy LF/CRLF warning for `docs/M0.5-FOUNDATION-AUDIT.md`, no whitespace errors.
- Read-only Python Markdown validation over the four modified docs plus new P27-1 doc — `files=5 errors=0` (0 replacement characters, 0 broken relative links, 0 inconsistent Markdown table blocks); new P27-1 doc has 0 trailing-whitespace lines; required P27-1 sections present; original audit typo absent.
- `git status --short --branch` — only the four modified docs and one untracked new doc under `docs/architecture/`; no source/resource/POM changes.

### Remaining work and limitations

- Owner review of the P27-1 report, audit/gate wording, and closure/validation policy; no foundation boundary is frozen.
- If separately authorized, follow the P27-1 smallest future proof sequence (policy decisions first, then test-only fresh-JVM baseline revalidation, then any narrow worker-only validation proof). No implementation or snapshot/supervisor work is authorized.
- Unresolved: `printsheets.txt`/Booster path scope, `cardsfolder.zip` pinning, lazy blockdata, optional list/tag/setlookup policy, validation ownership, partial-state/fresh-JVM constraint, and multi-seed optional-degradation sensitivity.
- No current-session runtime proof; no PR created for this branch; no implementation/resource/dependency changes; no issue/decision statuses changed; provisional boundary not promoted. Branch sync was separately requested by the owner after the P27-1 research session.

## 2027-01-01 - P27-1 follow-up: resource policy proposal (documentation/research only)

**Agent:** OpenCode local agent
**Task(s):** P27-1 resource policy proposal resolving classifications, missing/empty/malformed/partially-populated handling, alternate/archive and lazy resource policy, optional-data behavioral effects, validation ownership, failure stage/cause diagnostics, and acceptance criteria for a later test-only closure proof.
**Branch / starting commit:** `docs/m05-resource-policy-proposal`, created from `docs/m05-p27-1-resource-bootstrap` at `8556d0c84c774596823eb43846ff4461415b86fb` (the P27-1 report commit; `develop`/`origin/develop` at `2b244dd8f8b6cc809436af050f759cde8e069754`). Documentation-only commit on this branch; **not pushed and no PR opened** per owner instruction.
**Files changed (documentation only):**
- `docs/architecture/m0.5-resource-policy-proposal.md` (new proposal document; not approved policy)
- `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md` (follow-up link added; historical findings preserved)
- `docs/M0.5-FOUNDATION-AUDIT.md` (follow-up link added; provisional boundary status unchanged)
- `docs/AGENT-HANDOFF.md` (current state, read-first link, and latest checkpoint)
- `docs/WORK-LOG.md` (this entry)

### Findings and delivered proposal

- **Deliverable:** `docs/architecture/m0.5-resource-policy-proposal.md` contains evidence labels (Inspected / Reported / Tested (prior, reported) / Inferred / Proposed), scope and Commander-vs-general-Forge separation, a resource classification matrix covering every P27-1 resource row plus other-formats and other-lists anchors, missing/empty/malformed/partially-populated handling matrix, alternatives/trade-offs for disputed classifications, silent-degradation policy, layered validation responsibility model, failure stage-versus-cause model with five cause classes, unresolved owner choices RP-1 through RP-11, test-only closure-proof acceptance criteria, and risks/upstream-maintenance implications.
- **Proposed (not approved) classifications/positions:** required card/token/edition/Commander/type/keyword/localization/profile resources fail closed on missing/empty/malformed/partial content; `cardsfolder/cardsfolder.zip` proposed directory-only with pinned absence (alternative allow/hash exact archive); `blockdata/printsheets.txt` proposed required for the supported gameplay path if Booster effects remain reachable (alternative explicit supported-scope exclusion with enforcement); `starters.txt`/`boosters-special.txt` proposed out of narrow scope; optional AI lists proposed required for normal AI path or explicit structured degraded mode; `printtags.txt`/`setlookup` have no current worker gameplay effect found on inspected source and are proposed optional metadata with reporting. In the worker, `commander-bracket-combos.txt` is AI pair data; desktop `CommanderBracketCalculator` bracket lists are not on the worker classpath.
- **Validation/failure proposal:** snapshot publisher owns closure membership/pins/hashes; supervisor pre-launch integrity/policy checks and result provenance; worker owns Forge-loader semantic/content validation and structured diagnostics; result acceptance enforces policy. Failure diagnostics separate observed `stage` from five cause classes (invalid input, required resource, optional degradation, worker init, game execution) plus timeout/cancel controls; existing status/exit compatibility is preserved unless separately changed.
- **Evidence basis and limitations:** inspected read-only worker PR #36 head (`26f75ad20edc31f00e8f966fb7d90d45174c7b6c`, stacked on PR #35 `cc27cc173afb19b00f3307448b288c58a794896e`) and Forge source/resources (`develop` `2b244dd8f8b6cc809436af050f759cde8e069754`; source unchanged from audited `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6`). No Forge/worker/source/POM/resource files were modified. All runtime fixture observations remain **Tested (prior, reported)** from P27-1/#27/#32; no Maven/Java/worker/game/harness/CI/SQLite/containment/browser runtime was run this session. No classification/policy is approved and closure/validation remain unproven; boundary not frozen.
- **GitHub revalidation (read-only):** PRs #33 (`c90d9917ae9d0f9b421c706b4b52105c4933d63d`), #34 (`0b98c450fbbe997e4239815e0e654fcbee719a77`), #35 (`cc27cc173afb19b00f3307448b288c58a794896e`), and #36 (`26f75ad20edc31f00e8f966fb7d90d45174c7b6c`, base `m05/worker-two-four-player`) open/unmerged; #37 merged `b192d01260bc03c52894bef0c9cbd2dfea0b9142`; #40 merged `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6`; issues #26/#27/#28/#32/#41 open. No issue/PR writes, merges, closure, or branch/protection changes.

### Commands run and results (current session)

Environment: Windows 11 amd64, PowerShell, Git for Windows, Python 3.15.2, GitHub CLI (read-only). No Maven/Java/worker/game/harness/CI/SQLite/containment/browser execution.

- `git status --short --branch`; `git rev-parse HEAD`; `git rev-parse develop`; `git log -3 --oneline --decorate` - branch `docs/m05-resource-policy-proposal`; starting HEAD `8556d0c84c774596823eb43846ff4461415b86fb`; `develop`/`origin/develop` `2b244dd8f8b6cc809436af050f759cde8e069754`.
- `git show 26f75ad20edc31f00e8f966fb7d90d45174c7b6c:<path>` and read-only `rg`/`Get-Content` inspection of worker and Forge source/resources - evidence for proposal matrices (worker `forge-worker` POM/manifest/bootstrap/result classes; Forge `CardStorageReader`, `StaticData`, `CardEdition`, `PrintSheet`, `BoosterGenerator`, `MakeCardEffect`, `SetExclusions`, `CardDb`, `PaperCard`, `ImageKeys`, `GameFormat`, `TypeLists` parsing, `Localizer`, `AiProfileUtil`, `AiCardLists`, `ComboCatalog`, AI consumers, `FModel`, `CommanderBracketCalculator`, `ForgeConstants`; resource counts).
- `git diff --stat 637ba6c7748e082bcc03b082cb0fcfc2988dc8d6..2b244dd8f8b6cc809436af050f759cde8e069754 -- forge-core forge-game forge-ai forge-gui forge-gui/res` - empty; confirmed Forge source/resources unchanged between audit and proposal baselines (docs-only commits between them).
- `gh api repos/cody15johnson/Goldforge/pulls/<n>` for #33/#34/#35/#36 and `gh api repos/cody15johnson/Goldforge/issues/<n>` for #26/#27/#28/#32/#41 - read-only metadata confirmed states as recorded above.
- `python "C:\Users\C15jo\AppData\Local\Temp\opencode\validate_goldforge_docs.py"` - read-only validation over `m0.5-resource-policy-proposal.md`, `m0.5-p27-1-resource-bootstrap-closure.md`, `M0.5-FOUNDATION-AUDIT.md`, `WORK-LOG.md`, `AGENT-HANDOFF.md`: `files=5 errors=0` (UTF-8 decode, no replacement characters, no broken relative links, consistent proposal table pipe counts, no trailing whitespace in new proposal, required sections/resources/evidence labels present). This validation script lives in the temporary directory and is not committed.
- `git diff --check` - exit 0; only expected working-copy LF/CRLF warnings for modified docs where Git would convert line endings; no whitespace errors.
- `git status --short --branch` - only the five documentation files listed above changed/untracked; no source/resource/POM/code changes.
- Commit created on `docs/m05-resource-policy-proposal` (documentation-only); no push and no PR opened.

### Remaining work and limitations

- Owner review and decisions on RP-1 through RP-11; no policy, classification, validation split, diagnostic schema, or foundation boundary is approved or frozen.
- Separately authorize any test-only closure proof satisfying Section 9 criteria; no implementation of worker validation, manifest, snapshot tooling, supervisor, or result-schema changes is authorized by this proposal.
- Prior P27-1 unresolved issues remain: `printsheets.txt`/Booster scope, `cardsfolder.zip` pinning, optional AI list semantics, lazy blockdata, metadata policy, required schemas/counts, validation ownership details, diagnostic schema, and partial-corruption strictness.
- No current-session runtime proof; no push/PR; no resource additions/removals/modifications; no dependency/build changes; no SQLite/containment/process-isolation work; no issue closure, merge, branch-protection, or release action.

## 2027-01-01 - P27-1 resource policy proposal revision (documentation/research only; awaiting owner review)

**Agent:** OpenCode local agent
**Task(s):** Revise `docs/architecture/m0.5-resource-policy-proposal.md` to resolve the eight general review findings and the detailed P27-1 resource-policy clarification findings (source-grounded RP-2/RP-3/RP-5/RP-6/RP-7/RP-8/RP-9/RP-10/RP-11 analysis, classification vocabulary, five-stage proof criteria). Documentation/research only; no policy approval, implementation, closure proof execution, or branch-state change.
**Branch / base / new commit:** `docs/m05-resource-policy-proposal`; base/starting HEAD `3c09660abcbb1aaed3ba2abd428821aec92149ed`; working tree clean at start and one worktree. New local documentation-only revision commit(s) created on top of `3c09660...` with no push, PR, merge, rebase, reset, branch deletion, or GitHub write. **Push-status correction:** the prior entry's "not pushed" statement was true when the prior proposal was first authored, but the prior proposal commit `3c09660...` was subsequently pushed at owner request and exists at `origin/docs/m05-resource-policy-proposal` (verified read-only this session via local tracking ref and `git ls-remote`; no PR associated: `gh pr list --head docs/m05-resource-policy-proposal --state all` returned `[]`). This revision commit is local only and unpushed by design.
**Files changed (documentation only):**
- `docs/architecture/m0.5-resource-policy-proposal.md` (comprehensive revision; proposal only, awaiting owner review)
- `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md` (follow-up status/link wording updated; findings preserved, closure/validation still not proven/complete)
- `docs/M0.5-FOUNDATION-AUDIT.md` (follow-up status/link wording updated; provisional boundary unchanged, not approved)
- `docs/WORK-LOG.md` (this entry)
- `docs/AGENT-HANDOFF.md` (latest checkpoint updated; revised proposal awaiting owner review)

### Findings and revised proposal content

- **Branch reconciliation corrected:** prior proposal metadata claiming the proposal had not been pushed was stale. Local HEAD/tracking branch `docs/m05-resource-policy-proposal` and `origin/docs/m05-resource-policy-proposal` both resolve to `3c09660abcbb1aaed3ba2abd428821aec92149ed`; remote `refs/heads/docs/m05-resource-policy-proposal` from `git ls-remote` matched that SHA; no PR exists for this branch; `gh pr list` returned `[]`; `8556d0c84c774596823eb43846ff4461415b86fb` is an ancestor of HEAD (`git merge-base --is-ancestor` exit 0); `develop`/`origin/develop` at `2b244dd8f8b6cc809436af050f759cde8e069754`; single worktree; clean tree at session start. No branch-state changes were made.
- **Evidence/status distinctions added:** revised proposal separates accepted research findings, proposed policy (all **Proposed**, none approved), owner-approved decisions (none of RP-1 through RP-11; RP-3 preferred direction recorded as input only), unresolved questions, and future proof requirements. Labels **Inspected**, **Reported**, **Tested (prior, reported)**, **Inferred**, and **Proposed** are preserved; no prior test result was upgraded.
- **Classification vocabulary replaced:** single-code conflation replaced by independent axes for snapshot/closure inclusion, worker bootstrap requirement, supported gameplay-path requirement, conditionality, loading timing, and validation timing. Matrix updated for every P27-1 resource plus Commander/general-Forge groups, with narrow-worker versus general-Forge distinction preserved and explicit note that snapshot inclusion does not imply bootstrap validation.
- **Localization reassessed (`en-US.properties`):** separates simulation correctness, diagnostic integrity, and result interpretability/presentation. Existing evidence (missing file caught by manifest; empty bundle completed a fixture game with 4,906 `INVALID PROPERTY` lines; malformed reported NPE; worker hardcodes `en-US` and skips card-name translation files) does not prove a gameplay dependency, exact key set, or uniform malformed behavior. If the chosen contract requires clean worker diagnostics/interpretable results, proposed minimum is Java properties/ResourceBundle parseability, non-empty usable keys, and coverage of keys actually resolved on named clean/error paths (key set derived from observations, not arbitrary line count); key list/threshold remains unresolved under RP-6, and no gameplay dependency is claimed.
- **Format tree behavior (`RP-9`):** source-grounded table now covers the 15 core filenames read at worker initialization (`GameFormat.Reader` core list), 7 Casual + 8 Sanctioned currently present, loader behavior, and missing/malformed outcomes (missing non-core silently skipped; `[format]` absent skipped; missing `type` NPE; unknown/defaulted fields tolerated; archived excluded because `includeArchived=false`). `formats/Casual/Commander.txt` is required for current Commander workflow; other core files depend on snapshot breadth; current tree 1,356 `.txt` files plus `Archived/.gitkeep` (1,341 non-core `.txt`: Block 25, Casual 2 non-core, Archived 1,314). Full-tree parity versus narrower snapshot compared; retaining a file does not make it Commander-required; loader versus product requirement separated; runtime-proof needs listed.
- **Print sheets/Booster reachability (`RP-2`):** technical code reachability (Booster Tutor `cardsfolder/b/booster_tutor.txt` `MakeCard ... Booster$` -> `MakeCardEffect` -> `StaticData.getBoosters()`/`BoosterGenerator` -> `StaticData.getPrintSheets()` -> `PrintSheet.initializePrintSheets`; storage `readAll()` eagerly parses all sections on first use), valid supported Commander gameplay reachability (Booster Tutor legal/not banned, AI mapping `SpellApiToAi`/`AlwaysPlayAi`; fixture cast not yet runtime-proven), and chosen contract dependency are separated. Refined reference scan: 279 distinct edition `fromSheet` names all resolve to edition-embedded sheets after alias translation (`MPS_AKH` via `Code2`/`aliasToEdition` to `MP2`), 0 match the 630 `printsheets.txt` sections; `boosters-special.txt` has 60 distinct refs all matching printsheets sections (special/desktop path outside narrow scope). Other `getBoosters()` callers found are `FatPack`/`BoosterBox`; `getSpecialBoosters()` only desktop `MetaSet`; no other card script uses `MakeCard ... Booster$`. Options (pinned include with fail-closed validation if Booster effects remain supported; explicit Booster-scope exclusion with enforcement; reject silent optional) and smallest targeted experiment described; no Booster/printsheet runtime fixture has ever been run (prior limitation retained).
- **AI lists and metadata (`RP-3`/`RP-5`):** all four worker-configured AI lists (`ai-card-roles.txt`, `commander-bracket-combos.txt`, `ai-commander-combos.txt`, `ai-combos.txt`) are behavior-affecting, not presentation metadata; lazy suppliers, tolerant line parsing/skip/log behavior, and inspected consumers recorded. Owner preferred direction (require all four for normal supported AI simulation, no silent equivalence for missing AI data, degraded AI mode explicitly identified/separately approved) recorded as input only; RP-3 remains unresolved. Worker `CardAiHints.setKeptForFlatMc(name -> false)` divergence from desktop `FModel` noted. `printtags.txt` is loaded unconditionally by `StaticData` but worker passes no print-exclusion predicate and no worker/game/AI gameplay consumer was found; `setlookup` feeds image/set lookup while worker uses temp `no-setlookup`/`no-images` paths (no current worker gameplay effect found); judged metadata/presentation on inspected paths, with individual optional policies, monitoring for future consumers, and no assumption that Forge-optional is safe to omit.
- **Structural invariants versus snapshot observations:** added explicit definitions and rules. Source-establishable structural invariants (required sections/fields, syntax/parseability, essential identities/relationships, required properties/keys) may become acceptance requirements only when owner-approved; snapshot observations (file/loaded-entry counts, hashes/inventory changes, optional presence/absence) support provenance/review triggers, with hash mismatch against a declared pinned snapshot an automatic integrity/policy failure and count/inventory drift a review trigger unless approved as invariant. No invented exact counts/minimums/schemas. `RP-6`/`RP-10` now describe structural, semantic, and snapshot/change validation layers; partial corruption fails closed for required resources when validity cannot be established; optional resources follow individual policies rather than a generic catch-all.
- **Worker validation responsibilities refined:** prefers actual Forge loader outcomes, loaded counts/observable state, and loader exceptions/diagnostics; supplemental checks limited to inspected cases where Forge silently accepts invalid/incomplete data, with a table explaining upstream behavior requiring each check, why loader outcome is insufficient, and how drift/parser duplication is avoided. Snapshot publisher, supervisor, worker, deck validation/game runner, and result acceptance ownership remain layered; failure stage, cause, resource identity, and degradation are separate; existing `WorkerStatus`/exit codes preserved pending separate approval, additive diagnostics proposed only, no protocol/schema implementation.
- **`starters.txt`/`boosters-special.txt` (`RP-4`):** remain proposed out of narrow closure/excluded or pinned unused subject to owner confirmation; finding is narrow-worker current source-trace reachability, not a permanent guarantee. Upstream sync must repeat reachability review; any new consumer triggers policy review/possible promotion; no modify/delete/relocate approved.
- **Five-stage future proof and RP-11 matrix:** Section 9 rewritten as five independently reportable stages: (1) clean 2P and 4P Commander baseline with inventory/hashes/provenance; (2) required-resource negatives (missing/empty/malformed/partially populated); (3) conditional/lazy paths (archive, Booster/printsheet, other lazy resources); (4) AI strict/degraded policy and result interpretation; (5) exclusion proof for out-of-scope resources. Each has preconditions, scenarios, evidence, pass/fail/unimplemented distinctions, and supported/not-supported conclusions; failure in one stage does not erase valid evidence from another. Added bounded RP-11 matrix T-01..T-12 with fixture, expected behavior, evidence, proves/does-not-prove, and fresh-JVM isolation/repeatability; explicitly excludes telemetry, AI strength, matchup quality, UI, local human play, upstream synchronization, and broader engine correctness. Nothing was executed or authorized.

### Commands run and results (current session)

Environment: Windows 11 amd64, PowerShell, Git for Windows, Python 3.15.2, GitHub CLI (read-only; prior read-only GitHub metadata retained and not re-run as writes). **No Maven/Java/worker/game/harness/CI/SQLite/containment/browser/runtime resource test execution** was performed; no fixture created/modified/deleted.

- `git status --short --branch`; `git log -1 --oneline`; `git branch -vv`; `git worktree list` — branch `docs/m05-resource-policy-proposal` at `3c09660abcbb1aaed3ba2abd428821aec92149ed` tracking `origin/docs/m05-resource-policy-proposal` same SHA; one worktree; clean start.
- `git ls-remote --heads origin docs/m05-resource-policy-proposal` — remote ref matched `3c09660abcbb1aaed3ba2abd428821aec92149ed`; `git merge-base --is-ancestor 8556d0c84c774596823eb43846ff4461415b86fb HEAD` — exit 0; prior `gh pr list --head docs/m05-resource-policy-proposal --state all --json number,state,title,headRefOid,baseRefName,url` returned `[]` (no PR).
- Read-only source/resource inspection: worker PR #36 head `26f75ad20edc31f00e8f966fb7d90d45174c7b6c` via `git show`; local `develop` Forge source and `forge-gui/res` at `2b244dd8f8b6cc809436af050f759cde8e069754`; programmatic read-only `fromSheet` cross-check (279 distinct edition refs vs 630 printsheet sections, 60 special-booster refs, alias resolution `MPS_AKH` -> `MP2`); resource/file counts and caller scans. No source/resource files modified.
- `python "C:\Users\C15jo\AppData\Local\Temp\opencode\validate_goldforge_docs.py"` — `files=5 errors=0` after fixing two pipe characters inside table cells and a trailing blank line at EOF (UTF-8 decode, no replacement characters, no broken relative links, consistent proposal table pipe counts, no trailing whitespace in proposal, required sections/resources/labels present). Validation script remains uncommitted in temp directory.
- `git diff --check` — exit 0, only expected working-copy LF/CRLF warning for modified docs.
- `git status --short --branch` / `git diff --stat` before commit — only the five documentation files above changed; no source/resource/POM/code/config changes.

### Limitations, safeguards, and remaining work

- All behavioral/runtime observations remain **Tested (prior, reported)**, **Reported**, **Inspected** (static source behavior), or **Inferred** as labeled; no current-session runtime proof. No Booster/printsheet runtime fixture has ever been run; AI-list behavior on missing/malformed data and localization simulation impact remain unproven beyond cited prior fixtures/source. `RP-1` through `RP-11` remain unresolved; RP-3 preferred direction is input only; foundation boundary remains provisional/unapproved.
- No Forge/source/resource/worker/manifest/protocol/test/POM/dependency/snapshot/validation/diagnostics/supervisor/result-schema implementation; no approval of any RP decision; no closure proof authorization/execution; no push, PR creation, merge, issue close, comment, or other GitHub/branch-state write; no interaction with PR #35/#36/#42 or other worker branches; no resource additions/removals/modifications.
- Next: owner review of revised `docs/architecture/m0.5-resource-policy-proposal.md`; decide RP-1 through RP-11 (including RP-3 preferred direction confirmation and RP-2 Booster/printsheet scope and experiment authorization); only then separately authorize a test-only closure proof per Section 9 on a named worker head/snapshot; implementation remains separately authorized later.

## 2027-01-02 — P27-1 resource-policy decisions approved; bounded proof authorized

**Agent:** ChatGPT  
**Branch:** `docs/m05-resource-policy-proposal`  
**Starting remote head:** `b9b4bdb72091ecedc3ba173797e854b532028ed9`  
**Task type:** Documentation / decision recording  
**Files updated:** Resource policy proposal, P27-1 closure report, combined foundation audit, work log, agent handoff.

### Owner decisions recorded

The owner confirmed the consolidated RP-1 through RP-11 decision register:
- RP-1 B: preserve and validate `cardsfolder/cardsfolder.zip`.
- RP-2 A: preserve Booster effects; require/validate `printsheets.txt` for supported paths.
- RP-3 A: require all four AI resource files for normal simulations; no silent normal acceptance with missing/invalid AI data and no automatic degraded-AI fallback.
- RP-4 A (clarified): preserve starters/special-booster resources in the broader ecosystem; not mandatory for initial Commander bootstrap absent a demonstrated dependency; promote when a supported path needs them.
- RP-5 A: preserve print tags/set lookup, track integrity, and apply separate optional-resource policies.
- RP-6 A: layered structural, semantic, and snapshot/change validation; counts/inventories/hashes support integrity and anomaly detection, not arbitrary thresholds; prefer Forge loaders.
- RP-7 A: layered publisher, supervisor, worker/Forge, and result-acceptance responsibilities.
- RP-8 A: structured failure stage/cause/resource/degradation diagnostics while preserving existing worker status/exit-code compatibility.
- RP-9 B: require full core-format resource parity to support future format expansion; this does not imply other formats are already implemented or tested.
- RP-10 A: fail closed for invalid required resources; optional resources follow individually defined degradation policies.
- RP-11 A: authorize the bounded five-stage/T-01..T-12 test-only resource-closure proof.

### Scope and safeguards

- This update records policy approval and proof authorization only. It does not claim that the current worker/snapshot/supervisor/result-acceptance implementation complies.
- The authorized proof is limited to controlled fresh-JVM experiments and temporary external fixtures under Section 9 of the proposal. It does not authorize production implementation, Forge shared-source/resource edits, worker protocol/schema changes, broad harness/architecture expansion, or changes outside the defined matrix.
- No resource fixture, source, worker, manifest, protocol, build, dependency, SQLite, containment, or runtime file was changed.
- No issue/PR was created, modified, closed, or merged. No pull request was opened.

### Validation and evidence

- Fetched and inspected the live branch head and all five target documents before editing.
- Applied deterministic section/marker replacements; each required source marker was checked for uniqueness.
- Documentation-only edits prepared for the five named files. No Maven, Java, worker, game, harness, or runtime resource test was run. RP-11 remains authorized but unexecuted.
- The branch update uses the previously verified head as an expected-SHA guard; if the branch moved, it must be reconciled rather than forced.

### Remaining

1. Verify the resulting documentation commit and read back all five files.
2. Prepare a separate local-agent assignment for the bounded RP-11 test-only proof, naming the exact worker head and resource snapshot before execution.
3. Review proof evidence before considering implementation or a foundation-boundary decision.
