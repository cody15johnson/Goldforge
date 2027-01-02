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
- Combined #26/#32 foundation/integration audit report delivered at `docs/M0.5-FOUNDATION-AUDIT.md`; its minimum foundation boundary is **provisional — not approved**. P27-1 resource/bootstrap closure, validation, bootstrap-differential, and failure-classification research/design delivered at `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md`: **closure not proven**, **validation not complete**, evidence not sufficient to freeze the resource/bootstrap boundary; no implementation authorized. Resource policy proposal at `docs/architecture/m0.5-resource-policy-proposal.md` was revised on 2027-01-01 and is **awaiting owner review**: proposed multi-axis classifications, source-grounded RP-2/RP-3/RP-5/RP-6/RP-7/RP-8/RP-9/RP-10/RP-11 analysis, layered validation ownership, and five-stage future proof criteria; **proposal only**, no policy or RP-1 through RP-11 decision approved. #26/#27/#28/#32 remain open and no extraction/rewrite/boundary decision is authorized.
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

## Latest verified checkpoint - 2027-01-01 (proposal revised; awaiting owner review)

**Agent:** OpenCode local agent
**Task(s):** M0.5 P27-1 follow-up: revise the resource policy proposal per the eight general review findings and detailed RP-2/RP-3/RP-5/RP-6/RP-7/RP-8/RP-9/RP-10/RP-11 clarifications (documentation/research only)
**Branch / base / commits:** `docs/m05-resource-policy-proposal`; base `3c09660abcbb1aaed3ba2abd428821aec92149ed` (prior proposal commit, already pushed to `origin/docs/m05-resource-policy-proposal`); content revision commit `e9d36264a20c5468bde4577650b4c6cb146d79d9` (`docs: revise M0.5 resource policy proposal for owner review`), followed only by this handoff update commit. Both new commits are local only with no push or PR. Working tree clean at session start; one worktree. **Push-status correction:** prior checkpoint wording "No push" described initial authoring only; the prior proposal `3c09660...` was pushed at owner request. Read-only reconciliation before revision: local HEAD/tracking/remote refs all matched `3c09660...`; `gh pr list --head docs/m05-resource-policy-proposal --state all` returned `[]`; prior P27-1 report `8556d0c84c774596823eb43846ff4461415b86fb` is an ancestor of HEAD; `develop`/`origin/develop` at `2b244dd8f8b6cc809436af050f759cde8e069754`. No fetch-and-merge, reset, rebase, delete, push, or branch-state change.
**Changes:** documentation/research only: revised `docs/architecture/m0.5-resource-policy-proposal.md`; continuity status/wording updates to `docs/architecture/m0.5-p27-1-resource-bootstrap-closure.md` and `docs/M0.5-FOUNDATION-AUDIT.md`; appended `docs/WORK-LOG.md`; updated this handoff. No source/POM/resource/runtime changes.

### Findings / implemented

