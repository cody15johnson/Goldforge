# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes. Preserve older session evidence in `docs/WORK-LOG.md` and the relevant task record.

## Current project state

- Project: Goldforge, a standalone Forge-derived MTG deck-testing, analysis, and recommendation application; Commander first.
- Production/release branch: `master` (also GitHub default). Testing/integration branch: `develop`. Clean upstream reference: `forge-upstream`. No `main` migration is planned.
- Current milestone: M0.5 — architecture proof-of-concept; not complete.
- PR #37 (revision 3 M0.5.3 orchestration/job-ledger design) merged into `develop` on 2026-12-31 at `b192d01260bc03c52894bef0c9cbd2dfea0b9142`. This integrated documentation and D-008 only. SQLite is approved as the architectural direction for the authoritative orchestration ledger/accepted-result store; no JDBC dependency, packaging, native loading, containment mechanism, snapshot tooling, Gate 1 implementation, or runtime change is approved.
- PR #40 (product vision, roadmap, scope, feature catalog, repository governance, and upstream-reference documentation) was merged into `develop` on 2026-12-31 at `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6` (head `0ff3b11c817477d1b0d19e1b6beaf8876c42a9cf`). Its root-level `docs/` set is canonical. The stale current-checkpoint wording in `docs/REPOSITORY-GOVERNANCE.md` that said PR #40 was still open was corrected on 2027-01-01; its dated historical audit snapshot is preserved.
- PR #38 was a duplicate initial product-documentation PR, closed unmerged as superseded by the canonical root-level `docs/` set. The owner already placed ChatGPT project guidelines in Project instructions, so no repository copy is required.
- PR #35 (single-request two-/four-player `forge-worker`) remains open/unmerged at `cc27cc173afb19b00f3307448b288c58a794896e`. PR #36 (keyword-normalization fix) remains open/unmerged at `26f75ad20edc31f00e8f966fb7d90d45174c7b6c` and is stacked on #35 (live GitHub API base `m05/worker-two-four-player`). PR #33 and #34 remain open/unmerged; #33 is an older runner experiment and is not current-worker validation.
- Combined #26/#32 foundation/integration audit report delivered at `docs/M0.5-FOUNDATION-AUDIT.md`; its minimum foundation boundary is **provisional — not approved**. P27-1 resource/bootstrap closure, validation, bootstrap-differential, and failure-classification research/design delivered at `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md`: **closure not proven**, **validation not complete**, evidence not sufficient to freeze the resource/bootstrap boundary; no implementation authorized. Resource policy proposal delivered at `docs/architecture/m0.5-resource-policy-proposal.md`: proposed classifications/handling/validation ownership/failure distinction and unresolved owner choices RP-1 through RP-11; **proposal only**, no policy approved. #26/#27/#28/#32 remain open and no extraction/rewrite/boundary decision is authorized.
- Gate categories clarified (proposals only, not approved): **Foundation blockers** are resource closure/validation, supported Commander workflow, and fresh-JVM isolation/repeatability contract; **Capability investigations** are event telemetry/AI decision tracing and local human-vs-AI dependency/presentation; **Operational/integration gates** are upstream synchronization rehearsal and M0.5.3 implementation/dependency/containment decisions. Capability/operational gates are not automatically required before a narrow headless foundation unless explicitly made gate conditions.
- Current-worker supervision audit completed; its nine tested scenarios and limitations are recorded in issues #27/#31 and the M0.5.3 design. No durable orchestration implementation, multi-worker scaling proof, or Gate 1/Gate 2 implementation exists.
- Deployment direction: polished desktop application strongly preferred; browser deployment exploratory pending runtime/UI-engine evidence. Keep the core local-first; no browser-first or hosted-service architecture is approved.
- AI direction: Forge AI is the initial baseline/fallback; stronger independent Goldforge AI is a long-term goal.
- Constraints: no mandatory paid services; user data local by default; no implementation outside explicitly authorized task scope; never merge, release, rewrite, or destructively alter shared branches without explicit owner approval.

## Read first

