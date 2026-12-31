# Goldforge Scope and Forge Capability Boundaries

**Status:** Authoritative scope guidance (consolidated 2026-12-31 from existing vision, architecture, decisions, issues, and the Forge game-mode scope audit). This document defines product boundaries, not code-removal authorization or implementation approval. See [`PRODUCT-VISION.md`](PRODUCT-VISION.md), [`FEATURE-CATALOG.md`](FEATURE-CATALOG.md), [`DECISIONS.md`](DECISIONS.md), and [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md).

## Scope statement

Goldforge focuses on **Commander-first Magic: The Gathering deck testing, analysis, and evidence-based recommendations**. It is not an attempt to reproduce or replace all of Forge.

- **Primary purpose:** help players test and understand decks through goldfishing, AI-vs-AI simulation, Commander pods, controlled variant experiments, diagnostics, and transparent recommendations.
- **Optional/supporting purpose:** local single-player playtesting against AI, if separately prioritized and proven (issues #4 and #28). It must not displace automated simulation and analysis.
- **Foundation:** Card-Forge/forge remains the game-rules, card-data, and AI-baseline foundation (D-001, D-005). Forge AI remains available as a baseline and fallback.
- **Out of product scope:** human multiplayer hosting/joining, lobbies, matchmaking, chat, remote-player sessions, and UPnP/router automation (#21, #22, #23). Multi-seat game rules needed for Commander pods remain required.
- **Not authorized by this document:** broad deletion, module extraction, dependency changes, rewrites, engine migration, or Forge behavior changes. Those require focused, reviewed tasks with evidence and regression coverage.

The Forge game-mode audit (2026-12-25) and foundation issues #25/#26/#32 reinforce a key rule: **exclude or hide a product workflow only after tracing shared code, resources, and dependencies**. A Forge feature being outside Goldforge's product scope does not make its underlying rules/engine code disposable.

## Retained Forge capabilities

These capabilities are needed by Goldforge and should be preserved, subject to dependency/provenance review:

| Capability | Why retained | Boundaries / cautions |
|---|---|---|
| Forge rules and game engines (`forge-core`, `forge-game`, and required supporting code) | Authoritative rules execution, game state, card interactions, and multi-seat Commander games | Keep engine correctness separate from AI quality and simulation throughput. Isolate Goldforge modifications. |
| Card database, card identity, editions/printings, card scripts, token scripts, format/legality data, and card artwork lookup/cache | Decks and simulations require authentic card behavior and metadata | Card data and artwork may update on different cadences; reconcile licensing/provenance and upstream sync needs. |
| Forge AI implementation, profiles, controllers, and extension points | Initial baseline, fallback, and benchmark; controller seam for future Goldforge policies | Do not remove baseline AI. Any replacement/improvement is evaluation-gated (D-005). |
| Headless simulation runner and batch execution patterns | Starting point for two-player and four-player Commander execution | Adapt through a Goldforge-owned boundary; do not assume the current runner is production orchestration. |
| Structured game event system and game log | Inputs for versioned telemetry, diagnostics, and provenance | Prefer structured event capture over parsing human-readable logs. Define schemas and hidden-information boundaries. |
| Deck import/loading, serialization, and validation helpers | Needed to validate and submit decks to simulation | Goldforge owns the deck workspace/versioning direction; avoid depending on fragile UI-coupled helpers. |
| Multi-seat game construction and seat/player setup | Required for Commander pods and local solo play | Preserve multi-player game rules/engine support even when removing human-networking product features. |
| Existing rules/card-interaction tests and test infrastructure | Validation foundation for engine changes and upstream integration | Inventory before adding new harnesses; distinguish rules correctness from AI/simulation results. |
| Optional local gameplay path (`LocalLobby`, `GameLobby`, `HostedMatch`, `IGuiGame`, player controllers, selective desktop gameplay UI) | Candidate supporting path for local human-vs-AI playtesting (#4, #28) | Keep separate from headless batch simulation; reuse selectively; no human multiplayer requirement. |
| Forge packaging/resource model where useful | Reference for runtime resources, startup, and distribution | Do not assume `forge-gui` can be removed; M0.5.4/M0.5.5 must prove actual dependencies. |

## Capabilities to adapt or replace

| Forge capability | Goldforge direction | Notes |
|---|---|---|
| Forge desktop home/navigation and full application shell | **Replace** with a Goldforge-focused application experience | Do not carry unrelated Forge modes/menus into Goldforge product UI. Exact desktop/web boundary is still undecided (D-003). |
| Simulation invocation/orchestration | **Adapt then own** via Goldforge engine/session adapter, worker boundary, and durable orchestration direction | M0.5.3 design and D-008 approve SQLite only as architectural direction; no implementation/dependency is approved. |
| Console-log analysis and ad hoc result capture | **Replace** with structured, versioned telemetry and result records | Capture events, seeds, versions, seats, opponents, settings, outcomes, and limitations. |
| Deck list editing and management | **Replace/adapt** with Goldforge deck import, validation, library, editor, and immutable versions (#1) | Long-term epic; not active M0.5 work. Reuse only low-level catalog/validation helpers where safe. |
| Forge AI as final gameplay intelligence | **Retain as baseline/fallback, adapt via controller seam** | M0.5.7 proves an injection seam; stronger Goldforge AI is long-term and evaluation-gated (#30, D-005). |
| Forge Web local server/browser client | **Investigate selective reuse**, not wholesale adoption | M0.5.8 evaluates a Goldforge-owned local service and security boundary; Forge Web is a reference, not a ready-made analytics UI. |
| Installer/packaging assumptions, updater, resource deployment | **Adapt/investigate** for Goldforge desktop distribution | D-003 accepts desktop target; concrete packaging/update architecture remains unselected. |
| Forge configuration/preferences and save-state ownership | **Replace/adapt** with explicit Goldforge configuration and local user data ownership | Avoid coupling core simulation to Forge UI preferences or mutable mode save states. |
| External card metadata / deck imports | **Investigate integration** (for example Scryfall, Archidekt, Moxfield) | Exploratory only; use documented/permitted interfaces after terms/API/license review. No paid dependency. |

## Investigated or deferred Forge capabilities

| Forge area | Disposition | Why / constraints |
|---|---|---|
| Tournament pairing and field simulation | **Investigate for reuse later** | Could support matchup/benchmark experiments, but existing implementation is not automatically a statistically rigorous experiment runner. Do not remove its useful concepts prematurely. |
| Gauntlet opponent-deck generation and opponent pools | **Investigate separation** | Separate saved user-facing gauntlet workflow from reusable opponent generation. Goldforge experiments should own immutable opponent sets and provenance, not mutable gauntlet saves. |
| Draft, Sealed, and Winston / limited formats | **Defer; preserve rules code** | Not required for Commander-first MVP. Preserve `DraftEffect` and other card-rule code regardless of product workflow decisions. Only pursue if limited formats are separately prioritized. |
| Tutorial / How to Play and puzzle-state loading | **Defer decision; preserve needed code** | The tutorial reuses the puzzle model/loader. A future onboarding experience may be useful; do not break it as collateral damage during puzzle/menu cleanup. |
| Puzzle browsing/creation mode | **Out of product scope** | Stand-alone puzzle product UI is unnecessary; decide separately whether command-line puzzle startup is useful as a developer/test harness. |
| Quest campaign, Planar Conquest, Adventure, Rogue Commander | **Out of product scope as product experiences** | Progression/campaign/RPG modes are not simulation-analysis requirements. Preserve shared helpers and actual game-rule/variant support (for example Planechase rules) before any removal. |
| Alternative engine boundary / Phase comparison | **Research only** | D-001 keeps Forge as foundation. Issues #9 and #20 evaluate risks/reuse without authorizing migration or engine abstraction implementation. |
| Forge Web remote/network multiplayer features | **Out of product scope as product features** | Preserve only minimal local infrastructure needed for any approved local/browser solo or simulation workflow; do not keep host/join/UPnP surfaces by default. |

## Shared-code removal safeguards

The game-mode audit found that Forge modes share modules and infrastructure. Before any future removal or extraction:

1. **Trace dependencies first.** Quest, Conquest, Adventure, Rogue, Puzzle, Limited, Gauntlet, and Tournament code lives mainly in shared modules (`forge-gui`), with desktop/mobile UI outside it. Removal is a source/resource/UI cleanup, not merely excluding a Maven dependency.
2. **Do not remove game-rule support just because a product mode is excluded.** Examples: Planechase rules, Commander pod multi-seat support, `DraftEffect`, and shared match/game classes must remain unless a separate validated decision says otherwise.
3. **Treat `GameType` as mixed-purpose.** It contains both product-mode identifiers and actual game variants/rules formats. Do not delete enum values by name.
4. **Extract shared helpers before removing packages.** For example, `ConquestController` imports `forge.gamemodes.quest.BoosterUtils`; a directory-level Quest deletion would break retained code.
5. **Protect shared integration points.** Audit `FModel`, `ForgeConstants`, desktop/mobile navigation, resources/save paths, and build POM references together.
6. **Protect retained tests and add regression coverage first.** Cover two-player and four-player Commander headless runs, result classification, local solo play if retained, and packaging/build of retained modules (#24).
7. **Keep upstream synchronization practical.** Isolate Goldforge modifications and record intentional deviations; avoid broad rewrites that make future upstream Forge changes unreviewable.
8. **No deletion without owner approval and evidence.** Read-only audits and proposals do not authorize code removal; coordinate with #22, #23, #24, #25, and #26.

## Related records

- [`PRODUCT-VISION.md`](PRODUCT-VISION.md) — product purpose and principles.
- [`FEATURE-CATALOG.md`](FEATURE-CATALOG.md) — capability classification and unresolved questions.
- [`ROADMAP.md`](ROADMAP.md) — proposed milestone sequencing.
- [`DECISIONS.md`](DECISIONS.md) — accepted decisions D-001 onward.
- GitHub issues: #21 (simulation-first scope), #22/#23/#24 (multiplayer removal boundaries/regression), #25/#26/#32 (foundation extraction and upstream-risk audits), #9/#20 (engine research), #4/#28 (optional local play), #1/#2 (deck and collection epics).
