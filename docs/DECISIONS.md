# Goldforge Decision Log

Record meaningful project decisions here. Add dates, context, alternatives, and consequences as decisions are made.

## D-001 — Use Forge as the foundation

**Status:** Accepted

Goldforge will be based on a fork of Card-Forge/forge. Forge provides the initial rules engine, card implementation, and AI baseline.

**Consequence:** Maintain awareness of upstream changes and preserve attribution/licensing obligations. Avoid unnecessary divergence from upstream.

## D-002 — Commander first, formats later

**Status:** Accepted

Commander is the initial product and testing focus. Architecture should accommodate additional formats without assuming Commander-specific rules apply everywhere.

## D-003 — Desktop target; browser remains open

**Status:** Accepted direction; implementation undecided

A desktop application with a proper installer is a target. A browser-based version is also desirable. Select the concrete deployment architecture after the M0 feasibility review.

## D-004 — Multiple optimization autonomy levels

**Status:** Accepted

Support assisted recommendations, experimental variant testing, and opt-in autonomous optimization. Recommendations should be backed by measured experiments, and applying changes remains under user control unless explicitly configured otherwise.

## D-005 — Forge AI is the baseline, not the end state

**Status:** Accepted

Evaluate Forge AI first, then pursue improvements. Compare new AI versions against Forge AI using repeatable benchmarks, archetype coverage, decision-quality measures, holdout decks, and regression testing.

## D-006 — Separate rules, AI, simulation, and optimization

**Status:** Accepted architectural principle

Keep the rules engine, AI decision layer, simulation runner, telemetry/evaluation, deck analysis, and optimization logically separate.

## D-007 — Documentation-first start

**Status:** Accepted

Establish project vision, roadmap, architecture principles, and benchmark plan before changing Forge behavior. The initial documentation should live in the Goldforge fork and be developed on a dedicated branch.

## D-008 — SQLite as the authoritative orchestration ledger direction

**Status:** Accepted architectural direction (2026-12-31); implementation and dependency/packaging not approved