- **Proposal revised (awaiting owner review):** `docs/architecture/m0.5-resource-policy-proposal.md` now separates accepted research findings, proposed policy (**Proposed**), owner-approved decisions (none for RP-1 through RP-11; RP-3 preferred direction is input only), unresolved questions, and future proof requirements; preserves **Inspected / Reported / Tested (prior, reported) / Inferred / Proposed** labels.
- **Classification:** replaced conflated single codes with independent axes (snapshot inclusion, bootstrap requirement, supported gameplay-path requirement, conditionality, loading timing, validation timing); updated the full matrix for every P27-1 resource plus Commander/general-Forge anchors. Snapshot inclusion does not imply bootstrap validation.
- **New/refined source-grounded findings (all **Inspected** static source/resource inspection; runtime probes remain **Tested (prior, reported)** or **Inferred**):** localization reassessed by simulation correctness versus diagnostic integrity versus result interpretability (no gameplay dependency proven; proposed parseability/non-empty/observed-key contract only if clean-diagnostic contract is adopted, key set unresolved under RP-6); `RP-9` format table covers 15 core files, `Commander.txt` requirement, non-core/archived exclusion, missing/malformed outcomes, full-tree versus narrower snapshot options; `RP-2` separates technical reachability (Booster Tutor `MakeCard ... Booster$` -> `MakeCardEffect` -> `StaticData.getBoosters()`/`getPrintSheets()` eagerly parses `printsheets.txt`), valid Commander reachability, and chosen contract, with 279 distinct edition `fromSheet` names all resolving to edition-embedded sheets after `MPS_AKH` alias translation and 0 matching the 630 printsheet sections, while `boosters-special.txt` has 60 distinct refs matching printsheet sections (out of narrow path); no Booster/printsheet runtime fixture has ever run; `RP-3` all four AI lists are behavior-affecting AI data with tolerant/lazy loaders and inspected consumers, owner preferred strict direction recorded as input only; `RP-5` `printtags.txt`/`setlookup` have no current worker gameplay consumer found (metadata/presentation), individually monitored, no Forge-optional safety assumption.
- **Validation/failure model:** structural invariants (source-establishable; owner approval required) separated from snapshot observations (counts/hashes/inventory/drift as provenance/review triggers; pinned-byte mismatch automatic integrity failure); three layers structural/semantic/snapshot-change; partial corruption fails closed for required resources when validity cannot be established; optional resources have individual degradation policies. Worker validation prefers actual Forge loader outcomes/loaded state/exceptions; supplemental checks limited to inspected silent-tolerance cases, with a table explaining upstream behavior, insufficiency, and drift avoidance. Layered ownership (snapshot publisher -> supervisor pre-launch -> worker/Forge semantic load -> result acceptance) and stage/cause/resource-identity/degradation separation preserved; existing `WorkerStatus`/exit codes kept pending separate approval; additive diagnostics only, no protocol design/implementation.
- **Future proof:** Section 9 rewritten as five independently reportable stages (clean 2P/4P baseline with inventory/hashes/provenance; required-resource negatives; conditional/lazy archive/Booster/other paths; AI strict/degraded policy and result interpretation; exclusion proof for out-of-scope resources), plus bounded RP-11 matrix T-01..T-12 with fixture/expected/evidence/proves/does-not-prove and fresh-JVM isolation/repeatability; excludes telemetry, AI strength, matchup quality, UI, local human play, upstream synchronization, and broader engine correctness. **Nothing executed or authorized.**
- **Retained positions (none approved):** `cardsfolder.zip` directory-only pin recommended (RP-1); printsheets conditional inclusion with fail-closed validation if Booster effects remain supported, alternative explicit Booster-scope exclusion (RP-2); all four AI lists required for normal AI simulation per owner preferred direction or separately approved explicit degraded mode (RP-3); `starters.txt`/`boosters-special.txt` outside narrow closure subject to owner confirmation, source trace not permanent, upstream re-review/promotion trigger, no modify/delete/relocate (RP-4); individual optional metadata policy for printtags/setlookup (RP-5); RP-6 through RP-11 unresolved.
- **Live metadata retained read-only (prior inspection; no new GitHub writes):** PRs #33 (`c90d9917ae9d0f9b421c706b4b52105c4933d63d`), #34 (`0b98c450fbbe997e4239815e0e654fcbee719a77`), #35 (`cc27cc173afb19b00f3307448b288c58a794896e`), #36 (`26f75ad20edc31f00e8f966fb7d90d45174c7b6c`, base `m05/worker-two-four-player`) open/unmerged; #37 merged (`b192d01260bc03c52894bef0c9cbd2dfea0b9142`); #40 merged (`637ba6c7748e082bcc03b082cb0fcfc2988dc8d6`); issues #26/#27/#28/#32/#41 open. No PR exists for `docs/m05-resource-policy-proposal`. PR #35/#36 are not on `develop`; PR #42/other worker branches untouched.
- Prior state retained: P27-1 closure not proven and validation incomplete; D-008 SQLite architectural direction only; no JDBC/driver/snapshot/containment/Gate 1/Gate 2 implementation approved; provisional foundation boundary and all proposals unapproved; D-001–D-011 unchanged.

