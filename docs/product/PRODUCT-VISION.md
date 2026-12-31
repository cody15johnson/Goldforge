# Goldforge Product Vision

**Status:** Working product foundation  
**Last reconciled:** 2026-12-31  
**Authority:** User-approved direction is distinguished from preferred direction and future intent throughout this document.

## 1. Product definition

Goldforge is a standalone Magic: The Gathering deck-testing, simulation, analysis, and recommendation application built on a selectively maintained fork of MTG Forge.

Goldforge is not intended to replace MTG Forge or become a wholesale reimplementation of it. It uses Forge because Forge already provides valuable rules execution, card behavior, card data, AI, and game infrastructure. Goldforge's purpose is to organize those capabilities around a different primary workflow: helping a player understand how a deck performs, why it performs that way, and which changes are worth testing.

The product should let a player move from a decklist to repeatable experiments, understandable evidence, and optional improvements without requiring the player to manually run and interpret large numbers of games.

## 2. The problem Goldforge addresses

Deck construction is often guided by intuition, isolated games, community recommendations, and informal playtesting. Those sources can be useful, but they do not always make it easy to answer questions such as:

- Does this deck reliably develop its mana and execute its plan?
- How often does it find the cards and interactions it needs?
- Does a proposed card change improve the deck under comparable conditions?
- Is a poor result caused by the deck, the matchup, rules/card coverage, or weak opponent decisions?
- How does the deck perform in a multiplayer Commander environment rather than only in a two-player test?
- What evidence supports a recommendation, and what are its limitations?

Goldforge aims to make those questions easier to investigate through structured simulation and evidence-aware analysis. It should not imply that simulation can perfectly predict real play. Results must be presented with their assumptions, limitations, and uncertainty.

## 3. Intended users

The initial intended user is a Magic player who wants to test and refine decks, especially Commander decks, without needing to become a simulation engineer or data analyst.

Likely user needs include:

- Importing or maintaining one or more decklists.
- Running goldfish tests and AI-opponent simulations.
- Comparing deck versions or candidate card changes.
- Understanding consistency, curve, mana, ramp, removal, interaction, and card advantage.
- Seeing matchup and multiplayer results in a form that is useful rather than overwhelming.
- Receiving recommendations that can be reviewed and accepted or rejected by the player.

Advanced users may want scenario controls, detailed logs, reproducible seeds, statistical controls, and deeper diagnostics. Those capabilities should support the main workflow without making the ordinary experience needlessly dense.

## 4. Core value proposition

Goldforge should turn deck testing from an informal, labor-intensive activity into a repeatable learning loop:

1. **Bring in a deck.** Import, validate, and preserve a specific deck version.
2. **Choose a test.** Goldfish the deck, test it against an AI opponent, or run a multiplayer Commander pod.
3. **Run repeatably.** Record inputs, configuration, engine/card-data versions, AI profiles, and seeds to make results interpretable and reproducible where possible.
4. **Understand the evidence.** Review outcomes, consistency, card behavior, matchup patterns, and coverage limitations.
5. **Explore a change.** Create a candidate deck variant rather than silently modifying the user's deck.
6. **Test before recommending.** Compare candidate variants under controlled conditions and explain the trade-offs.
7. **Keep control.** The user approves any deck modification.

A recommendation should be an evidence-backed hypothesis, not an unexplained instruction to add or remove a card.

## 5. Product experience

The intended experience is centered on decks and experiments, not on reproducing the full Forge game client.

A user should be able to open a deck library, select a deck, inspect or edit it in a purpose-built deck editor, and launch a test without navigating unrelated game modes. A simulation workspace should make queued, running, completed, failed, timed-out, and partially completed work understandable. Results should lead naturally from a high-level summary to individual games, logs, diagnostics, and comparisons.

The interface should make complex information approachable. Detailed statistical and technical evidence should be available when useful, but the default experience should prioritize clear questions, concise findings, and explainable recommendations.

The preferred initial product direction is a polished desktop application with a proper installer. Browser deployment remains an architectural possibility to investigate, not an approved delivery commitment. The simulation runtime, resource requirements, deployment cost, and user experience must inform that decision.

