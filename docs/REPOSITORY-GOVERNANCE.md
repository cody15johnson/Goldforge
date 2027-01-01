# Goldforge Repository Governance

**Status:** Authoritative repository and upstream-synchronization governance (established 2026-12-31). This document governs branches, upstream integration, review expectations, and documentation maintenance. It does not authorize implementation, merges, releases, branch deletion, or history rewrites. See [`DECISIONS.md`](DECISIONS.md), [`ROADMAP.md`](ROADMAP.md), and [`AGENTS.md`](../AGENTS.md) for agent rules.

## 1. Repository and remote facts

- **Goldforge repository:** `cody15johnson/Goldforge` — `origin` = `https://github.com/cody15johnson/Goldforge.git`
- **Upstream Forge repository:** `Card-Forge/forge` — `upstream` = `https://github.com/Card-Forge/forge.git`
- **Upstream default branch:** `master` (verified 2026-12-31 with `git ls-remote --symref` and GitHub API)
- **Goldforge current default branch:** `master` (verified via GitHub API)
- **Production branch:** `master` is the designated Goldforge production/release branch and remains the GitHub default branch. No rename to `main` is planned.
- **Active Goldforge integration branch:** `develop`
- **Branch protections / rulesets:** none found at audit time; `master`, `develop`, and the current working branch returned HTTP 404 “Branch not protected”; rulesets API returned `[]`. Do not treat any branch as protected until the owner configures it.
- **Actions:** enabled, `allowed_actions: all`; repository default workflow token permission is **read**. No upstream-sync automation is enabled at this time.
- **Owner-confirmed branch model (2026-12-31):** `master` is the Goldforge production/release branch; `develop` is the testing and integration branch; `forge-upstream` is the clean upstream reference mirror. Keep `master` as the default branch. No `main` branch is needed or planned. The current `master` history includes Goldforge-specific documentation commits and is not a clean upstream mirror; that is expected for its Goldforge production role.

## 2. Branch responsibilities

| Branch / ref | Role | Rules |
|---|---|---|
| `forge-upstream` | Clean, faithful mirror of upstream `Card-Forge/forge` default branch (`master`) | Must point to the exact verified upstream commit and tree. **No Goldforge-specific commits, documentation, workflows, merges, or cherry-picks.** Never a PR base or release source. Updated only by the documented upstream synchronization procedure. |
| `develop` | Goldforge testing and integration branch | Features/docs start from latest `develop`, use focused branches, and return via reviewed PRs to `develop`. This is the shared validation gate before production promotion. Do not commit directly to shared `develop` for implementation work. |
| `master` | Goldforge production/release branch and GitHub default branch | Stable, reviewed, owner-approved Goldforge releases are promoted here from `develop`. Do not treat it as clean upstream. Preserve history; no routine direct development commits, force-pushes, resets, or deletion. A passing test or merge to `develop` does not itself authorize production promotion. |
| Feature / docs / fix branches | Scoped Goldforge work (for example `docs/...`, `fix/...`, `m05/...`) | Create from latest `develop` unless a task explicitly targets another base. Keep scoped, preserve PR bases, push, open PR to `develop` (or documented base). Do not force-push shared/PR branches unless the owner approves and no one else depends on them. |
| Upstream-integration branches | Reviewed port of selected upstream changes into Goldforge | Create from `develop` with a clear upstream SHA/range in the name/description; integrate selectively; run compatibility/regression tests; PR to `develop`. Never merge `forge-upstream` wholesale automatically. |
| Release tags / branches | Goldforge releases | Only from `master` after reviewed validation on `develop` and explicit owner approval; never directly from `forge-upstream`. Release creation requires owner approval. |

Preserve existing open PRs and their branches/bases. At governance establishment, open PRs included #3, #6, #7, #8, #33, #34, #35, #36, and #37, all unmerged; their bases/heads were not changed. Do not merge, close, delete, rewrite, or re-base them as part of unrelated governance or sync work.

## 3. Upstream reference and synchronization record

### Current verified synchronization

