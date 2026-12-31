# Goldforge Roadmap

This roadmap is directional. Milestones should be refined into scoped issues after the relevant feasibility work. No milestone implies permission to make broad changes to Forge before review.

## M0 — Forge feasibility and architecture audit

- Pin and record the starting Forge revision.
- Build and run Forge headlessly from a clean environment.
- Verify repeatable Commander simulation, including multiplayer pods if supported.
- Determine what game results and per-turn/per-decision state can be captured.
- Map Forge AI architecture, extension points, and known limitations.
- Assess how to run baseline and experimental AI implementations side by side.
- Review build, test, packaging, and contribution workflows.
- Recommend desktop/browser architecture based on evidence.
- Record risks, constraints, and a proposed technical architecture.

**Exit criteria:** A reviewed feasibility report, reproducible baseline run, documented integration approach, and prioritized implementation plan.

## M0.5 — Architecture proof of concept

Convert the source-level M0 audit into runtime evidence before committing to broad implementation or hosted infrastructure.

- M0.5.1 — Clean headless simulation baseline.
- M0.5.2 — Commander performance and resource benchmark.
- M0.5.3 — Isolated workers, concurrency, and recovery.
- M0.5.4 — Forge runtime resource inventory and update boundaries.
- M0.5.5 — Goldforge-owned engine/session adapter.
- M0.5.6 — Structured experiment, game, event, and decision telemetry.
- M0.5.7 — Independent Goldforge AI controller integration seam.
- M0.5.8 — Local browser service, security, and packaging evaluation.

**Exit criteria:** Reproducible runtime baseline, measured local throughput/resource use, demonstrated worker and adapter feasibility, documented resource dependencies, telemetry proof, AI controller seam proof, and a deployment recommendation grounded in measurements.

Task definitions: `docs/MILESTONE-0.5-BACKLOG.md` and `docs/issues/`. GitHub Issues are enabled; use the linked native issues as the active task trackers and retain the Markdown records as repository documentation.

## M1 — Deck ingestion and static analysis

- Import Forge deck files and common text decklists.
- Validate Commander deck construction and legality against a defined card-data source.
- Establish card identity, printing, oracle-text, and metadata handling.
- Classify card roles with confidence/provenance rather than treating roles as mutually exclusive.
- Report curve, mana sources, ramp, draw, interaction, board wipes, protection, recursion, tutors, and win conditions.
- Persist deck versions and analysis snapshots.

## M2 — Simulation and benchmark infrastructure

- Build a repeatable experiment runner around Forge.
- Support goldfish and Commander matchup experiments.
- Establish a curated archetype and benchmark-deck library.
- Capture game outcomes, turn-level metrics, and decision traces where technically feasible.
- Control and record seeds, player positions, pod composition, rules/configuration, AI version, and deck versions.
- Store raw results and derived metrics.
- Report sample sizes and uncertainty; distinguish goldfish, AI matchup, and other measures.

## M3 — Improved AI

- Establish Forge AI baseline results before tuning.
- Improve strategic sequencing, threat assessment, removal, combat, resource management, mulligans, synergy awareness, and multiplayer behavior.
- Explore archetype-aware profiles and alternative decision approaches.
- Evaluate every change against the benchmark suite.
- Maintain holdout decks and regression gates.

## M4 — Evidence-based recommendations

- Detect structural weaknesses from deck analysis and simulation.
- Generate candidate substitutions using validated card data.
- Test single-card changes and selected combinations.
- Explain expected benefits, observed results, matchup-specific tradeoffs, and confidence.
- Let users approve or reject recommendations.

## M5 — Experimental and autonomous optimization

- Generate constrained deck variants.
- Compare variants across a balanced opponent portfolio.
- Support user-defined locked cards, budget, strategy, and deckbuilding constraints.
- Provide assisted, experimental, and autonomous modes.
- Prevent overfitting to a narrow benchmark.

## M6 — Product packaging and format expansion

- Deliver desktop packaging and installer.
- Evaluate and deliver browser deployment.
- Improve onboarding, experiment management, and reporting UX.
- Add formats beyond Commander using format-specific validation and test suites.

## Future product epics — Deck Management and Collection

These are approved long-term product directions, not active implementation work. They must not interrupt M0.5 or be treated as authorization for the local coding agent to begin implementation. Refine and prioritize them after the architecture proof-of-concept and prerequisite foundations are established.

### Deck Management & Editor — [Epic #1](https://github.com/cody15johnson/Goldforge/issues/1)

- Provide a dedicated workspace to create, edit, validate, organize, import, and export decks.
- Show live composition analysis such as mana curve, color distribution, land/mana sources, card types, and role coverage.
- Preserve deck identities, immutable versions, and branching variants.
- Let users submit any saved deck version for analysis and simulation, whether or not they accept Goldforge recommendations.
- Compare manually edited, recommendation-derived, and baseline variants under comparable experiment settings.
- Ensure every simulation references the exact immutable deck snapshot and experiment configuration that produced it.

### Player Collection Management — [Epic #2](https://github.com/cody15johnson/Goldforge/issues/2)

- Track owned cards and quantities, with import/export and collection browsing.
- Distinguish canonical gameplay card identity from printing-level details.
- Model **owned**, **allocated/reserved**, and **available** quantities separately to avoid double-allocating copies across decks.
- Make collection constraints optional and explicit in deck building, recommendations, and optimization.
- Support owned-cards-only and owned-cards-first recommendation modes, alongside unrestricted theoretical recommendations.
- Snapshot/version collection state when it affects a recommendation or experiment so results remain reproducible.

### Interactive Gameplay — [Epic #4](https://github.com/cody15johnson/Goldforge/issues/4)

- Explore retaining/adapting Forge's interactive gameplay experience so users can play saved deck versions against bots and, where feasible, other players.
- Treat interactive play as complementary to automated simulation: it helps users experience sequencing, decision-making, interaction, and the feel of deck changes.
- Evaluate reuse of Forge desktop/web gameplay UI and supporting services rather than assuming a wholesale rewrite or unchanged retention.
- Separate gameplay UI modernization from retaining mature gameplay functionality; the existing Forge deck editor may be feature-rich but still require substantial UX work.
- Investigate local play first, with human multiplayer modes (hot-seat, LAN, online) evaluated separately for feasibility, privacy, and security.
- Link user-initiated games to immutable deck versions and engine/data versions where appropriate.
- This is a long-term exploration, not an M0.5 implementation task. Revisit after engine/resource boundaries, AI controller integration, and local browser/packaging proofs.

### Shared design principles

- Deck editing and collection management are separate capabilities with an intentional integration point.
- Collection restrictions are composable optimization constraints, not hard-coded assumptions in the recommendation engine.
- Keep user data local by default and avoid mandatory paid services.
- The editor must be able to submit user-authored changes directly to simulation; recommendations are optional.
- Neither epic is part of M0.5. Revisit implementation sequencing after the engine, deck ingestion, card identity, and experiment/versioning foundations are proven.

## Cross-cutting requirements

- Preserve upstream Forge attribution, licensing, and contribution boundaries.
- Keep rules-engine modifications isolated and justified.
- Automate tests and reproducible benchmark runs.
- Document known simulation and AI limitations.
- Avoid mandatory paid services in the initial architecture.