## 6. Relationship to MTG Forge

Forge is the base project and authoritative rules/game engine unless a future user-approved decision changes that direction.

Goldforge should preserve and selectively maintain the Forge-derived capabilities needed for:

- Rules and game execution.
- Card identity, card database, editions/printings, scripts, tokens, formats, and legality data.
- Forge AI and controller infrastructure as the initial opponent implementation.
- Headless and multi-seat simulation.
- Deck parsing, serialization, loading, and validation.
- Relevant logs, events, diagnostics, tests, fixtures, and replay-related capabilities.
- Card-art identity and resource handling where required by the Goldforge experience.
- Potential optional local human-versus-AI playtesting, subject to the foundation proof and scope review.

Goldforge may replace or redesign Forge's application shell, deck-management workflow, dashboards, and other UI surfaces when a Goldforge-owned experience better serves the product. That does not justify removing useful engine, card, bot, test, or gameplay capabilities without dependency and regression evidence.

The long-term intent is a Goldforge-owned application and domain layer around a Forge-derived foundation, with a narrow, evidence-based integration boundary. The project should avoid both extremes: blindly carrying the entire Forge application forward and prematurely rewriting or abstracting Forge's engine.

## 7. AI and simulation credibility

Forge AI is the accepted initial fallback. More capable AI opponents are a long-term product objective because weak opponent decisions can distort conclusions about deck strength.

Goldforge must keep distinct:
- Rules correctness.
- Simulation execution correctness.
- Card/rules coverage.
- AI decision quality.
- Deck performance under a specified test.
- Statistical uncertainty and sampling limitations.

A future AI improvement should be evaluated against explicit baselines, including Forge AI, across representative decks and scenarios. Goldforge must not present a deck as weak merely because the opponent policy is poor, nor treat a higher win rate as proof of rules correctness.

## 8. Product principles

1. **Evidence before advice.** Recommendations should point to supporting results and limitations.
2. **User control.** Deck edits are proposed as variants and require user approval.
3. **Reproducibility.** Preserve enough run provenance to explain and repeat tests where feasible.
4. **Rules fidelity.** Continue to use Forge's rules/card implementation; do not create a parallel rules engine as a shortcut.
5. **Commander first.** Build the initial product workflow around Commander while keeping future formats possible.
6. **Local-first orientation.** Core value should not require a hosted service. Future hosted execution may be evaluated separately.
7. **Clarity over density.** Present useful conclusions first and detailed evidence on demand.
8. **Honest uncertainty.** Show coverage gaps, incomplete runs, sampling limits, and AI limitations.
9. **Maintainable upstream relationship.** Keep Forge provenance and make updates deliberate, testable, and reviewable.
10. **No silent scope expansion.** New product areas require explicit review against the vision and roadmap.

## 9. Product direction and confidence

| Direction | Current standing |
|---|---|
| Standalone Goldforge application based on a Forge fork | Approved |
| Not a replacement for MTG Forge | Approved |
| Deck testing, analysis, and recommendations as primary focus | Approved |
| Commander as initial format | Approved |
| Goldfish and AI-opponent testing as foundational | Approved |
| Forge AI as initial fallback; stronger AI as a long-term goal | Approved direction |
| Desktop-first experience and installer | Strongly preferred |
| Browser deployment | Exploratory / unresolved |
| Optional local human-vs-AI gameplay | Preserve and evaluate; not a primary product focus |
| Hosted simulation service | Exploratory; not required for core product |
| Public data integrations (Scryfall, Archidekt, Moxfield) | Exploratory pending evaluation |

## 10. What success looks like

Goldforge succeeds when a Commander player can import and maintain a deck, run trustworthy and understandable tests, compare meaningful alternatives, and make better-informed decisions without having to manage Forge internals or manually interpret raw game logs.

Technical extraction, test counts, and passing builds are necessary engineering evidence, but they are not the product outcome. They matter only insofar as they establish a reliable foundation for this experience.