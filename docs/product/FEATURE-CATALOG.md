# Goldforge Feature Catalog

**Status:** Product capability inventory, not an implementation checklist  
**Last reconciled:** 2026-12-31

## Status definitions

- **Core** — essential to the product vision.
- **Planned** — accepted for a future milestone, subject to the milestone's normal gates.
- **Exploratory** — worth investigating; not approved for implementation.
- **Deferred** — intentionally postponed until prerequisites or user review.
- **Out of scope** — not part of the intended product.

A feature can be important to the long-term product without being authorized for immediate implementation. GitHub issues may track research or proof only.

## 1. Deck management

| Capability | Status | Notes |
|---|---|---|
| Deck library | Core | Primary entry point for managing decks and selecting test targets. |
| Deck import and parsing | Core | Preserve Forge-compatible deck loading/serialization where useful. |
| Format-aware deck validation | Core | Commander first; legality and identity must be traceable to card/format data. |
| Dedicated Goldforge deck editor | Planned | Do not rely exclusively on Forge's current editor; exact replacement boundary remains subject to UX and foundation evidence. |
| Immutable deck versions/snapshots | Core | Required for meaningful comparisons and run provenance. |
| Deck variant creation | Planned | Candidate changes must not silently modify the source deck. |
| Collection tracking | Planned | Supports collection-aware suggestions; detailed model/workflow remains to be designed. |
| Future format support | Planned | Expand after Commander workflows are reliable. |

## 2. Simulation and testing

| Capability | Status | Notes |
|---|---|---|
| Goldfish simulation | Core | Foundational test mode. |
| Two-player AI-opponent simulation | Core | Forge AI is the initial fallback. |
| Four-player Commander pods with AI-controlled seats | Core | Multi-seat AI simulation is not human multiplayer. |
| Repeatable/seeded simulations | Core | Preserve inputs and provenance; document nondeterminism. |
| Configurable scenarios and parameters | Planned | Must remain understandable to ordinary users. |
| Batch simulation | Core | Central to collecting evidence beyond isolated games. |
| Simulation history | Planned | Retain run identity, configuration, results, and provenance. |
| Result and deck-version comparisons | Planned | Requires immutable inputs and valid comparison methods. |
| Run progress and lifecycle states | Planned | Queued, starting, running, cancelling, completed, failed, timed out, partially completed. |
| Cancellation, timeout, cleanup, retry semantics | Planned | Retries must preserve original failure evidence and provenance. |
| Resource-aware bounded concurrency | Planned | Optimize for real local hardware, not theoretical maximum parallelism. |
| Optional local human-vs-AI playtesting | Exploratory / preserve for evaluation | Retain useful capabilities until #28 and foundation evidence inform a scope decision. |
| Human multiplayer hosting, matchmaking, lobbies, chat | Out of scope | Not required for the Goldforge product vision. |

## 3. Analysis and diagnostics

| Capability | Status | Notes |
|---|---|---|
| Draw consistency and opening-hand analysis | Core | Explain assumptions and sample size. |
| Mana curve analysis | Core | Must connect metrics to understandable deck decisions. |
| Land, color, and mana availability analysis | Core | Distinguish deck construction from game-state variance. |
| Ramp analysis | Core | Card classification and observed usage should be explainable. |
| Removal and interaction analysis | Core | Include availability and timing/context where telemetry supports it. |
| Card-advantage analysis | Core | Define what is measured; avoid vague labels. |
| Card/deck diagnostics with evidence lineage | Planned | Link conclusions to games, events, and coverage. |
| Matchup analysis | Planned | Requires scenario and opponent-policy controls. |
| Statistical performance reporting | Core | Show sample size, uncertainty, and coverage caveats. |
| Rules/card-interaction correctness harness | Planned | Keep rules correctness distinct from AI quality and win rate. |
| Per-run trust and coverage report | Planned | Identify unsupported effects, untested behavior, and calibration limits. |
| Replay and event timeline | Exploratory / planned design input | Retain useful Forge sources; exact user-facing form remains open. |

## 4. Recommendations and optimization