### Tests run

- Environment: Windows 11 amd64, PowerShell, Git for Windows, Python 3.15.2, GitHub CLI (read-only). **No Maven/Java/worker/game/harness/CI/SQLite/containment/browser/runtime resource tests** were run; all runtime fixture claims are **Tested (prior, reported)**, **Reported**, **Inspected** (static source behavior), or **Inferred** as labeled in the proposal. No resource fixture created/modified.
- `git status --short --branch`; `git log -1 --oneline`; `git branch -vv`; `git worktree list` - branch `docs/m05-resource-policy-proposal` at `3c09660...`, tracking same SHA, single worktree, clean start.
- `git ls-remote --heads origin docs/m05-resource-policy-proposal` - matched `3c09660abcbb1aaed3ba2abd428821aec92149ed`; `git merge-base --is-ancestor 8556d0c84c774596823eb43846ff4461415b86fb HEAD` - exit 0; prior `gh pr list --head docs/m05-resource-policy-proposal --state all --json ...` - `[]`.
- Read-only `git show` of worker PR #36 head `26f75ad20edc31f00e8f966fb7d90d45174c7b6c` and local `develop` Forge source/resources; programmatic `fromSheet` cross-check and caller scans; no files modified.
- `python "C:\Users\C15jo\AppData\Local\Temp\opencode\validate_goldforge_docs.py"` - `files=5 errors=0` (UTF-8, no replacement chars, relative links, table pipes, no trailing whitespace in proposal, required sections/resources/labels present). Script remains in temp, not committed.
- `git diff --check` - exit 0; only expected LF/CRLF working-copy warning; no whitespace errors.
- Documentation-only local commits created on branch: content revision `e9d36264a20c5468bde4577650b4c6cb146d79d9` plus this handoff update commit; no push or PR opened. After the handoff commit the branch is 2 commits ahead of `origin/docs/m05-resource-policy-proposal` and working tree is clean.

### Remaining

- **Owner review of revised `docs/architecture/m0.5-resource-policy-proposal.md` is pending.** Decisions on RP-1 through RP-11 remain open; RP-3 owner preferred direction must be explicitly confirmed or revised; RP-2 Booster/printsheet scope and targeted experiment authorization remain open.
- Separately authorize any test-only closure proof against Section 9 criteria on a named worker head/snapshot; implementation of worker/manifest/validation/snapshot/supervisor/result-schema remains unauthorized.
- All behavioral fixture results remain prior-reported, not rerun; no Booster/printsheet runtime experiment has been run; P27-1 closure not proven and validation not complete.

### Blockers and risks

- All runtime/test observations remain prior-reported or static inspection/inference; no current-session runtime proof. Closure/validation remain incomplete; raw Forge loader failures can leave partial process-global state, so fresh-JVM isolation remains mandatory. PR #35/#36 unmerged; M0.5.3 D1–D13/E1–E7 and foundation boundary unapproved. No push/PR for the revised commit.

### Safeguards / deliberately not changed

- No Forge/source/`forge-gui/res`/worker/bootstrap/manifest/protocol/test/POM/dependency/snapshot/checksum/preflight/supervisor/result-schema/SQLite/JNA/containment/orchestration changes; no resource additions/removals/modifications; no RP-1 through RP-11 approval; no closure proof authorization/execution; no foundation boundary freeze; no PR #35/#36/#42 or worker-branch edits; no issue/PR creation, comment, merge, close, retarget, approval, branch-protection/settings change; no push, PR, reset, rebase, branch deletion, or branch-state change; historical records preserved with dated correction notes.

### Next action

- Owner reviews the revised resource policy proposal and explicitly approves/revises RP-1 through RP-11; if Booster effects remain supported, separately authorize the smallest RP-2 Booster/printsheet experiment; then separately authorize a test-only closure proof per Section 9. Do not implement, push, open a PR, or freeze the boundary on this proposal alone.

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
