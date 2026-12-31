# Goldforge Product Vision

**Status:** Authoritative product direction (consolidated 2026-12-31 from the existing project vision, roadmap, architecture principles, decisions, and product issues). This document describes direction, not implementation authorization. See [`DECISIONS.md`](DECISIONS.md), [`SCOPE.md`](SCOPE.md), and [`FEATURE-CATALOG.md`](FEATURE-CATALOG.md).

## What Goldforge is

Goldforge is a standalone, Forge-based application for **Magic: The Gathering deck testing, analysis, and evidence-based recommendations**. It uses Card-Forge/forge as its rules engine and card-data foundation, while owning its own product experience, workflows, analysis, experiments, and orchestration.

Goldforge is not another online Magic client and is not intended to replace all of Forge. It focuses on helping players understand how their decks perform, identify measurable weaknesses, test possible changes, and decide which changes to adopt.

## Primary focus

- **Commander first.** Commander is the initial format and testing focus. Architecture should accommodate additional formats later without assuming Commander-specific rules everywhere.
- **Deck testing and recommendations are central.** Automated goldfishing, AI-vs-AI simulation, Commander pods/matchups, controlled deck-variant testing, diagnostics, and recommendations are the core product.
- **Goldfish and AI-opponent simulations.** Goldfishing measures deck consistency and development; full AI-vs-AI games measure matchup performance and card interactions. The two are reported separately and are not treated as interchangeable.
- **Reproducible, configurable experiments.** Runs record immutable deck versions, engine/card-data/artifact identity, AI/controller configuration, seeds, seats, opponents, rules configuration, and experiment settings. Conclusions disclose sample sizes, uncertainty, coverage gaps, and tradeoffs.
- **Evidence-based recommendations.** A suggested card change is a testable hypothesis, not a conclusion. Recommendations should be supported by repeatable experiments and remain under user control. More autonomous optimization is opt-in, constrained by user-defined rules, and never changes a deck without explicit authorization.

## Product principles

1. **Evidence before recommendations.** Suggestions must be supported by repeatable experiments, not popularity, ungrounded model output, or disconnected heuristics.
2. **Rules correctness is foundational.** Forge remains the authoritative game-rules engine unless a separately validated change is justified. Rules/card correctness is evaluated separately from AI quality, throughput, and analytical validity.
3. **Separate responsibilities.** Rules execution, AI decision-making, simulation orchestration, telemetry, deck analysis, optimization, and presentation remain distinct components.
4. **Transparent results.** Reports disclose sample sizes, tested opponents, configurations, uncertainty, known limitations, and tradeoffs. Simulated win rates do not predict human tournament outcomes.
5. **User control.** Users review and approve proposed deck changes. Collection constraints, budgets, locked cards, and optimization autonomy are explicit inputs.
6. **Open, reproducible, local-first.** Prefer open-source components, local execution, reproducible experiments, local user data, and no mandatory paid services.
7. **Format extensibility.** Commander is first; format-specific rules belong behind format-aware boundaries.
8. **Preserve upstream compatibility.** Maintain a clean relationship with upstream Forge so relevant improvements and card data can be reviewed and integrated while Goldforge-specific behavior remains identifiable.

## AI direction

Forge AI is the **initial baseline and fallback**, not an assumed final solution. Goldforge should preserve Forge AI as a benchmark and may improve or replace pilots only after evaluation against repeatable benchmarks, archetype and interaction coverage, decision-quality measures, holdout decks, and regression tests. An independent Goldforge controller boundary is a long-term direction; no replacement of Forge AI is implied by this vision.

## Application and deployment direction

- **Initial product preference:** a polished desktop application with a proper installer is strongly preferred for the initial experience. This is product direction, not a finalized technology or packaging decision.
- **Desktop implementation details:** select the UI technology, runtime boundary, installer, updater strategy, and distribution approach only after the relevant foundation and packaging evidence is reviewed.
- **Browser deployment:** remains exploratory and is not a substitute default for the preferred initial desktop experience.
- **Architecture direction:** keep simulation, analysis, and orchestration separable from presentation. A local service/UI boundary is the preferred direction to evaluate; the final deployment architecture remains unselected until M0.5 evidence is reviewed.
- **Browser deployment:** a potential browser interface remains an **exploratory** direction. It is not an approved commitment and must not be assumed by core design.
- **Local-first data:** user decks, collections, simulations, and results stay local by default. Hosted or remote-worker execution is not required for core functionality and requires separate evaluation and approval.

## Core product capabilities

- Import, validate, organize, version, and compare Commander decks; analyze composition and categories.
- Goldfish decks and simulate two-player and four-player AI games, including Commander pods and representative opponents.
- Run reproducible experiments with configurable conditions and inspect per-game records, diagnostics, and trust/coverage information.
- Generate and evaluate candidate deck variants before recommending changes, with optional collection-aware constraints in the future.
- Present findings through a transparent user workflow that distinguishes observed results, derived metrics, and hypotheses.

Some capabilities above are long-term direction or explicit future epics; see [`FEATURE-CATALOG.md`](FEATURE-CATALOG.md) for status and [`ROADMAP.md`](ROADMAP.md) for proposed sequencing. None is implemented merely because it appears in this vision.

## Boundaries and non-goals

- Human multiplayer hosting/joining, lobbies, matchmaking, chat, remote-player sessions, and UPnP/router automation are **out of scope** for the product. Multi-seat game rules required for Commander pods are preserved.
- Replacing Forge's rules engine before a feasibility review is not an initial goal.
- A general-purpose MTG client, campaign/progression modes, and unrelated Forge product experiences are not Goldforge requirements.
- Automatic changes to a user's deck without clear authorization are prohibited.
- Optimizing solely for one opponent, one matchup, or one aggregate win-rate number is not acceptable.

See [`SCOPE.md`](SCOPE.md) for the detailed product and Forge capability boundaries.