| Capability | Status | Notes |
|---|---|---|
| Evidence-based recommendations | Core | Long-term differentiator; must not overstate predictive power. |
| User approval for deck modifications | Core | No silent edits. |
| Candidate deck variants | Planned | Keep baseline immutable. |
| Test variants before recommending | Core | Recommendation should follow controlled evaluation, not precede it. |
| Card-specific suggestions | Planned | Must account for deck role, context, and test evidence. |
| Recommendation rationale and trade-offs | Core | Include uncertainty and limitations. |
| Collection-aware recommendations | Planned | Allow restriction to cards owned by the user. |
| Scryfall data integration | Exploratory | Evaluate data access, terms, provenance, and maintenance before approval. |
| Archidekt integration | Exploratory | Potential import/reference integration; not approved. |
| Moxfield integration | Exploratory | Potential import/reference integration; not approved. |
| Automated broad deck optimization/search | Deferred | Avoid optimizing to a narrow simulation or AI weakness. |

## 5. AI and opponent quality

| Capability | Status | Notes |
|---|---|---|
| Forge AI as initial fallback | Core | Initial baseline, not a claim of high strategic quality. |
| AI profiles and configurable opponents | Planned | Preserve Forge infrastructure and identify supported controls. |
| AI policy evaluation framework | Planned | Tracked in #30; evaluation design must precede claims of improvement. |
| Decision traces / opponent diagnostics | Planned | Requires evidence that can be collected without invasive engine changes. |
| More capable AI opponents | Planned (long-term) | Must demonstrate improvement over Forge AI on representative tests. |
| Opponent modeling and matchup-aware policies | Exploratory | Depends on evaluation framework and product value. |
| Treating AI win rate as rules-correctness proof | Out of scope | Strategic outcomes cannot substitute for rules tests. |

## 6. Application experience and distribution

| Capability | Status | Notes |
|---|---|---|
| Standalone Goldforge application | Core | Separate product identity and workflow. |
| Desktop-first application | Planned / strongly preferred | Preferred initial delivery direction. |
| Installer | Planned | Requires packaging and update strategy. |
| Auto-update mechanism | Planned | Separate Goldforge release updates from Forge-derived synchronization. |
| Dashboards and understandable reporting | Core | Clear default summaries; detail on demand. |
| Collection management UI | Planned | Dependent on collection-aware feature scope. |
| Browser deployment | Exploratory | Requires runtime, performance, security, and cost investigation. |
| Hosted simulation service | Exploratory / deferred | Core should remain useful locally; hosted service is not a prerequisite. |
| Multi-user accounts/cloud sync | Exploratory | No approved requirement currently established. |

## 7. Forge-derived foundation and maintenance

| Capability | Status | Notes |
|---|---|---|
| Forge rules/game engine | Core | Keep Forge as authoritative rules engine. |
| Card database, identity, editions, scripts, tokens, formats | Core | Required for rules fidelity and current card support. |
| Forge AI/controller infrastructure | Core | Initial opponent baseline and future extension point. |
| Deck parsing/serialization/loading | Core | Preserve or adapt with regression evidence. |
| Headless simulation runner | Core | Prove isolation from normal desktop startup. |
| Multi-seat AI game support | Core | Preserve four-player Commander testing. |
| Existing rules/card tests and fixtures | Core | Preserve and extend; do not discard based on apparent lack of direct use. |
| Card image identity/cache/download handling | Planned | Keep artwork as a separable resource channel where feasible. |
| Optional smallest viable local game UI | Exploratory / preserve for evaluation | Needed only if local solo play remains in scope. |
| Clean upstream Forge reference branch | Core maintenance practice | Must be separate from Goldforge development/release branches. |
| Monthly upstream sync target | Core maintenance practice | Target cadence, not guaranteed schedule. |
| Automatic blind upstream merge/promotion | Out of scope | Review, test, and explicitly approve promotion. |

## 8. Future possibilities

| Capability | Status | Notes |
|---|---|---|
| Additional formats | Planned | After Commander foundation and workflow maturity. |
| Tournament/gauntlet analysis | Exploratory | Could extend matchup workflows; scope needs user review. |
| Hosted collaboration and sharing | Exploratory | No established requirement. |
| Public marketplace or paid content | Out of scope for current planning | Not established as a Goldforge direction. |
| Alternate game engine | Exploratory contingency | Keep migration possibility in architecture notes; do not prematurely abstract every Forge API. |

## 9. Explicit scope exclusions

The following are not Goldforge product requirements under the current direction:
- Replacing MTG Forge as a general-purpose game client.
- Rebuilding every Forge game mode and UI.
- Human multiplayer hosting, matchmaking, lobby/chat, or UPnP as a core requirement.
- Creating a second rules engine.
- Automatically modifying a user's deck without approval.
- Automatically merging upstream changes into a release branch.
- Treating simulation outcomes as guarantees of real-world game performance.

These exclusions do not justify deleting shared Forge code until dependency and regression evidence establishes that it is safe and appropriate.