| Field | Value |
|---|---|
| Upstream repository | `https://github.com/Card-Forge/forge` |
| Upstream default branch | `master` |
| Verified upstream commit SHA | `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` |
| Verified upstream tree SHA | `e03e7057005d795aad0c5d1faebd7d5c16c61df1` |
| Upstream commit metadata | `2026-12-31T23:47:35+08:00` — `Fix hidden triggers rendering blank lines` |
| Verification date | 2026-12-31 |
| `forge-upstream` local commit/tree | `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` / `e03e7057005d795aad0c5d1faebd7d5c16c61df1` |
| `origin/forge-upstream` remote commit | `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` |
| Relationship to upstream | Exact commit and tree; `forge-upstream` is an ancestor-equal mirror of `upstream/master` with no Goldforge-specific commits. |
| Latest upstream release found at audit | `forge-2.0.16` (“Star Trek Release”), published `2026-11-11T01:39:36Z`; annotated tag object `2d8514ff6930559488c2a30b27d8d80ce4248e16`, commit `583714b8bfbd9cb04f8bc39ad95861190caf7691` |
| Goldforge integration base note | `develop` and upstream share historical base `5429141cb5913e434b19b03bf34c7562fa1b11fc`; at audit `origin/develop` was 25 commits ahead and upstream had 66 commits not in Goldforge. `forge-upstream` is **not** merged into `develop` automatically. |

The previous local `upstream/master` tracking ref was stale (`46d1d06b77f`); it was fetched fresh before creating `forge-upstream`. `forge-upstream` was created as a new branch at the verified upstream commit and pushed to `origin/forge-upstream`; no existing shared branch or PR branch/base was modified. Local tracking for `forge-upstream` was set to `origin/forge-upstream`.

### Monthly upstream synchronization procedure (manual baseline)

**Target cadence:** at least monthly and aligned with upstream releases/important fixes, without implying a monthly Goldforge release. Record each synchronization in this document's record table and on issue #29. This procedure updates only the reference branch; Goldforge integration is a separate reviewed change.

1. **Detect upstream changes/releases.**
   - Check releases: `gh api repos/Card-Forge/forge/releases/latest`
   - Check branch head: `git ls-remote --symref https://github.com/Card-Forge/forge.git HEAD` and `git ls-remote https://github.com/Card-Forge/forge.git refs/heads/master`
   - Compare to the last recorded upstream SHA/release in this table. If unchanged, record the check date and stop.
2. **Fetch upstream safely.**
   - `git fetch upstream master --prune`
   - Verify `git rev-parse upstream/master` and `git rev-parse 'upstream/master^{tree}'`.
   - Inspect commit metadata: `git log -1 --format='%H %cI %s' upstream/master`.
   - Review changes since the last recorded mirror SHA: `git log --oneline <last-sha>..upstream/master`, `git diff --stat <last-sha>..upstream/master`, and release notes where applicable.
3. **Update only `forge-upstream`.**
   - Confirm expected remote SHA: `git ls-remote origin refs/heads/forge-upstream`
   - Fast-forward local mirror when possible: `git branch -f forge-upstream upstream/master` (or checkout `forge-upstream` and `git merge --ff-only upstream/master`).
   - Push only this ref. For a normal fast-forward: `git push origin forge-upstream:refs/heads/forge-upstream`. If upstream rewrote history and a non-fast-forward update is required, use a lease against the verified remote SHA: `git push --force-with-lease=refs/heads/forge-upstream:<verified-current-remote-sha> origin forge-upstream:refs/heads/forge-upstream`. Never use unguarded `--force`, and never push to `develop`, `master`, feature branches, or PR branches from this step.
   - Verify remote mirror: `git ls-remote origin refs/heads/forge-upstream` equals `git rev-parse upstream/master`, tree SHAs match, and `git diff --stat upstream/master forge-upstream` is empty. Confirm `forge-upstream` contains no Goldforge-only files/commits (for example governance docs, `AGENTS.md` where absent upstream, or Goldforge workflows).
4. **Record the sync.**
   - Add a row to the synchronization record table with date, upstream branch/SHA/tree, release/tag if applicable, verifier, and status (unchanged/updated/failed). Note anything unusual (upstream rewrite, large resource change, licensing impact).
   - Comment on issue #29 with the exact commands/evidence and any follow-up concerns.
