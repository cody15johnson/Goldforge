# Goldforge Roadmap

**Status:** Target roadmap; no delivery dates are committed  
**Last reconciled:** 2026-12-31

## Roadmap rules

- This roadmap describes intended sequencing, not authorization to implement every listed capability.
- A GitHub issue may be research-only or proof-of-concept-only. Its existence does not authorize broader implementation.
- Milestones advance only when their dependencies and acceptance gates are reviewed.
- No public Goldforge release is required for every upstream Forge synchronization.
- The current technical work is foundation-first: understand the required capabilities and upstream friction before fixing the extraction boundary.

## Milestone 1 — Foundation and Forge integration

**Objective:** Establish a maintainable Forge-derived foundation that can support Goldforge's core workflows without carrying unrelated Forge application modes by default.

**Intended capabilities and work**
- Reconcile the current headless runner baseline and result classification.
- Complete read-only dependency/resource/build/runtime audit.
- Map Goldforge capabilities to concrete Forge integration points and recurring upstream conflict surfaces.
- Decide, based on evidence, what to preserve, extract, adapt, replace, exclude, or defer.
- Prove headless seeded two-player and four-player Commander simulation without normal Forge desktop startup.
- Evaluate whether optional local human-versus-AI play can share the same foundation.
- Prototype upstream synchronization across engine code, card data/scripts/formats, and artwork metadata/resources as separate channels.
- Preserve rules/card scripts, AI controllers, deck loading, diagnostics, and regression infrastructure needed by downstream work.

**Existing tracking / evidence**
- Epic #25 — Goldforge-focused foundation extraction and sequencing.
- #26 — read-only minimum-foundation dependency/resource/build/runtime audit.
- #32 — capability-to-Forge integration and upstream update-risk audit.
- #27 — headless Commander proof of concept.
- #28 — optional local human-vs-AI foundation proof.
- #29 — upstream synchronization proof of concept.
- #5 and PR #6 — M0.5.1 runner classification follow-up; current historical context records the fix branch/commit and test evidence, but merge status must be checked before treating it as integrated.
- PR #37 — M0.5.3 orchestration design revision 2 was reported open/unmerged at head `614d685f4d2` in the latest project update. This status is historical context, not a live revalidation in this document.

**Dependencies**
- Combined findings from #26 and #32 must be reviewed before the minimum foundation boundary is frozen.
- Existing runner correctness must be reconciled before relying on simulation outputs.
- Rules/card behavior, test fixtures, AI, and required resources must remain available.
- Licensing and provenance review must inform any redistribution or packaging decisions.

**Definition of success**
- A documented, evidence-backed responsibility boundary exists between Goldforge-owned application/services and Forge-derived engine/runtime.
- The required headless simulation path is proven with correct result classification and documented reproducibility limits.
- The optional local-play path has a documented proof or explicit defer decision.
- Upstream synchronization is demonstrated as a controlled, reviewable process, not a blind merge.
- Regression gates protect retained rules, cards, AI, deck loading, and simulation behavior.

**Major risks**
- Hidden GUI/resource initialization dependencies.
- Shared Forge files requiring repeated Goldforge patches.
- Incorrect or incomplete run outcomes being mistaken for valid evidence.
- Card-data, artwork, and software licensing/provenance being conflated.
- Premature extraction creating avoidable maintenance cost.

**Completion gate**
Do not declare this milestone complete until the audit findings are reconciled, the required execution path(s) are proven, upstream maintenance is demonstrated at prototype level, and the user reviews the proposed foundation boundary. Passing one headless test alone is insufficient.

## Milestone 2 — Deck management and simulation

**Objective:** Deliver the core deck-to-experiment workflow on top of the proven foundation.

**Intended capabilities**
- Dedicated deck library.
- Deck import, validation, serialization, and immutable version snapshots.
- Goldforge-owned deck editor or substantially redesigned editor experience; do not rely exclusively on Forge's existing UI.
- Commander-first deck rules and validation.
- Goldfish tests.
- Two-player AI-opponent tests.
- Four-player Commander pods with AI-controlled seats.
- Configurable simulation scenarios and test parameters.
- Repeatable runs with recorded seeds and provenance.
- Run/batch lifecycle, cancellation, timeout, cleanup, bounded concurrency, and partial-result retention.
- Simulation history and comparisons.
- Optional local human-vs-AI playtest if the foundation proof supports it and the user confirms its place in scope.

**Existing tracking**
- #1 — deck management/editor work (coordinate its current scope and state before implementation).
- #27 — headless execution proof.
- #28 — optional local play proof.
- #31 — simulation run workspace and resource-aware orchestration design.
- #24 — simulation/foundation regression protection.
- #12 — structured game telemetry; #14–#18 cover experiments, statistics, rules correctness, trust/coverage, and goldfish analysis.

