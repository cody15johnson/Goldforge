# Goldforge — Project Vision

## Purpose

Goldforge is a Commander-first, simulation-driven Magic: The Gathering deck analysis, testing, and optimization platform built on the open-source Forge rules engine.

The project aims to help players understand how their decks perform, identify measurable weaknesses, test possible improvements, and decide which changes to adopt. It is not intended to be another online Magic client.

## Product principles

1. **Evidence before recommendations.** Suggestions must be supported by repeatable experiments, not popularity or an ungrounded language-model opinion.
2. **Rules correctness is foundational.** Forge remains the authoritative game-rules engine unless a separately validated change is justified.
3. **Separate responsibilities.** Rules execution, AI decision-making, simulation orchestration, deck analysis, and optimization should remain distinct components.
4. **Transparent results.** Reports should disclose sample sizes, tested opponents, configurations, uncertainty, and tradeoffs.
5. **User control.** Users can review and approve proposed changes. More autonomous optimization is configurable and constrained by user-defined rules.
6. **Open and reproducible.** Prefer open-source components, local execution, reproducible experiments, and no mandatory paid services.
7. **Format extensibility.** Commander is the initial focus; architecture should permit additional formats later.

## Initial product capabilities

- Import and validate Commander decklists.
- Analyze card roles, mana curve, mana sources, interaction, draw, ramp, protection, synergy, and win conditions.
- Goldfish decks to measure consistency and development.
- Simulate decks against AI opponents and representative archetypes.
- Compare deck versions under controlled experimental conditions.
- Generate candidate card substitutions and test variants before recommending them.
- Provide assisted, experimental, and autonomous optimization modes with explicit user constraints.

## AI direction

Forge AI is the initial baseline, not an assumed final solution. Goldforge will evaluate improvements to Forge's AI and may investigate complementary decision-making approaches. Any replacement or enhancement must be measured against Forge AI using controlled benchmarks, archetype coverage, decision-quality evaluation, holdout decks, and regression tests.

## Interfaces and deployment

A desktop application with a proper installer is a target. A browser-based interface is also desirable. The interface and deployment model will be selected after evaluating local simulation, packaging, resource use, and service boundaries. Core simulation and analysis capabilities should not be tightly coupled to one UI.

## Non-goals for the initial milestone

- Replacing Forge's rules engine before a feasibility review.
- Claiming that simulated win rates predict human tournament outcomes.
- Automatically changing a user's deck without clear authorization.
- Optimizing solely for one opponent, one matchup, or one aggregate win-rate number.