5. **Review diff and relevance for Goldforge.**
   - On a Goldforge integration branch from `develop` (not on `forge-upstream`), compare upstream changes against current Goldforge code and documented deviations.
   - Identify engine/rules/card-data changes relevant to Goldforge, conflict surfaces, resource/format changes, and intentional deviations. Separate engine, card data/scripts, artwork/metadata, and build/packaging changes when assessing risk.
6. **Selectively integrate on an integration branch.**
   - Create `upstream/YYYY-MM-<shortsha>` (or similar) from latest `develop`.
   - Port selected changes with a merge/cherry-pick/adapted change as appropriate; do not blindly merge all upstream product features/modes into Goldforge. Resolve conflicts explicitly; preserve Goldforge database/workflow/telemetry/adapter boundaries.
   - If a change must be skipped or adapted, record why in the deviation register below or in a linked decision/issue.
7. **Run compatibility and regression tests.**
   - Build affected retained modules with documented environment.
   - Run relevant upstream/Forge tests plus Goldforge simulation regression coverage: two-player and four-player Commander headless runs, result classification (win/draw/timeout/error), resource/startup checks, and any changed rules/card tests. For documentation-only or resource-only changes, record what could and could not be verified.
   - Record exact commands, environment, commit SHA, results, failures, and limitations in the PR, work log, and handoff.
8. **Review and PR to `develop`.**
   - Open a focused PR to `develop` describing upstream SHA/range, selected changes, skipped changes/deviations, tests actually run, and risks.
   - Require review and owner approval before merge. Do not auto-merge, modify release branches, or merge `forge-upstream` directly into `develop`/`master`.
   - Update roadmap/issue status only when acceptance evidence exists.

### Synchronization record log

| Date (UTC) | Upstream ref / SHA | Tree SHA | Release/tag checked | Action | Verified by / notes |
|---|---|---|---|---|---|
| 2026-12-31 | `master` / `e13175b6b7ea8a11a4c34b7d9e69b922d3181498` | `e03e7057005d795aad0c5d1faebd7d5c16c61df1` | `forge-2.0.16` (tag commit `583714b8bfbd9cb04f8bc39ad95861190caf7691`) | Created `forge-upstream` as exact mirror; pushed `origin/forge-upstream`; no Goldforge commits | Verified with `git ls-remote`, `git rev-parse` tree comparison, and empty diff; no merge to `develop` or `master`. |

## 4. GitHub Actions upstream-sync automation evaluation

**Decision for current state:** Do **not** enable automated upstream synchronization yet. Use the manual baseline above and issue #29 for the proof-of-concept evaluation. Reasons:

- The repository currently has **no branch protection or rulesets** on `forge-upstream`, `develop`, `master`, or feature branches.
- Repository default workflow token permissions are **read**; a push workflow would need elevated `contents: write` permission or a separate credential. Adding broad write permission in an unprotected repository increases risk.
- Scheduled workflows run from the default branch, which is currently `master`, not the clean `forge-upstream`/`develop` model. The workflow file would need to exist on the default branch to run on schedule, and its behavior cannot be verified without a live test on that default branch.
- The repository's existing workflows are upstream Forge workflows; enabling new repository-wide automation during governance transition is not necessary for the manual sync and could create unexpected interactions.

**If automation is pursued later, it must be designed and approved with all of these safeguards:**