**Dependencies**
- Milestone 1 foundation and runner correctness.
- Stable deck identity/versioning and immutable run inputs.
- Agreed run lifecycle and persistence design.
- Proven event/telemetry access sufficient for result interpretation.

**Definition of success**
- A user can import and validate a Commander deck, save a version, launch supported test types, observe progress, cancel safely, and inspect retained results.
- Results are linked to the exact deck version, engine/card-data build, configuration, AI profile, seed, and scenario.
- Failed, timed-out, incomplete, and successful runs remain distinguishable.
- The ordinary workflow is usable without requiring knowledge of Forge's internal tooling.

**Major risks**
- Deck/version identity drift.
- Simulation process and UI lifecycle coupling.
- Resource exhaustion from unbounded parallelism.
- Misleading reproducibility claims where nondeterminism remains.
- Overloading the initial UI with technical telemetry.

**Completion gate**
The deck-to-run workflow, supported simulation modes, provenance, failure semantics, and regression coverage must be demonstrated end to end. Optional local play is not a blocker unless explicitly promoted to a required capability.

## Milestone 3 — Deck analysis and recommendations

**Objective:** Turn simulation output into understandable, appropriately qualified deck diagnostics.

**Intended capabilities**
- Draw consistency and opening-hand analysis.
- Mana curve, land, color, and mana availability analysis.
- Ramp, removal, interaction, and card-advantage analysis.
- Detection of potential functional gaps and redundant roles.
- Card-level and deck-level diagnostics linked to evidence.
- Matchup analysis and multi-seat Commander result summaries.
- Statistical performance reporting with sample size, uncertainty, and coverage caveats.
- Distinguish rules correctness, card coverage, AI quality, and deck performance.

**Existing tracking**
- #12–#18 and #30–#31 provide design/research tracking for telemetry, diagnostics, experiments, statistics, correctness, trust, goldfish consistency, AI evaluation, and run orchestration. Their current issue status and acceptance evidence should be checked before declaring any capability complete.

**Dependencies**
- Stable run provenance and structured telemetry.
- Adequate rules/card-interaction test coverage.
- Coverage and calibration reporting.
- Statistical safeguards and scenario definitions.
- Usable result navigation and history.

**Definition of success**
- Users can see what a metric means, which runs support it, and what it cannot establish.
- Diagnostics link to representative evidence rather than unsupported assertions.
- Matchup and multiplayer conclusions are appropriately qualified.
- Deck analysis does not treat poor AI policy or unsupported card behavior as deck weakness.

**Major risks**
- Overinterpreting noisy or biased simulations.
- Incomplete card/rules coverage.
- Confounding opponent AI quality with deck quality.
- Metrics that are technically computable but not useful to players.

**Completion gate**
A reviewed set of metrics and diagnostics must be validated against representative fixtures, coverage limitations, and user-facing explanations. Statistical and rules-correctness safeguards must be in place before strong claims are made.

## Milestone 4 — Recommendation and optimization engine

**Objective:** Generate candidate deck improvements and test them before presenting them as recommendations.

**Intended capabilities**
- User-approved deck modifications only.
- Generate candidate variants without changing the source deck.
- Run controlled comparisons, including matched-seed/paired experiments where valid.
- Evaluate card substitutions and role-level adjustments.
- Explain expected benefits, trade-offs, and uncertainty.
- Card-specific suggestions grounded in simulation and deck context.
- Optional collection-aware filtering so users can restrict suggestions to cards they own.
- Keep recommendation rationale and supporting run provenance available for review.

**Potential external data**
- Scryfall, Archidekt, and Moxfield are possible public data sources to evaluate. No integration, access method, or service dependency is approved by this roadmap entry alone.

**Dependencies**
- Milestone 3 diagnostics and trustworthy comparisons.
- Variant identity and immutable snapshots.
- Statistical safeguards and candidate evaluation budget.
- User review/approval interaction.
- Card identity and data-source policy.

**Definition of success**
- Every recommendation identifies the tested candidate, baseline, scenario, sample, evidence, expected trade-offs, and uncertainty.
- The user can accept, reject, or further test a suggestion.
- The original deck is never silently changed.
- Recommendations are reproducible enough to audit and are not presented as guarantees.

**Major risks**
- Search/optimization overfitting to a narrow test set.
- High simulation cost.
- Recommendations exploiting AI weaknesses or rules/coverage gaps.
- External data source reliability, terms, or availability.

**Completion gate**
Recommendations must demonstrate repeatable value against baseline decks and scenarios, with explicit uncertainty and no automatic mutation of user decks.

