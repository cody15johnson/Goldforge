# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes.

## Current project state

- Project: Goldforge, based on the Card-Forge/Forge repository.
- Active integration branch: `develop`.
- Current milestone: M0.5 — architecture proof-of-concept.
- Current mode: minimal two- and four-player headless Commander worker proof exists on open PR #35 (not merged to `develop`); current-worker supervision audit completed; M0.5.3 orchestration/job-ledger design is at revision 3 on `docs/m053-orchestration-job-ledger` (PR #37) for owner review. The owner approved only SQLite as the architectural direction for the authoritative ledger/accepted-result store (D-008, 2026-12-31); no dependency, packaging, process controller, snapshot tooling, or implementation is authorized. Broader M0.5 runtime proofs pending.
- Deployment direction: a polished desktop application is strongly preferred for the initial experience; browser deployment remains exploratory pending the runtime/UI-engine audit. Keep the core local-first; no browser-first or hosted-service architecture is approved.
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
- M0.5.3 orchestration/job-ledger design is on branch `docs/m053-orchestration-job-ledger` (PR #37 -> `develop`, https://github.com/cody15johnson/Goldforge/pull/37, **open/unmerged**, initial commits `6b77ee519f1`/`495e9001b7c`, revision 2 commit `8602d6b5620`, revision 3 design commit `46103c28b260b98bd38e53578000d0bfb54af150`, record-link follow-up at branch tip) at `docs/architecture/m0.5.3-orchestration-and-job-ledger.md`. **Status: revision 3 for owner review. `docs/DECISIONS.md` now contains D-008 approving SQLite as the architectural direction for the authoritative orchestration ledger and accepted-result store only.** Approval scope: jobs, attempts, lifecycle/events, immutable specs/fingerprints, accepted results, acknowledgements, provenance refs in SQLite; bounded accepted-result JSON + checksum inline; large evidence/snapshots/logs/quarantine/backups on local filesystem; DB is acceptance boundary; filesystem file alone never sole authoritative completed result; runtime DB/evidence local outside OneDrive/cloud/network. **Not approved/proven:** SQLite JDBC dependency/version/packaging/native library, runtime compatibility, backup/restore, power-loss durability, containment mechanism, snapshot tooling, or any implementation. No dependency/code/schema/worker/Forge/PR #35/#36 changes were made.
- Revision 3 incorporates the read-only audit of PR #35 at `cc27cc173afb19b00f3307448b288c58a794896e`: nine-finding reconciliation; worker contract preservation/fresh JVM/workarounds vs future changes; resource closure adding `blockdata/printsheets.txt` and reachable blockdata, pinning `cardsfolder/cardsfolder.zip`, pre-creating `mkdirs()` directories, keeping images/`no-images` temp separate, independent copies (no hard-links to mutable resources), deterministic manifest, reject symlinks/junctions/path escapes, pre-launch verification, reference-protected retention, read-only attributes not a same-user security boundary; durable attempt capture + strict validation + evidence verify + single SQLite acceptance transaction with bounded JSON/checksum inline; Windows Java 17 publication findings (`ATOMIC_MOVE` overwrites, `Files.createLink` no-overwrite, `FileChannel.force` works, directory channel access denied); WAL + proposed `synchronous=FULL` subject to testing; quiescent online backup/`VACUUM INTO` only, no naive live copy; process-crash/OS-crash/power-loss/storage-failure distinctions; SQLite/JDBC candidate `3.55.0.0` inspection (Java 8, bundled Windows natives, optional SLF4J, Apache-2.0 + zentus, runtime extraction blocked locally by Application Control before DB init); JNA `5.19.1` inspection vs native-helper assessment (`ProcessBuilder` cannot satisfy suspended Job Object launch); containment-not-security-sandbox limits; Gate 1 standalone G1-A fake/state-machine + G1-B SQLite/filesystem adapter matrix with proof limits; implementation sequence; 39-row failure matrix; owner decisions D1–D13/E1–E7 with only SQLite direction approved. Revision 3 issue summaries: #27 <https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8265290883> and #31 <https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8265291177>.
- Owner decisions and unresolved technical items are in §10 of `docs/architecture/m0.5.3-orchestration-and-job-ledger.md`: D1 SQLite/JDBC dependency/packaging, D2 JNA vs native helper, D3 retry policy, D4 `completion_unknown`, D5 snapshot contract/closure, D6 provenance, D7 job ID, D8 acknowledgement, D9 cancellation race, D10 failure mapping, D11 Windows-first/fail-closed, D12 capture/inline-bound/durability policy, D13 backup/restore, plus E1–E7. Initial concurrency remains one worker. No implementation is authorized; Gate 1 requires separate explicit approval.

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

**Date:** 2026-12-31

**Agent:** Local coding agent

**Task(s):** M0.5.3 orchestration/ledger feasibility completion and design revision 3; record owner SQLite architectural-direction approval; snapshot closure, result durability, SQLite/JNA packaging assessment, Windows containment assessment, Gate 1 standalone matrix; update #27/#31, task record, work log, handoff.

**Branch:** `docs/m053-orchestration-job-ledger` (PR #37 open/unmerged; PR #35 and PR #36 untouched)

**Commit:** design revision 3 + D-008 `46103c28b260b98bd38e53578000d0bfb54af150`; record-link/validation follow-up commit at branch tip (see `git log`); no code commits

**Working tree:** clean after final commit/push

### Findings
- **SQLite approval scope:** Owner approved SQLite as the architectural direction for the authoritative orchestration ledger and accepted-result store (`docs/DECISIONS.md` D-008, 2026-12-31): jobs, attempts, lifecycle/events, immutable specs/fingerprints, accepted results, acknowledgements, provenance refs in SQLite; bounded accepted-result JSON + checksum inline; large evidence/snapshots/logs/quarantine/backups on local filesystem; DB is acceptance boundary; filesystem file alone never sole authoritative completed result; runtime DB/evidence local outside OneDrive/cloud/network. **Not approved/proven:** JDBC dependency/version/packaging/native library, runtime compatibility, backup/restore, power-loss durability, containment mechanism, snapshot tooling, supervisor/implementation. No dependency/code/POM/worker/Forge/PR #35/#36 changes made.
- **Resource snapshots:** Existing `ResourceManifest` is presence-only, not a complete closure. Required closure adds `blockdata/printsheets.txt` (lazy `MakeCardEffect`/`Booster$` -> `StaticData.getBoosters()`/BoosterGenerator path) and reachable blockdata; pins `cardsfolder/cardsfolder.zip` presence; pre-creates directories for Forge constructor `mkdirs()` calls; keeps `no-images`/image temp state outside snapshot. Independent copies only (never hard-link to mutable Forge resources; local hard-link experiment confirmed cross-link mutation and advisory read-only attributes); deterministic normalized relative paths/byte lengths/SHA-256; reject/materialize symlinks/junctions/path escapes; verify before execution; reference-protected lifecycle/cleanup; read-only attributes are not a same-user security boundary. Minimal closure ~31 MiB of tens of thousands of files vs ~304 MiB/56,399 files for all `forge-gui/res` at audited revision.
- **SQLite/JDBC (A):** Repo POMs contain no SQLite/JNA dependency. Candidate `org.xerial:sqlite-jdbc:3.55.0.0` inspected only: Java 8 bytecode, bundled Windows x86_64/aarch64/x86/armv7 native DLLs, optional SLF4J `1.7.36`, Apache-2.0 + zentus license, SHA-256 `e3c658125a6faf6399baa84bb4418c739f4eab8266be9648c0c1a0df97ec2c0f`; runtime extraction to `org.sqlite.tmpdir`/`java.io.tmpdir`. Local Java 17 smoke attempt failed before DB init with `UnsatisfiedLinkError ... An Application Control policy has blocked this file`. Runtime/WAL/locking/busy-timeout/backup/`VACUUM INTO` unproven; normal pinned classpath preferred over shading; target-host endpoint-security/packaging validation required before approval.
- **Windows containment (B):** Java 17 lacks standard Job Object/`CREATE_SUSPENDED` APIs; `ProcessBuilder` starts child running before assignment and cannot satisfy fail-closed contract. JNA or native helper required. Candidate JNA `5.19.1` inspected only: Java 8 bytecode, no POM deps, LGPL-2.1-or-later/Apache-2.0, bundled Win32 DLLs, SHA-256 `4fb141dd8ef6b0585ffcee4a4bc49602fbc6312fa977e2c488794ea3e6aafecae`; similar extraction/App Control risk. Lifecycle: kill-on-close/no breakaway, suspended create, assign + membership verify before `ResumeThread`, durable identity/assignment proof, PID + creation-time, async tree termination/reaping/zero-process verification, handle cleanup, supervisor-crash kill-on-close/restart reconciliation, nested-job fail-closed handling, no PID-only/`taskkill` fallback; containment is not a security sandbox.
- **Result durability:** Worker `--output` is non-atomic/truncating staging only. Supervisor reaps, durably captures exit/output in SQLite (bounded raw bytes + SHA-256), strictly validates, publishes/verifies immutable filesystem evidence, then commits accepted result (inline JSON + checksum) and state transition in one SQLite transaction. Windows Java 17 tests: `Files.move(..., ATOMIC_MOVE)` overwrote existing target (not no-replace), `Files.createLink` failed on existing target (no-overwrite creation), `FileChannel.force(true)` succeeded, directory channel open failed `AccessDeniedException`. WAL + proposed `synchronous=FULL` subject to testing; online backup/`VACUUM INTO` or safe quiescent equivalent, never naive live copy; process-crash vs OS-crash/power-loss vs storage-failure guarantees distinguished.
- **Gate 1 / decisions:** Gate 1-A standalone Forge-free state machine/validator with fakes; Gate 1-B SQLite/filesystem adapters only after separate driver approval; concrete matrix groups (identity, lifecycle, attempts, validation, acceptance, acknowledgement, recovery/fencing, persistence failure injection, fake snapshots, observability) and proof limits; Gate 2 real worker/Windows/snapshot integration only after Gate 1. Initial concurrency one. Owner decisions D1-D13/E1-E7 remain unapproved except SQLite architectural direction (AD-1/D-008).

### Implemented
- Rewrote `docs/architecture/m0.5.3-orchestration-and-job-ledger.md` to revision 3: audit evidence/limits, worker contract reconciliation, snapshot closure/construction/lifecycle, result capture/acceptance + durability boundary, SQLite/JDBC investigation section 4.8, Windows mechanism assessment section 5.2.1, Gate 1 matrix/proof limits/sequence section 7.4, 39-row failure plan section 8, owner decisions D1-D13 section 10, exact revision 3 issue links.
- Added `docs/DECISIONS.md` D-008 with exact approval scope/non-implications.
- Updated `docs/issues/M0.5.3-isolated-workers.md`, `docs/WORK-LOG.md`, and this handoff; posted revision 3 updates on #27 <https://github.com/cody15johnson/Goldforge/issues/27#issuecomment-8265290883> and #31 <https://github.com/cody15johnson/Goldforge/issues/31#issuecomment-8265291177>; prior comments preserved.

### Tests run
- Documentation-only validation: **no Maven build/tests, no worker/game runs, no Gate 1/2 tests, no runtime SQLite/WAL/backup/restore/power-loss or Job Object tests, no CI validation**.
- Environment: Windows 11 amd64, BellSoft Liberica OpenJDK 17.0.21.1, Python 3.15.2, Git for Windows.
- `git diff --check` -> clean (LF/CRLF autocrlf warning only).
- Local Python doc validation (run before record-link follow-up and again final) -> pass: required terms/sections/approval scope/snapshot/durability/SQLite+JNA findings/Gate 1 groups/proof limits/decisions present; both JSON example blocks parse; Markdown table column consistency pass; 39 failure rows; docs-only file list verified.
- Prior disposable experiments (outside repo) remain inspection/evidence: hard-link mutation/read-only, Windows `ATOMIC_MOVE` overwrite, `Files.createLink` no-overwrite, `FileChannel.force`/directory `AccessDeniedException`, Xerial smoke blocked by Application Control before DB init, JNA artifact inspection. Not Gate 1/2 proof.

### Remaining
- Owner review of revision 3 and explicit decisions D1-D13/E1-E7 (notably SQLite driver/packaging, containment mechanism, snapshot contract/closure, capture/inline-size/durability policy, backup/restore); only SQLite architectural direction approved; no implementation authorized.
- Separate explicit authorization required before Gate 1-A, then driver approval/Gate 1-B, then Gate 2, then Gate 3 UI/API consideration.
- M0.5.3 remains partial/open: no 1/2/4-worker comparison, persistence, snapshot store, process controller, recovery, or no-loss/no-duplicate proof.

### Blockers and risks
- No documentation blocker. Technical risks: Application Control/antivirus blocking runtime-extracted SQLite/JNA native DLLs, driver/packaging unvalidated, backup/power-loss unproven, nested Job Object/host-policy variations, read-only snapshot execution unverified, worker schema lacks attempt ID/profile/resource hashes.
- PR #33 persistent-runner observations belong to old `SimulateMatch`, not current worker; no current-worker capacity claims.

### Safeguards / deliberately not changed
- Documentation only: no production code, dependencies/POMs, supervisor/ledger/process controller/snapshot implementation, worker CLI/schema/lifecycle/timeout, Forge source/resource, PR #35, or PR #36 changes.
- PR #37 open/unmerged; no merge/rebase/force-push/history rewrite; prior audit/issue comments preserved; no secrets/credentials recorded.
- SQLite approval not treated as dependency/packaging/Gate 1 implementation authorization; documentation checks not presented as runtime/backup/containment proof.
- Old PR #33 evidence remains distinct from current-worker evidence.

### Next action
- Owner review of revision 3 and decisions D1-D13/E1-E7. Await separate explicit authorization; if granted, begin Gate 1-A (fakes/state-machine/validator), then Gate 1-B only after driver approval/target-host validation.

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
