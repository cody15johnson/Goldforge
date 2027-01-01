# Goldforge Agent Handoff

This file is the current, compact handoff between ChatGPT, the repository owner, and local coding agents. Update it whenever work starts, reaches a meaningful checkpoint, is blocked, or finishes. Preserve older session evidence in `docs/WORK-LOG.md` and the relevant task record.

## Current project state

- Project: Goldforge, a standalone Forge-derived MTG deck-testing, analysis, and recommendation application; Commander first.
- Production/release branch: `master` (also GitHub default). Testing/integration branch: `develop`. Clean upstream reference: `forge-upstream`. No `main` migration is planned.
- Current milestone: M0.5 — architecture proof-of-concept; not complete.
- Research-only Proliferate comparison delivered in `docs/PROLIFERATE-FOUNDATION-COMPARISON.md`: Proliferate replaces the user-facing Forge application but retains the `forge-gui-desktop` build/default `GuiDesktop` path; it trims selected packaged resources and carries a large pinned Forge overlay. Goldforge's no-`forge-gui` worker path is narrower but remains unmerged and resource/bootstrap closure is unresolved. No foundation decision changed.
- PR #37 (revision 3 M0.5.3 orchestration/job-ledger design) merged into `develop` on 2026-12-31 at `b192d01260bc03c52894bef0c9cbd2dfea0b9142`. This integrated documentation and D-008 only. SQLite is approved as the architectural direction for the authoritative orchestration ledger/accepted-result store; no JDBC dependency, packaging, native loading, containment mechanism, snapshot tooling, Gate 1 implementation, or runtime change is approved.
- PR #40 (product vision, roadmap, scope, feature catalog, repository governance, and upstream-reference documentation) was merged into `develop` on 2026-12-31 at `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6` (head `0ff3b11c817477d1b0d19e1b6beaf8876c42a9cf`). Its root-level `docs/` set is canonical. Some historical/current-state wording in `docs/REPOSITORY-GOVERNANCE.md` still says PR #40 is open; see the latest checkpoint for the flagged documentation follow-up.
- PR #38 was a duplicate initial product-documentation PR, closed unmerged as superseded by the canonical root-level `docs/` set. The owner already placed ChatGPT project guidelines in Project instructions, so no repository copy is required.
- PR #35 (single-request two-/four-player `forge-worker`) remains open/unmerged at `cc27cc173afb19b00f3307448b288c58a794896e`. PR #36 (keyword-normalization fix) remains open/unmerged at `26f75ad20edc31f00e8f966fb7d90d45174c7b6c` and is stacked on #35 (live GitHub API base `m05/worker-two-four-player`). PR #33 and #34 remain open/unmerged; #33 is an older runner experiment and is not current-worker validation.
- Combined #26/#32 foundation/integration audit report delivered at `docs/M0.5-FOUNDATION-AUDIT.md`; its minimum foundation boundary is **provisional — not approved**. #26/#27/#28/#32 remain open and no extraction/rewrite/boundary decision is authorized.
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
- `docs/MILESTONE-0.5-STATUS.md`
- `docs/MILESTONE-0.5-BACKLOG.md`
- The relevant file under `docs/issues/`

## Shared task tracking

GitHub Issues are enabled and are the active task trackers. The Markdown files under `docs/issues/` remain detailed in-repository specifications and collaboration records. Keep the task records, issue comments, work log, and this handoff synchronized for substantial work. Search before creating duplicate issues.

## Latest verified checkpoint - 2027-01-01

**Agent:** OpenCode local agent
**Task(s):** Combined #26/#32 foundation and Forge integration audit (M0.5 research/design only)
**Branch / commit inspected:** `develop` at `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6`
**Working tree:** dirty - documentation-only changes pending owner review: new `docs/M0.5-FOUNDATION-AUDIT.md`, appended `docs/WORK-LOG.md`, updated `docs/AGENT-HANDOFF.md`. No source/POM/resource/runtime changes.

### Findings / implemented