1. **Least privilege / scoped authority:** prefer a dedicated GitHub App or short-lived token whose only relevant repository permission is `contents: write`, or a workflow permission limited to the minimum; no PAT with broad scopes, no secrets in logs, no credentials committed. Verify whether GitHub plan/repository settings allow a workflow-scoped `contents: write` grant and whether it can be limited to the reference branch.
2. **Only `forge-upstream` may be updated:** the job must fetch public `Card-Forge/forge` `master` directly (no write upstream) and push with an explicit refspec `refs/heads/forge-upstream:refs/heads/forge-upstream`, using `--force-with-lease` against a verified expected remote SHA only for upstream rewrites. Add a hard guard that aborts if the target ref is not exactly `refs/heads/forge-upstream` or if any other ref is in the push. It must never update `develop`, `master`, feature/PR branches, tags, releases, or settings, and must never merge, open/rebase PRs to `develop`, or auto-promote changes.
3. **Branch protection first:** configure a ruleset/branch protection policy for `forge-upstream` (and ideally `develop`/`master`) so only the approved automation identity or owner can update the mirror, with audit trail; ensure the automation cannot bypass protections on integration/release branches.
4. **Workflow hygiene:** trigger only via explicit `workflow_dispatch` and/or a reviewed schedule; pin third-party actions to immutable commit SHAs; use `GITHUB_TOKEN` with `permissions: contents: read` by default and only the minimum write step; concurrency group to prevent overlapping syncs; no `pull_request_target`/untrusted code execution; log only public SHAs/refs.
5. **Verification and rollback:** test in a fork or non-production branch first; after each run verify `origin/forge-upstream` SHA/tree equals upstream and no other refs changed; record sync row/issue comment; fail loudly and leave `forge-upstream` untouched on verification failure. Keep the manual procedure as fallback.
6. **Owner approval:** the branch responsibilities are now decided by D-011. Separate owner approval of protection/ruleset and credential setup is still required before enabling any workflow. Until then, the manual procedure is authoritative and automation remains **not enabled**. Follow-up is tracked in issue #41 (not implementation authorization).

## 5. PR, review, and release expectations

- Start implementation/docs work from latest `develop` on a focused branch; open a PR to `develop`; do not merge without explicit owner approval.
- Preserve existing PR branches/bases and shared history; no force-push/reset/rebase/delete on shared branches, no default-branch change, no release-branch modifications without explicit owner direction.
- PRs state: roadmap milestone/capability, relevant decisions, scope and exclusions, dependencies/risks, exact commands/tests actually run, environment, results, and limitations. Never claim unrun tests or unverified runtime behavior.
- Keep changes scoped; no unrelated cleanup/refactoring; preserve upstream Forge compatibility where practical; isolate Goldforge-specific code and document unavoidable divergence.
- Do not add paid services, subscriptions, or external dependencies without explicit approval; preserve licensing/attribution obligations and do not copy third-party code/assets without provenance/license review.
- No secrets, tokens, private keys, personal data, or local machine credentials in issues, commits, logs, PRs, or handoffs.
- Releases: only from an owner-approved release branch (`master`), with release notes, verification evidence, and owner approval. `develop`, `master`, and `forge-upstream` are not automatic release sources. No release from `forge-upstream`.

## 6. Upstream change tracking and intentional deviations

- Track upstream risk, recurring conflict surfaces, and synchronization research in issues #29 and #32. Record each monthly check/sync in the table above even when nothing changed.
- Maintain a clear distinction:
  - **Reference mirror:** `forge-upstream` (pure upstream).
  - **Goldforge integration:** `develop` (Goldforge-specific code and docs).
  - **Release:** approved `master` releases/tags.
- **Deviation register:** document Goldforge-specific changes that intentionally diverge from upstream, why they exist, affected files/modules, upstream-sync risk, and validation/regression coverage. Update when deviations are integrated; do not invent entries for unimplemented work.