## Milestone 5 — Application experience and distribution

**Objective:** Package the proven workflows into a polished, maintainable application.

**Intended capabilities**
- Desktop application shell and installer (preferred initial direction).
- Clear deck library, editor, simulation workspace, analytics, and recommendation navigation.
- Accessible, responsive information presentation that avoids unnecessary density.
- Auto-update mechanism for Goldforge application releases.
- Controlled Forge-derived update assistant, separate from the user-facing Goldforge release process.
- Local resource management and cache behavior.
- Collection management if the collection-aware recommendation capability is approved for this milestone.
- Evaluate browser deployment only after runtime, performance, packaging, and cost evidence is available.

**Dependencies**
- Stable foundation and update-channel design.
- Mature deck/run/result workflows.
- Licensing and artwork/data distribution review.
- Installer, update, rollback, and migration strategy.
- User experience testing.

**Definition of success**
- A new user can install and update Goldforge, import a deck, run tests, and understand results without manual development setup.
- Application and engine/card-data update failures are recoverable and clearly reported.
- No update is silently promoted from an unreviewed upstream change.

**Major risks**
- Desktop packaging and runtime compatibility.
- Auto-update integrity and rollback.
- Card-art/data rights and distribution restrictions.
- Premature commitment to browser or hosted infrastructure.

**Completion gate**
A release candidate must pass installation, upgrade, rollback, data migration, simulation regression, and user-workflow tests. Release requires explicit user authorization.

## Milestone 6 — Format expansion and advanced capabilities

**Objective:** Expand beyond the initial Commander workflow when the core product is reliable.

**Potential capabilities**
- Additional constructed formats and format-specific validation.
- Expanded matchup, gauntlet, and tournament analysis.
- More capable AI opponents and richer opponent modeling.
- Additional scenario authoring and advanced experiment controls.
- Optional hosted or browser-based execution if justified.
- Further public card/deck data integrations.
- Other capabilities approved through product review.

**Dependencies**
- Stable core workflows and evidence quality.
- Format-specific legality and card-data support.
- AI evaluation framework and sufficient benchmark suites.
- Demonstrated demand and cost/maintenance analysis.

**Definition of success**
- New formats and advanced modes meet the same trust, provenance, usability, and regression standards as Commander.
- AI improvements are demonstrated against baselines on representative tasks.
- Added complexity does not undermine the primary deck-testing workflow.

**Major risks**
- Expanding before the Commander workflow is dependable.
- Format-specific rules/data complexity.
- AI evaluation gaps.
- Hosted infrastructure cost and operational burden.

**Completion gate**
Each expansion requires a user-approved scope proposal, a defined validation plan, and evidence that the core experience remains reliable.

## Continuous objective — Upstream Forge maintenance

This objective runs alongside the milestones.

- Maintain a clean reference branch synchronized with upstream Forge.
- Keep the reference branch separate from Goldforge development/integration and release branches.
- Target monthly synchronization, preferably aligned with Forge major releases; this is a target cadence, not a deadline or guarantee.
- Review and classify upstream changes before selecting anything for Goldforge integration.
- Treat engine code, card data/scripts/formats, and artwork metadata/assets as distinct update channels.
- Run compatibility, build, rules/card, simulation, and relevant UI regression tests.
- Record conflicts, Goldforge patches, provenance, and rejected/deferred upstream changes.
- Require human review for conflicts and any production promotion.
- Do not require a public Goldforge release every time the reference branch is synchronized.

**Existing tracking:** #29 is the upstream synchronization proof of concept; #32 assesses capability-level upstream update friction. The exact branch names and current synchronization state must be verified in the repository before being documented as facts.

## Historical milestone note: M0.5 orchestration

M0.5 worker/orchestration work belongs under Milestone 1's foundation and simulation-execution groundwork. It is not a separate product milestone and does not by itself establish the finished simulation workspace.

The latest project context reports:
- M0.5.1 headless runner classification work on branch `fix/m05-headless-result-classification`, commit `456cdf4de2d64a3e8ce2b85de1046550dbc94b74`, PR #6 open/unmerged at the time reported; tests covered timeout/draw classification and invalid-input/execution-failure exit codes.
- M0.5.3 orchestration design revision 2 reported on PR #37, open/unmerged at head `614d685f4d2`, with refinement notes associated with issues #27 and #32.
- SQLite was approved as the architectural direction for the M0.5.3 authoritative orchestration ledger and accepted-result store. That approval does not establish completed implementation, validated dependency packaging, runtime durability, or authorization to merge/deploy.

These statuses are historical reports from project context. Revalidate live GitHub state and local repository evidence before acting on them.