- `AGENTS.md`
- `docs/PRODUCT-VISION.md` and compatibility pointer `docs/PROJECT-VISION.md`
- `docs/ROADMAP.md`
- `docs/FEATURE-CATALOG.md`
- `docs/SCOPE.md`
- `docs/REPOSITORY-GOVERNANCE.md`
- `docs/ARCHITECTURE.md`
- `docs/DECISIONS.md`
- `docs/M0.5-FOUNDATION-AUDIT.md` (combined #26/#32 audit; provisional boundary — not approved)
- `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md` (P27-1 research/design; closure not proven, validation not complete)
- `docs/architecture/m0.5-resource-policy-proposal.md` (P27-1 resource policy proposal; no policy approved, RP-1 through RP-11 open)
- `docs/MILESTONE-0.5-STATUS.md`
- `docs/MILESTONE-0.5-BACKLOG.md`
- The relevant file under `docs/issues/`

## Shared task tracking

GitHub Issues are enabled and are the active task trackers. The Markdown files under `docs/issues/` remain detailed in-repository specifications and collaboration records. Keep the task records, issue comments, work log, and this handoff synchronized for substantial work. Search before creating duplicate issues.

## Latest verified checkpoint - 2027-01-01

**Agent:** OpenCode local agent
**Task(s):** M0.5 P27-1 follow-up: resource policy proposal resolving classification, content handling, validation ownership, failure diagnostics, and future proof criteria (documentation/research only)
**Branch / starting commit:** `docs/m05-resource-policy-proposal`, created from `docs/m05-p27-1-resource-bootstrap` at `8556d0c84c774596823eb43846ff4461415b86fb` (the P27-1 report commit). No push or PR opened.
**Changes:** documentation/research only: new `docs/architecture/m0.5-resource-policy-proposal.md`; modified `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md` (follow-up link), `docs/M0.5-FOUNDATION-AUDIT.md` (follow-up link), `docs/WORK-LOG.md`, `docs/AGENT-HANDOFF.md`. No source/POM/resource/runtime changes.

### Findings / implemented

- **Proposal delivered:** `docs/architecture/m0.5-resource-policy-proposal.md` contains evidence labels, scope/Commander relevance, a classification matrix covering every P27-1 resource plus Commander/general-Forge anchors, missing/empty/malformed/partially-populated handling matrix, alternatives/trade-offs for disputed classifications, silent-degradation policy, layered validation responsibility model, stage-versus-cause failure diagnostics, unresolved owner choices RP-1 through RP-11, test-only proof acceptance criteria, and risks/upstream-maintenance implications.
- **Proposed positions (none approved):** required card/token/edition/Commander/type/keyword/localization/profile resources fail closed on missing/empty/malformed/partial content; `cardsfolder.zip` proposed directory-only with pinned absence (alternative allow/hash archive); `printsheets.txt` proposed required for supported gameplay if Booster effects remain reachable (alternative explicit Booster-scope exclusion); `starters.txt`/`boosters-special.txt` proposed out of narrow scope; optional AI lists proposed either required for normal AI path or explicit structured degraded mode; `printtags.txt`/`setlookup` have no current worker gameplay effect on inspected evidence and are proposed optional metadata with reporting; worker Commander bracket-combo data is AI pair data, not desktop `CommanderBracketCalculator` legality/bracket calculation.
- **Validation/failure model:** snapshot publisher owns closure membership/pins/hashes; supervisor pre-launch verification and result provenance; worker owns Forge-loader content/semantic validation and structured diagnostics; acceptance rejects noncompliant reports. Failure diagnosis separates observed `stage` from five cause classes (invalid input, required resource, optional degradation, worker init, game execution) plus timeout/cancel controls; existing status/exit codes preserved unless separately approved.
- **Missing requirements retained:** no policy or closure/validation proof is approved; RP-1 through RP-11 remain open for owner decisions; adding policy checks or implementing snapshot/supervisor/worker changes is not authorized.
- **Live metadata rechecked read-only this session:** PRs #33 (`c90d9917ae9d0f9b421c706b4b52105c4933d63d`), #34 (`0b98c450fbbe997e4239815e0e654fcbee719a77`), #35 (`cc27cc173afb19b00f3307448b288c58a794896e`), #36 (`26f75ad20edc31f00e8f966fb7d90d45174c7b6c`, base `m05/worker-two-four-player`) remain open/unmerged; #37 merged (`b192d01260bc03c52894bef0c9cbd2dfea0b9142`); #40 merged (`637ba6c7748e082bcc03b082cb0fcfc2988dc8d6`); issues #26/#27/#28/#32/#41 remain open. PR #35/#36 are not on `develop`; #33/#34 remain open/unmerged; `forge-upstream` not changed.
- Prior state retained: P27-1 closure not proven and validation incomplete; PR #37 design revision 3 integrated; D-008 SQLite architectural direction only; no JDBC/driver/snapshot/containment/Gate 1/Gate 2 implementation approved; provisional boundary and all proposals unapproved; D-001–D-011 unchanged.

### Tests run

- Environment: Windows 11 amd64, PowerShell, Git for Windows, Python 3.15.2, GitHub CLI (read-only). **No Maven/Java/worker/game/harness/CI/SQLite/containment/browser execution** was run; all runtime claims are prior-reported, inspected, or inferred as labeled in the proposal.
- `git status --short --branch`, `git rev-parse HEAD`, `git rev-parse develop` - branch `docs/m05-resource-policy-proposal`; starting HEAD `8556d0c84c774596823eb43846ff4461415b86fb`; `develop` `2b244dd8f8b6cc809436af050f759cde8e069754`.
- `gh api repos/cody15johnson/Goldforge/pulls/<33|34|35|36>` and `.../issues/<26|27|28|32|41>` - read-only state/head/base verification as recorded above.
- `git show 26f75ad20edc31f00e8f966fb7d90d45174c7b6c:...`, `rg`, and read-only source/resource inspection - evidence for matrices; no files modified.
- `git diff --check` - exit 0; only expected LF/CRLF working-copy warnings for modified docs, no whitespace errors.
- Read-only Python doc validation over `m0.5-resource-policy-proposal.md`, `m0.5-p27-1-resource-bootstrap-closure.md`, `M0.5-FOUNDATION-AUDIT.md`, `WORK-LOG.md`, `AGENT-HANDOFF.md` - `files=5 errors=0` (UTF-8 decode, 0 replacement characters, 0 broken relative links, 0 inconsistent proposal tables, 0 trailing-whitespace lines in new proposal, required sections/resources/labels present).
- Documentation-only commit created on branch; no push or PR opened.

### Remaining

- Owner review of `docs/architecture/m0.5-resource-policy-proposal.md` and decisions on RP-1 through RP-11; no policy or boundary is approved/frozen.
- Separately authorize the later test-only closure proof against Section 9 criteria; implementation of worker/manifest/validation/snapshot/supervisor remains unauthorized.
- P27-1 unresolved gaps remain until decisions/proof: `printsheets.txt`/Booster scope, `cardsfolder.zip` pinning, optional AI list semantics, lazy blockdata, metadata policy, required schemas/counts, validation ownership details, diagnostic/result schema, and partial-corruption strictness.

### Blockers and risks

- All runtime/test observations remain prior-reported; no current-session runtime proof. Closure/validation remain incomplete; raw Forge loader failures can leave partial process-global state, so fresh-JVM isolation remains mandatory. PR #35/#36 are unmerged; M0.5.3 D1–D13/E1–E7 and the foundation boundary remain unapproved. No push/PR for this branch.

### Safeguards / deliberately not changed

- No Forge/source/`forge-gui/res`/worker/bootstrap/manifest/protocol/POM/dependency/snapshot/checksum/preflight/supervisor/SQLite/JNA/containment/orchestration changes; no resource additions/removals/modifications; no PR #35/#36 edits; no issue/PR creation, comment, merge, close, retarget, approval, branch-protection/settings change; no push and no PR created for this branch; no decision/issue status changes; provisional boundary not promoted; historical records preserved.

### Next action

- Owner reviews the resource policy proposal, approves/revises RP-1 through RP-11, and separately authorizes a test-only closure proof on a named worker head/snapshot. Do not implement, push, open a PR, or freeze the boundary on this proposal alone.

## Current M0.5 work queue

See `docs/MILESTONE-0.5-BACKLOG.md` and `docs/issues/`. Planned workstreams:
1. M0.5.1 — Clean headless simulation baseline.
2. M0.5.2 — Commander performance benchmark.
3. M0.5.3 — Isolated workers, orchestration, and recovery.
4. M0.5.4 — Forge runtime resource inventory.
5. M0.5.5 — Goldforge engine/session adapter.
6. M0.5.6 — Structured telemetry.
7. M0.5.7 — Goldforge AI controller seam.
8. M0.5.8 — Local browser service and packaging evaluation.

## Handoff template

Replace this section's current checkpoint with the newest verified state, preserving older history in `docs/WORK-LOG.md`.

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