| Deviation ID | Area / files | Intentional Goldforge difference | Reason / decision | Upstream sync risk / mitigation | Status |
|---|---|---|---|---|---|
| DEV-001 | Goldforge documentation and agent governance (`AGENTS.md`, `docs/PRODUCT-VISION.md`, `docs/ROADMAP.md`, `docs/FEATURE-CATALOG.md`, `docs/SCOPE.md`, `docs/DECISIONS.md`, `docs/REPOSITORY-GOVERNANCE.md`, `docs/MILESTONE-0.5-*`, `docs/issues/`, `docs/AGENT-HANDOFF.md`, `docs/WORK-LOG.md`, `docs/ARCHITECTURE.md`, `docs/benchmarks/`) | Goldforge-owned documentation exists on Goldforge branches and is absent from `forge-upstream` | Goldforge product/governance direction lives on Goldforge `develop`/`master`; `forge-upstream` must remain a pure upstream mirror | Low code risk; keep docs in Goldforge-only paths/branches and never commit them to `forge-upstream`. When upstream changes docs, do not overwrite Goldforge governance; reconcile intentionally. | Active on Goldforge branches; not in `forge-upstream` |
| DEV-002 | M0.5 worker/orchestration work on feature branches and PRs | Experimental worker/headless/orchestration changes exist only in unmerged PR branches, not in `forge-upstream` | M0.5 proof-of-concept work; not integrated into `develop` at governance baseline | Not yet an integrated deviation; if integrated later, isolate from shared Forge engine code and record exact files/conflicts here with regression evidence. | Pending integration/review; not in `forge-upstream` |
| DEV-003 | Future Goldforge product changes | Any future removal/adaptation of Forge modules, UI, multiplayer features, or engine hooks | Requires approved audit/issue and regression proof (#22–#26, #32) | Record before/with integration; keep engine changes minimal and test upstream-sync impact. | Not yet implemented/approved |

If a planned deviation has no entry yet, add it before or with the integrating PR rather than hiding it in a merge conflict.

## 7. Documentation and decision maintenance

- **Authoritative documentation map:**
  - Product direction: [`PRODUCT-VISION.md`](PRODUCT-VISION.md) (legacy [`PROJECT-VISION.md`](PROJECT-VISION.md) is a compatibility pointer)
  - Capability classification and unresolved questions: [`FEATURE-CATALOG.md`](FEATURE-CATALOG.md)
  - Scope and Forge capability boundaries: [`SCOPE.md`](SCOPE.md)
  - Proposed milestone sequencing and success criteria: [`ROADMAP.md`](ROADMAP.md)
  - Accepted decisions and proposals: [`DECISIONS.md`](DECISIONS.md)
  - Repository/upstream governance: this document
  - Architecture principles: [`ARCHITECTURE.md`](ARCHITECTURE.md)
  - M0.5 status/backlog and task records: [`MILESTONE-0.5-STATUS.md`](MILESTONE-0.5-STATUS.md), [`MILESTONE-0.5-BACKLOG.md`](MILESTONE-0.5-BACKLOG.md), `docs/issues/`
  - Cross-agent state: [`AGENT-HANDOFF.md`](AGENT-HANDOFF.md)
  - Chronological history: [`WORK-LOG.md`](WORK-LOG.md)
  - Agent rules: [`AGENTS.md`](../AGENTS.md)
- **Conflict handling:** if documents, issues, or owner direction disagree, report the conflict and its sources; accepted decisions in `DECISIONS.md` and explicit owner direction take precedence over speculative proposals. Do not silently choose or rewrite history.
- **Decisions:** record lasting architectural/governance choices in `DECISIONS.md` with an ID and status. Proposals remain labeled as proposals until owner-approved. Do not present architectural approval as implementation approval (for example D-008 SQLite direction).
- **Issues and PRs:** use native GitHub Issues for task tracking; keep Markdown task records synchronized where they remain detailed specifications. Do not close/delete historical issues or create duplicate issues. Link governance docs and record status/evidence/decisions in the relevant issue/PR.
- **Work log/handoff:** update `WORK-LOG.md` and `AGENT-HANDOFF.md` for substantial work sessions with branch, commit SHA, exact commands/tests/environment, results, limitations, blockers, and next steps.
- **Roadmap maintenance:** mark work complete only when acceptance criteria and evidence exist; keep incomplete/pending work visibly incomplete. Revisit monthly sync maintenance and roadmap assumptions as evidence arrives, with owner review.

## 8. Initial issue and PR reconciliation (2026-12-31)

This reconciliation is informational and does not close/reopen issues, change PR bases, or authorize scope. Existing historical trackers were preserved and relevant issues received governance-doc link comments (#1, #2, #4, #21, #25, #29, #32).

| Roadmap area | Existing issues / PRs | Reconciliation notes |
|---|---|---|
| M1 — Foundation and Forge Integration | M0.5 issue/PR trackers (#3, #5, #6, #7, #8, #12, #16, #17, #20–#32, #33–#37); #24 regression; #26 foundation audit; #27 headless proof; #29 sync; #32 upstream risk | Broadly tracked. Some M0.5 specifications (for example M0.5.4 resource inventory, M0.5.5 engine adapter, M0.5.8 local browser service) exist mainly as Markdown task records/PR evidence rather than dedicated native issues; do not duplicate existing PR/issue coverage. Owner decision on adding native trackers is in #41. |
| M2 — Deck Management and Simulation | #1 (deck epic), #4 and #28 (optional local play), #18 (goldfish), #12/#24/#27/#31 (telemetry/regression/headless/workspace), PRs #3/#6/#8/#33–#37 | Tracked, mostly as long-term/M0.5 work; no M2 implementation authorized by governance. #1 is also relevant to M3/M4. |
| M3 — Deck Analysis and Recommendations | #1, #11, #13, #14, #15, #16, #17, #18 | Tracked as research/design or long-term epic; evidence/analysis work depends on M1/M2 foundations. |
| M4 — Recommendation and Optimization Engine | #1, #2, #11, #13, #14, #15, #30 | Tracked; collection-aware work is #2, variant testing #14, statistics #15, AI evaluation #30. No implementation authorized. |
| M5 — Application Experience and Distribution | #4, #10, #28, #31; M0.5.8 task record | UX/reference and local-service/workspace research exist; packaging/installer/updater and final deployment selection lack dedicated native implementation issue. Tracked as future direction/D-003, with governance transition in #41. |
| M6 — Format Expansion and Advanced Capabilities | #9, #19, #20, #30; Forge mode audit/#32 | Research/exploratory only. Additional formats, limited/draft, external sources (Scryfall/Archidekt/Moxfield), and alternate-engine migration are deferred/exploratory and intentionally have no implementation issue yet. |
| Cross-cutting governance / maintenance | #29 (upstream synchronization), #32 (upstream-risk audit), #41 (protection/automation/tracking follow-up; branch roles decided by D-011) | #29 remains the sync/process research tracker and monthly sync record location; #41 is the only new issue created by this reconciliation and now tracks only the remaining follow-up decisions. |

**Obsolete/superseded existing issues:** none identified for closure. Older M0.5 issues/PRs remain historical/in-progress records even where newer designs supersede parts of their proposals (for example M0.5.3 work on PRs #33–#37). Do not close/delete them without owner action.

**Open PRs at audit (all unmerged, bases unchanged):** #3, #6, #7, #8, #33, #34, #35, #36, #37. Governance PR #40 is open to `develop` for review and was not merged during this work.

**Documentation cross-links added to issues:** #1, #2, #4, #21, #25, #29, #32 (governance links and current classification/scope); issue #41 created as proposal. No missing M0.5 tracking gap was duplicated as a new issue.


## Current checkpoint after PR #37 and PR #40 merges (2026-12-31; stale PR #40 status corrected 2027-01-01)

PR #37 was merged into `develop` on 2026-12-31 at merge commit `b192d01260bc03c52894bef0c9cbd2dfea0b9142`. Its revision 3 M0.5.3 orchestration/job-ledger design and D-008 are now part of `develop`. This is a documentation/design integration only; no Gate 1 implementation, SQLite dependency, process controller, snapshot tooling, or runtime changes were authorized.

PR #40 (product vision, roadmap, scope, feature catalog, repository governance, and upstream-reference documentation) was merged into `develop` on 2026-12-31 at merge commit `637ba6c7748e082bcc03b082cb0fcfc2988dc8d6` (head `0ff3b11c817477d1b0d19e1b6beaf8876c42a9cf`). The earlier 2026-12-31 wording in this checkpoint saying PR #40 remained open and awaited review was stale; it was corrected on 2027-01-01 without rewriting the dated historical audit snapshot above or historical work-log entries.

The earlier “Open PRs at audit” list above is a historical snapshot from the governance audit, not the current PR state. At this checkpoint:
- PR #33, #34, #35, and #36 remain open/unmerged (with #36 based on #35).
- PR #37 and PR #40 are closed/merged into `develop`.

The branch roles, upstream mirror, and no-`main` decision remain unchanged. No branch protections/rulesets or upstream-sync automation were enabled.

PR #40's root-level `docs/` files are intended to be the single canonical product/governance document set. Do not maintain a parallel copy under `docs/product/`. PR #38 contains an initial duplicate product-document set and is superseded by PR #40. The owner has already placed the ChatGPT project guidelines in the ChatGPT Project instructions, so a duplicate repository copy is unnecessary. The useful status/reconciliation facts from PR #38 are reflected in this checkpoint and the roadmap; no separate duplicate status report is needed.