**Context:** The M0.5.3 orchestration design and feasibility audit (PR #37, `docs/architecture/m0.5.3-orchestration-and-job-ledger.md`, revision 3; GitHub issues #27 and #31) evaluated durable accounting for the current single-request `forge-worker` and found that result/state/event atomicity and acceptance authority should not be hand-built in loose files. The owner approved SQLite as the architectural direction for the authoritative orchestration ledger and accepted-result store.

**Decision:** Use a local embedded SQLite database as the authoritative orchestration ledger and accepted-result store. Jobs, attempts, lifecycle state/events, immutable job specifications/fingerprints, accepted-result records, acknowledgements, conflicts/quarantine metadata, and provenance/evidence references live in SQLite. Bounded accepted-result JSON and its checksum are stored inline in SQLite; the database is the authoritative acceptance boundary, and a filesystem file alone is never the sole authoritative completed result. Large evidence/snapshots/logs, diagnostic artifacts, quarantine material, and backups remain on the local filesystem and are published/referenced by checksum, not treated as part of an atomic SQLite transaction. The runtime database and evidence must reside on a local filesystem outside OneDrive, cloud synchronization, and network shares.

**Approval limits:** This decision approves only the architectural direction. It does **not** approve or add a SQLite JDBC dependency, vendor, version, native library, packaging, shading, extraction location, SLF4J/binding choice, or license/notice approach; does not prove runtime/Windows compatibility, WAL/locking/backup/restore behavior, or power-loss durability; and does not authorize implementation of the supervisor, ledger, schema, resource-snapshot store, process controller, worker-protocol change, or any code/dependency change. Those require separate explicit approvals and Gate 1/Gate 2 validation as described in the design document. All other design recommendations remain proposals.

**Consequences:** Gate 1 must validate the ledger/state-machine and SQLite/filesystem adapters with fakes and persistence-boundary failure injection before Gate 2 integrates the real `forge-worker`; the defects/limits of native driver loading on managed Windows hosts (Application Control/antivirus) and quiescent online backup/restore must be tested before approval. The `forge-worker` contract remains unchanged.

## D-009 — Clean upstream reference branch separate from Goldforge development and releases

**Status:** Accepted governance direction (2026-12-31)

**Context:** Goldforge needs a stable way to inspect and synchronize with Card-Forge/forge without mixing upstream history with Goldforge product work. Current repository reality differs from the target branch model: `forge-upstream` was created as a clean mirror, `develop` is the active Goldforge integration branch, `master` is the current GitHub default branch with Goldforge-specific documentation commits, and `main` does not exist.

**Decision:** Maintain `forge-upstream` as an exact mirror of the verified upstream `Card-Forge/forge` default branch (`master` at verification time), containing no Goldforge-specific commits or modifications. Goldforge development happens through focused branches and PRs integrated into `develop`. Eventual Goldforge stable releases target `main`, which is **not created** at this time; creating it or changing the default branch requires a separate explicit owner decision and migration plan preserving existing branches, tags, PR bases, and history. `forge-upstream` is never a PR base, integration branch, or release source. Synchronizing or comparing `forge-upstream` never automatically merges changes into `develop`, `master`, `main`, or any release.

**Consequences:** Upstream changes are reviewed and integrated selectively on reviewed upstream-integration branches with compatibility/regression tests and documented deviations. Existing PRs, feature branches, tags, and history are preserved. The unresolved `master`/`main` discrepancy remains recorded in [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md) rather than silently changed.

## D-010 — Monthly upstream synchronization with manual baseline and gated automation

**Status:** Accepted governance direction (2026-12-31); automation not enabled

**Context:** Upstream Forge updates engine behavior, card scripts, card data, resources, and build tooling that Goldforge depends on. Blind merging risks carrying unrelated Forge product features, breaking Goldforge boundaries, or hiding conflicts.

**Decision:** Review upstream Forge changes on a monthly target cadence, aligned with upstream releases and important changes; update the clean `forge-upstream` reference branch when appropriate (recording branch/SHA/tag/date and verification), then review relevance and integrate selected changes through a focused upstream-integration branch, compatibility/regression tests, documented deviations/exclusions/conflicts, and a reviewed PR to `develop`. A monthly sync does not require a Goldforge release and may be deferred after review. Automated GitHub Actions synchronization is **not enabled** under current repository conditions (read-only default workflow token, no branch protections/rulesets, default branch transition unresolved, untested live behavior); the documented manual procedure is authoritative for now. Any future automation must update only `forge-upstream`, never auto-merge into `develop`/`main`/`master`, use least privilege with no secrets, fail closed on verification errors, and require explicit owner approval of permissions/protections/default-branch setup.

**Consequences:** Synchronization and integration remain auditable and reversible. The manual procedure, verification record, deviation register, and automation requirements are maintained in [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md); recurring sync work is tracked with issue #29 and upstream-risk audit #32. Automation follow-up requires repository governance and owner decisions before implementation.


## D-011 — Three-branch Goldforge repository model

**Status:** Approved (2026-12-31)

**Context:** The repository governance proposal identified a possible migration from `master` to `main`. The owner confirmed that keeping `master` is preferred and that Goldforge needs distinct enduring branches for production, testing, and upstream reference.

**Decision:** Keep `master` as the GitHub default branch and designate it as the Goldforge production/release branch. Use `develop` as the active testing and integration branch; changes are validated there before a separately approved promotion to `master`. Maintain `forge-upstream` as the clean, exact mirror of upstream `Card-Forge/forge`, reference-only and never a Goldforge development, integration, or release branch. No `main` branch creation or migration is planned.

**Approval limits and consequences:** This decision establishes branch responsibilities; it does not authorize a release, merge, branch protection change, workflow/automation change, or destructive history operation. Existing PRs, branch heads/bases, tags, and history remain unchanged. A merge to `develop` or passing tests does not automatically authorize production promotion. Branch protection/ruleset policy and upstream-sync automation remain separate owner decisions.
