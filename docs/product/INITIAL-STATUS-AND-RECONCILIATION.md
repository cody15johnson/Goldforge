# Goldforge Initial Status and Reconciliation Report

**As of:** 2026-12-31  
**Purpose:** Reconcile established product direction, visible GitHub tracking, and known open questions. This report does not create or modify GitHub issues.

## Established direction

- Goldforge is a standalone application based on a fork of MTG Forge; it is not intended to replace Forge.
- Primary focus: deck testing, analysis, and evidence-based recommendations.
- Commander is the initial format.
- Goldfish and AI-opponent simulation are foundational; four-player AI Commander pods matter.
- Forge AI is the initial fallback. Better AI is a long-term goal and must be evaluated against explicit baselines.
- Deck recommendations should be evidence-backed, tested through candidate variants where feasible, and user-approved before modifying a deck.
- Desktop-first is strongly preferred; browser deployment remains unresolved.
- A clean upstream Forge reference branch must remain separate from Goldforge development/integration and release branches.
- Monthly upstream synchronization is a target, not a committed deadline. Upstream sync does not require a Goldforge public release.
- SQLite is approved for the M0.5.3 authoritative orchestration ledger and accepted-result store as an architectural direction only; packaging, implementation, and durability remain to be validated.

## Existing GitHub tracking that appears adequate

The following records were directly retrieved from `cody15johnson/Goldforge` during this reconciliation:

| Issue / PR | Current retrieved status | Role |
|---|---|---|
| #25 | Open | Foundation extraction epic and staged sequencing. |
| #26 | Open | Read-only minimum-foundation dependency/resource/build/runtime audit. |
| #27 | Open | Headless Commander foundation proof of concept. |
| #29 | Open | Upstream synchronization proof of concept, including separate update channels. |
| #31 | Open | Simulation run workspace/progress/resource-aware orchestration design. Explicitly design/research, not implementation authorization. |
| #32 | Open | Capability-to-Forge integration and upstream update-risk audit. |
| #5 | Open | M0.5.1 runner result-classification follow-up. |
| #24 | Open | Regression protection for simulation and optional local solo testing. |

Issue #25 already coordinates #26–#32 and related work (#12–#18, #20, #24, #28, #30, #31). Avoid creating duplicate umbrella tickets for these subjects without first checking the existing issue bodies and latest comments.

Historical project context reports:
- PR #6 carried the M0.5.1 headless result-classification fix on branch `fix/m05-headless-result-classification`, commit `456cdf4de2d64a3e8ce2b85de1046550dbc94b74`, open/unmerged at the time reported.
- PR #37 carried M0.5.3 orchestration design revision 2, open/unmerged at head `614d685f4d2`, with refinement notes appended to #27 and #32.
These two PR states were not independently revalidated in the current reconciliation. Verify them before relying on their present status.

## Gaps / likely follow-up issue needs

No new issues are recommended immediately. The foundation epic and linked issues already cover the major current architecture gates. After #26 and #32 are reviewed together, check whether the following need distinct tickets or can be handled within existing work:

1. Licensing/provenance review for software, card data, and artwork distribution.
2. Explicit SQLite runtime durability and packaging validation, if not already covered by the M0.5.3 implementation/design tickets.
3. A product-level UX validation task for the deck-to-test-to-results workflow, if no existing issue adequately owns it.
4. A dedicated installer/update/rollback task when Milestone 5 becomes actionable.
5. AI benchmark corpus and acceptance thresholds after #30's evaluation framework is reviewed.

Do not create these until existing issue bodies, comments, and project documentation have been checked for coverage.

## Conflicts and ambiguities

- **Forge UI vs Goldforge UI:** The product should have a Goldforge-owned experience, but some Forge GUI-layer dependencies may be necessary for resources or optional local play. The exact preserve/extract/adapt/replace boundary is unresolved pending #26/#32.
- **Optional local human-vs-AI play:** Preserve its useful capabilities during investigation; whether it belongs in the initial product remains dependent on #28 and user review.
- **Desktop vs browser:** Desktop is preferred, but the runtime/UI audit must inform the final technology and packaging decision.
- **SQLite:** Architectural direction is approved for the M0.5.3 orchestration ledger and accepted-result store; implementation and operational suitability are not thereby established.
- **Upstream sync:** Monthly is a target cadence. Exact branch names, ref strategy, automation level, and current synchronization state require repository verification and #29 evidence.
- **AI quality:** Forge AI is the initial fallback, not a quality guarantee. Improved AI remains a long-term goal requiring explicit comparative evaluation.

## Features needing placement/confirmation

- Collection tracking: planned capability; release placement unresolved.
- Scryfall, Archidekt, and Moxfield integrations: exploratory.
- Browser deployment and hosted execution: exploratory; not core prerequisites.
- Tournament/gauntlet analysis and broader formats: future expansion after Commander.
- Optional local solo play: preserve/evaluate; initial-release status unresolved.

## Unresolved architecture decisions

- Final Goldforge-owned vs Forge-derived module boundary.
- Whether headless simulation can avoid normal Forge desktop startup with a narrow adapter boundary.
- Whether local solo play can share the same foundation without carrying excessive UI/runtime dependencies.
- Event/telemetry hooks, deterministic seed/replay contract, AI policy instrumentation, and test fixture boundaries.
- Upstream synchronization model and recurring conflict mitigation.
- SQLite dependency packaging, crash recovery, transaction behavior, backup/restore, schema migration, and runtime durability.
- Final desktop UI technology and browser feasibility.
- Software/card-data/artwork licensing and distribution constraints.

## Recommended next steps

1. Finish and review #26 and #32 together; do not freeze the foundation boundary before that review.
2. Revalidate #5/#6 and #37 state, branch/commit targets, review status, and test evidence.
3. Resolve the remaining M0.5.3 orchestration design questions and verify SQLite operational requirements separately from the architectural choice.
4. Use the combined audit to scope #27 and #28 narrowly, preserving the current runner and useful Forge capabilities until replacement proofs pass.
5. Run #29 as a controlled synchronization prototype with separate engine, card-data, and artwork channels.
6. Update the roadmap and decision register only when evidence or an explicit user decision changes the current state.
7. Avoid new umbrella tickets until the existing linked issue network is reviewed for genuine gaps.