- Delivered `docs/M0.5-FOUNDATION-AUDIT.md` with all required sections: executive assessment, nine-area capability matrix, eight-area upstream-conflict inventory, ranked unresolved assumptions, **PROVISIONAL — NOT APPROVED** minimum foundation boundary, next proof tasks tied to #27/#28, decision register, and evidence-sufficiency conclusion.
- Audit is source/metadata/document inspection only. **No Maven build, Java/worker/game run, harness, CI, SQLite, Browser, or containment test was run in this session.** All runtime/test claims are attributed as reported in prior issue/PR comments with prior commands/environment; no current-session test pass is claimed.
- Live GitHub metadata confirms PR #37 merged (`b192d01260bc03c52894bef0c9cbd2dfea0b9142`) and PR #40 merged (`637ba6c7748e082bcc03b082cb0fcfc2988dc8d6`); PR #33 (`c90d9917ae9d0f9b421c706b4b52105c4933d63d`), #34 (`0b98c450fbbe997e4239815e0e654fcbee719a77`), #35 (`cc27cc173afb19b00f3307448b288c58a794896e`), and #36 (`26f75ad20edc31f00e8f966fb7d90d45174c7b6c`) remain open/unmerged. #36's live base is `m05/worker-two-four-player` (stacked on #35).
- Key unresolved risks: complete headless resource closure/content validation (presence-only manifest; `blockdata/printsheets.txt` not in worker manifest); process-global Forge static state/IDs/RNG requiring fresh-JVM isolation; duplicated `FModel`/`HeadlessBootstrap` initialization and future upstream drift; unproven additive telemetry/AI decision-trace seam; unproven #28 local human-vs-AI separation; narrow 2/4-seat Commander workflow evidence; upstream sync not rehearsed for worker. No evidence supports broad extraction/rewrite or `forge-gui` removal.
- Proposed next proofs (not authorized): P27-1 resource/bootstrap closure/content regression, P27-2 additive telemetry/decision-trace spike, P27-3 fresh-JVM determinism/Commander matrix, P28-1 local-play dependency map, then conditional P28-2 narrow desktop proof. See Section 6 of the report.
- **Canonical-doc conflict flagged:** `docs/REPOSITORY-GOVERNANCE.md` current-checkpoint text still says PR #40 remains open/unmerged, while live GitHub API confirms it merged at `637ba6c...`. Historical sections/work-log entries are preserved; this handoff's current state was corrected. `docs/MILESTONE-0.5-STATUS.md` "Source audit complete" wording should not be read as #26/#32 boundary approval. `docs/REPOSITORY-GOVERNANCE.md` was not edited in this task (out of allowed doc-update scope) and needs a separate current-state correction.
- Prior state retained: PR #37 merged with design revision 3; D-008 SQLite architectural direction only (no JDBC/driver/containment/snapshot/Gate 1/Gate 2 implementation approved); #41 remains open for protections/sync automation/tracking gaps; `forge-upstream` remains the clean upstream reference mirror (`e13175b6b7ea8a11a4c34b7d9e69b922d3181498`); monthly sync manual baseline remains authoritative.

### Safeguards / deliberately not changed

- No source code, Forge source, worker/protocol/orchestration code, POM/dependencies, runtime config, resources, branches, workflows, protections, issues, PRs, or other canonical docs were changed.
- No issue/PR was created, closed, merged, retargeted, or commented on; no production/release action taken.
- The provisional boundary and audit proposals are **not approved decisions**; D-001–D-011 remain at their existing approved scope.

### Next action

- Owner review of `docs/M0.5-FOUNDATION-AUDIT.md` and disposition of its proposals/unresolved decisions; separately authorize at most the smallest next proof (P27-1 or P28-1) before any code/resource change.
- Separate documentation follow-up may correct stale PR #40 current-state wording in `docs/REPOSITORY-GOVERNANCE.md` while preserving its historical snapshot/work-log entries.

## Latest verified checkpoint — 2027-01-01 Proliferate comparison

**Agent:** ChatGPT  
**Task:** M0.5 research/source comparison and documentation only  
**Branch:** `research/proliferate-forge-foundation-comparison` (based on `develop` at `2b244dd8f8b6cc809436af050f759cde8e069754`)  
**Reference:** Proliferate `main` at `3edd76a209c3f30062ab3a65c2a89c547e0fddb3`; Forge baseline `59f88f8f8e79f15e79fb993e5833ef74e2a562d0`; Goldforge `forge-upstream` at `76c6d508aa37b6257b91bdb09289c8195bb6ce7a`.

### Findings / documentation

- Added `docs/PROLIFERATE-FOUNDATION-COMPARISON.md` with source-based comparison, resource exclusions, build/GUI boundary, patch inventory, upstream distance, concurrency lesson, Goldforge worker comparison, recommendations, and limitations.
- Updated `docs/ARCHITECTURE.md`, `docs/ROADMAP.md`, and `docs/M0.5-FOUNDATION-AUDIT.md` to link and preserve the findings without promoting proposals into decisions.
- Proliferate's normal desktop path uses `GuiDesktop` and builds `forge-gui-desktop`; its `ForgeHeadlessGui` is an alternate Android/explicit-headless path. Its packaging removes selected resources, not Forge modules.
- Proliferate has 159 Java and 71 non-Java patch payload files. Its pinned Forge baseline is 74 commits behind the inspected Goldforge upstream reference.
- Goldforge's worker proof avoids `forge-gui` on its tested path, but remains on unmerged PRs #34–#36 and continues to read resources from `forge-gui/res`. Resource closure and bootstrap drift remain unresolved.
- Proliferate documents a shared token-cache concurrency race and patch. Treat this as a reported reference-project finding, not a defect independently reproduced in Goldforge.

### Evidence and limitations

- Inspected Proliferate repository source/tree, patch README, launcher, GUI adapters, packaging script, Goldforge POMs/worker proof source, M0.5 audit, and live PR metadata.
- GitHub commit comparison reports 74 commits from Proliferate's pinned Forge baseline to Goldforge's current `forge-upstream` head.
- No Maven dependency tree, build, game execution, package measurement, patch refresh, or concurrency stress test was run. This is a static source/repository comparison.
- Documentation-only PR #42 is open for review; it has not been merged. No code, POM, resource, runtime, existing issue/PR, release, or production branch was changed. No foundation or scope decision was changed.

### Next action

- Review the comparison report alongside the M0.5 audit. Continue P27-1 as a separately assessed resource/bootstrap proof; use Proliferate as a reference, not as a replacement for Goldforge-specific evidence. Keep the provisional foundation boundary unapproved.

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
