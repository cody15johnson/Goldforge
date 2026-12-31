# Goldforge Scope and Boundaries

**Status:** Product scope baseline  
**Last reconciled:** 2026-12-31

## 1. Product boundary

Goldforge is a standalone application focused primarily on Magic: The Gathering deck testing, simulation, analysis, and evidence-based recommendations. Commander is the initial format.

Goldforge is not a wholesale replacement for MTG Forge. It should reuse and selectively maintain Forge's rules, game, card, AI, and supporting capabilities while building a Goldforge-owned product experience around them.

The primary product workflow is:

**Deck → Test → Evidence → Analysis → Candidate variant → Controlled comparison → User-approved change.**

## 2. In scope

### Product capabilities
- Deck library, import, validation, and version management.
- A dedicated Goldforge deck-editing experience.
- Goldfish testing.
- Two-player AI-opponent testing.
- Four-player Commander pods with AI-controlled seats.
- Repeatable simulations with recorded inputs and provenance.
- Simulation history, comparison, and understandable results.
- Deck consistency, mana, ramp, removal, interaction, card-advantage, and matchup analysis.
- Evidence-based recommendations and candidate-variant testing.
- User approval before applying deck modifications.
- Collection-aware recommendations as a planned capability.
- A clear, usable application experience, desktop-first as the preferred initial direction.

### Foundation capabilities
- Forge rules/game execution and card behavior.
- Card database, card identity, editions/printings, scripts, token scripts, formats, and legality data.
- Forge AI and controller infrastructure as the initial fallback.
- Headless simulation and multi-seat AI support.
- Deck parsing, serialization, loading, and validation.
- Relevant events, logs, diagnostics, replay/test fixtures, and regression tests.
- Card image identity and resource handling where required.
- Optional local human-vs-AI playtesting remains a capability to evaluate, not an automatic requirement to preserve the full Forge UI.

### Engineering and maintenance
- A clean upstream Forge reference branch.
- Separate Goldforge development/integration and release branches.
- Reviewable, tested upstream synchronization.
- Separate consideration of engine code, card data/scripts/formats, and artwork/resource channels.
- Provenance, license notices, and regression coverage.

## 3. Out of scope

The current product direction does not include:
- Replacing MTG Forge for players who want the complete Forge experience.
- Carrying every Forge UI surface and unrelated game mode into Goldforge.
- Human multiplayer hosting/joining, matchmaking, lobbies, chat, or UPnP as a core product feature.
- Campaign systems or unrelated Forge product modes.
- A second independent rules engine.
- Unreviewed automatic deck edits.
- Blind upstream merges or automatic production release promotion.
- A mandatory hosted service for core deck testing.

A future proposal may revisit an exclusion, but it must be treated as scope expansion and reviewed explicitly.

## 4. Forge capabilities: preserve, redesign, or evaluate

### Preserve unless evidence demonstrates otherwise
- Rules and game engines.
- Card database and card identity.
- Editions/printings, card scripts, token scripts, format and legality data.
- AI implementation, profiles, controllers, and extension points.
- Multi-seat game execution and AI-controlled seats.
- Headless simulation capability.
- Deck parsing, serialization, loading, and validation.
- Relevant events, logs, diagnostics, tests, fixtures, and replay infrastructure.
- Required runtime resources and supporting services.

Preservation means the capability remains available to Goldforge; it does not necessarily mean every source file or UI surface must be shipped unchanged.

### Eligible for Goldforge-owned replacement or redesign
- Application shell and navigation.
- Deck library and deck editor experience.
- Simulation launch, progress, and result workspace.
- Analytics and reporting.
- Recommendation workflow.
- User preferences and Goldforge-specific application services.
- Packaging and update experience.

A replacement must be justified by the product experience and must preserve required underlying behavior.

### Evaluate before excluding or replacing
- Forge GUI-layer classes used by headless startup.
- Shared game UI required for optional local solo play.
- Card image resolution and download/cache systems.
- Platform services, filesystem paths, localization, and preferences.
- Existing test utilities and fixtures.
- Any module that appears unrelated but is a transitive dependency of required runtime behavior.

Do not remove source or resources simply because the first static search does not reveal a direct reference.

## 5. Upstream compatibility principles

1. Keep Forge as the authoritative rules engine unless the user explicitly approves a change.
2. Prefer additive Goldforge-owned adapters and services over recurring modifications to shared upstream files.
3. Do not create abstractions without a demonstrated need.
4. Record Goldforge-specific patches and their upstream conflict surfaces.
5. Preserve upstream provenance, license notices, and attribution.
6. Treat software licensing separately from card data and artwork rights.
7. Separate synchronization of engine code, card data/scripts/formats, and artwork metadata/assets.
8. Review upstream changes before integrating them.
9. Validate compatibility and regression behavior before promotion.
10. Never equate an upstream reference-branch update with a Goldforge release.

## 6. Desktop, browser, and hosting boundaries

- Desktop-first is the preferred initial product direction.
- Browser deployment is unresolved and must be informed by runtime/UI separation, resource requirements, performance, security, and cost.
- Local-first execution is the default design assumption.
- Hosted simulation may be explored, but core functionality should not depend on a hosted service.
- Do not introduce mandatory cloud accounts, paid data, or recurring hosted infrastructure without an explicit product and cost decision.

## 7. Scope expansion test

A new feature or architecture proposal should answer:

1. Which user problem does it solve?
2. Which part of the product vision does it advance?
3. Which roadmap milestone does it belong to?
4. Is it Core, Planned, Exploratory, Deferred, or Out of scope?
5. What existing capability or maintenance burden does it add?
6. Does it require changes to Forge-owned code or resources?
7. What are its upstream synchronization implications?
8. What evidence, tests, and acceptance criteria would establish success?
9. Does it introduce licensing, data, privacy, security, cost, or hosting concerns?
10. What existing work should be delayed or removed to make room?
11. Is it a research task, proof of concept, or implementation task?
12. What explicit user decision is needed before work begins?

A proposal that cannot identify a clear user benefit and roadmap home should remain exploratory.

## 8. Implementation authorization

A roadmap entry or GitHub issue is not blanket authorization.

Substantial implementation should be separately scoped and reviewed. The task must identify:
- The milestone and feature it advances.
- Allowed files/modules and expected behavior.
- Tests and validation evidence.
- Out-of-scope work.
- New assumptions or architecture decisions.
- Rollback and failure boundaries where relevant.

No merge, release, destructive repository operation, broad extraction, or significant architecture change may be authorized without explicit user approval.

## 9. Deferred and unresolved boundaries

- Whether optional local human-vs-AI playtesting is included in the initial product release depends on #28 and the foundation audit.
- The exact desktop UI technology and whether browser deployment is feasible remain unresolved.
- Hosted execution, multi-user accounts, and cloud synchronization are not approved requirements.
- The exact division between Forge-derived and Goldforge-owned modules must follow the combined #26/#32 audit.
- The exact update automation level must be proven through #29; blind merges and automatic promotion are excluded.