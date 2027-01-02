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
- Combined #26/#32 foundation/integration audit report delivered at `docs/M0.5-FOUNDATION-AUDIT.md`; its minimum foundation boundary is **provisional — not approved**. P27-1 resource/bootstrap closure, validation, bootstrap-differential, and failure-classification research/design delivered at `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md`: **closure not proven**, **validation not complete**, evidence not sufficient to freeze the resource/bootstrap boundary; no implementation authorized. Resource policy proposal at `docs/architecture/m0.5-resource-policy-proposal.md` now records the owner's **approved RP-1 through RP-11 policy baseline (2027-01-02)** and authorization for the bounded test-only closure proof. Resource closure/validation remain unproven; the proof is not yet executed; production implementation and foundation-boundary freeze remain unauthorized. #26/#27/#28/#32 remain open and no extraction/rewrite/boundary decision is authorized.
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

## Latest verified checkpoint — 2027-01-02 (RP-1 through RP-11 approved; bounded proof authorized)

**Agent:** ChatGPT  
**Task:** P27-1 resource-policy decision recording (documentation only).  
**Branch:** `docs/m05-resource-policy-proposal`  
**Starting remote head:** `b9b4bdb72091ecedc3ba173797e854b532028ed9`  
**Files updated:** `docs/architecture/m0.5-resource-policy-proposal.md`, `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md`, `docs/M0.5-FOUNDATION-AUDIT.md`, `docs/WORK-LOG.md`, and this handoff.

### Owner-approved decisions

The owner confirmed RP-1 through RP-11 on 2027-01-02. Section 8 of the resource policy proposal is the controlling register. Summary: RP-1 B archive preservation/integrity; RP-2 A Booster/print-sheet support; RP-3 A four required AI files for normal simulation; RP-4 A clarified preservation without unconditional initial Commander bootstrap requirement; RP-5 A separately governed optional print-tag/set-lookup resources; RP-6 A layered validation; RP-7 A layered ownership; RP-8 A structured diagnostics with existing status/exit compatibility; RP-9 B full core-format parity; RP-10 A fail-closed required resources; RP-11 A bounded test-only proof authorized.

### Authorization boundary

- **Authorized:** bounded Section 9 five-stage/T-01..T-12 test-only proof, controlled fresh-JVM experiments, temporary external fixtures, and recording observed evidence.
- **Not authorized:** production implementation; Forge shared-source/resource changes; worker protocol/schema changes; broad harness or architecture expansion beyond the matrix; dependency/build/SQLite/containment changes; foundation-boundary freeze; additional GitHub operations beyond this documentation update.
- No runtime tests have yet been run under this authorization. Resource closure and validation remain unproven.

### Verification status

- Live branch and all five target documents were fetched before editing; starting branch head was `b9b4bdb72091ecedc3ba173797e854b532028ed9`.
- This update records decisions and authorization only. Final commit and branch state are reported after the GitHub write and read-back verification.
- No issue or PR state is changed; no PR is opened.

### Next action

Prepare a separate local-agent prompt for the bounded RP-11 test-only proof. Before running it, name the exact worker commit and resource snapshot/copy, record environment and fixture provenance, and preserve stage-specific pass/fail/unimplemented limitations. Implementation remains a later, separately authorized task.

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
