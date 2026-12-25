# Forge Game-Mode Scope Audit for Goldforge

**Status:** Read-only research and product-scope recommendations; not implementation authorization  
**Prepared:** 2026-12-25  
**Repository ref inspected:** `master` at `ebe6ab1c9f7d5a0991330c1d0cfe16df3dae67e3`  
**Purpose:** Identify Forge game modes and supporting systems that are outside Goldforge's simulation-first product scope, while protecting shared game rules, AI, multi-seat simulation, and optional local solo playtesting.

## 1. Goldforge product assumptions used for this audit

Goldforge is being shaped as a simulation-first MTG deck-testing and recommendation application:

- Primary workflows: goldfishing, AI-vs-AI testing, Commander pods, deck/matchup experiments, diagnostics, and evidence-backed recommendations.
- Optional workflow: local single-player testing of a deck against Forge AI.
- Human multiplayer, lobbies, matchmaking, remote hosting/joining, and chat are out of scope.
- The current delivery preference is a standalone desktop application. A browser edition remains undecided.
- Commander is the initial priority; additional constructed formats may follow.
- No campaign/progression game, collection-economy game, or roguelike progression loop has been selected as a Goldforge product feature.

This audit does not assume that every feature outside the initial MVP must be permanently deleted. It distinguishes immediate product candidates from systems worth preserving or deferring.

## 2. Executive findings

1. **Forge's optional game modes mostly live in shared Maven modules rather than isolated modules.** Quest, Planar Conquest, Rogue, Puzzle, Limited, Gauntlet, and Tournament implementation code is largely inside `forge-gui`; desktop screens are in `forge-gui-desktop`; mobile screens are in `forge-gui-mobile`. Removing a mode is therefore a source/resource/UI cleanup, not simply excluding one Maven dependency.
2. **The product modes are layered on top of shared game infrastructure.** The mode-specific controllers generally prepare decks, player registrations, saved state, rewards, and match rules, then use shared match/game classes such as `HostedMatch`, `PreparedMatch`, `RegisteredPlayer`, `GameRules`, and the Forge game engine.
3. **Do not remove the game engine's multi-seat support.** A Commander pod is a single game with multiple player seats; it is not human multiplayer networking. AI-vs-AI and four-player Commander simulation remain core requirements.
4. **Do not delete the `GameType` enum wholesale or remove values based only on their names.** It mixes product-mode identifiers (for example Quest, Puzzle, Adventure, PlanarConquest, RogueCommander) with actual game variants/rules formats (Commander, Planechase, Archenemy, Two-Headed Giant, Vanguard, and others).
5. **Several non-core systems have useful pieces.** Tournament pairing/simulation and Gauntlet opponent-deck generation may be reusable for future automated matchup experiments. Limited/draft deck generation may also be useful if Goldforge later supports limited formats.
6. **The tutorial currently reuses the Puzzle model.** Removing the Puzzle menu and puzzle library must not accidentally remove the shared puzzle-state loader used by the How-to-Play tutorial.
7. **There are important cross-mode dependencies.** For example, `ConquestController` imports `forge.gamemodes.quest.BoosterUtils`. A directory-level Quest deletion would therefore break retained code unless shared booster-generation functionality is extracted or the dependency is deliberately removed.

## 3. Mode-by-mode assessment

### 3.1 Quest campaign

**Observed structure**
- Core package: `forge-gui/src/main/java/forge/gamemodes/quest/` — 72 Java files in the inspected tree, including `QuestController`, event/duel managers, rewards, deck/pool handling, world state, and Bazaar/pet systems.
- Desktop UI: `forge-gui-desktop/src/main/java/forge/screens/home/quest/` — 23 Java files, plus Quest-specific deck-editor and match-result controllers elsewhere in the desktop module.
- Quest resources: `forge-gui/res/quest/` — 9,912 tree entries, including world definitions, duels, challenges, precons, Bazaar items, and related data.
- `FModel` owns Quest controller/preferences/world storage and achievement mappings.
- `ForgeConstants` defines Quest resource, save, world, and preference paths.
- Quest modes also include Quest Commander and Quest Draft variants.

**Product fit:** Low. Quest is a progression/campaign and card-economy experience, not a simulation-analysis requirement.

**Recommendation:** Candidate for removal as a product feature after dependency cleanup. Do not remove the entire Quest package blindly: `BoosterUtils` is imported by `ConquestController`, and other shared helpers may have consumers outside Quest. First map usages and extract/relocate any genuinely shared utilities. Remove Quest menus, progression/save systems, rewards, and assets only after the remaining dependencies are understood.

### 3.2 Planar Conquest

**Observed structure**
- Core package: `forge-gui/src/main/java/forge/gamemodes/planarconquest/` — 19 Java files.
- Mobile UI: `forge-gui-mobile/src/forge/screens/planarconquest/` — 17 Java files.
- Resources: `forge-gui/res/conquest/` — 1,627 tree entries, primarily planes, decks, and progression content.
- `FModel` owns Conquest controller/preferences/plane storage and achievement mappings.
- `ConquestController` prepares a regular match using `HostedMatch`, registered players, decks, and optional game variants. It also imports Quest's `BoosterUtils`.

**Product fit:** Low. This is a campaign/progression layer around otherwise ordinary MTG matches. It is not needed for Commander pods or deck testing.

**Recommendation:** Candidate for removal as a product mode. Preserve the actual game rules/variants that Conquest happens to use. In particular, Planechase support is a separate rules/gameplay feature: `GameType.Planechase`, planar dice, plane/phenomenon cards, and their engine/AI support must not be deleted merely because the Planar Conquest campaign is removed.

### 3.3 Adventure

**Observed structure**
- Adventure implementation is concentrated in `forge-gui-mobile` (144 Adventure-related Java source files in the inspected tree).
- The standalone `adventure-editor` Maven module contains 39 Java source files and depends on both `forge-gui` and `forge-gui-mobile`.
- Adventure resources: `forge-gui/res/adventure/` — 5,982 tree entries.
- The shared `forge-gui` source has an Adventure achievement adapter, but no separate desktop Adventure screen tree was found.
- The root Maven reactor includes both `forge-gui-mobile` and `adventure-editor`.

**Product fit:** Very low for the current desktop simulation-first direction. This is a large RPG/adventure experience with maps, quests, items, enemies, and editor tooling.

**Recommendation:** Strong candidate to exclude from Goldforge's product/build if the desktop direction is confirmed and Adventure is not a planned feature. The editor can likely be removed from the Goldforge reactor independently of core simulation, but confirm all module/build references before changing the root POM. Do not treat this finding as authorization to remove the entire mobile module: that module contains many unrelated screens and platform services, and the browser/desktop delivery decision is separate.

### 3.4 Rogue Commander

**Observed structure**
- Core package: `forge-gui/src/main/java/forge/gamemodes/rogue/` — 86 Java files, including run state, path generation, effects, deck generation, rewards, unlocks, and persistence.
- Desktop Rogue UI: `forge-gui-desktop/src/main/java/forge/screens/home/rogue/` — 40 Java files, plus related deck-editor and win/loss screens elsewhere.
- Mobile Rogue UI and related code also exist.
- Rogue resources: `forge-gui/res/rogue/` — 263 tree entries, including Rogue-specific card definitions and supporting content.
- There is a dedicated Rogue test suite covering configuration, deck generation, effects, flow, and path generation.
- `FModel` maps `GameType.RogueCommander` to its own achievements.

**Product fit:** Low. Rogue Commander is a separate progression/roguelike product mode, not the same thing as ordinary Commander gameplay.

**Recommendation:** Candidate for removal as a product feature. Preserve standard Commander rules, commander deck legality, AI, deck import/export, and Commander pod simulation. Audit Rogue-specific card definitions and deck formats separately so that only content genuinely exclusive to the Rogue mode is removed.

### 3.5 Puzzle mode

**Observed structure**
- Core model/loader: `forge-gui/src/main/java/forge/gamemodes/puzzle/` — two Java files (`Puzzle` and `PuzzleIO`).
- Desktop UI: five files under `forge-gui-desktop/src/main/java/forge/screens/home/puzzle/`.
- Mobile puzzle screen and desktop startup-puzzle launch support also exist.
- Resources: `forge-gui/res/puzzle/` — 383 tree entries.
- Puzzle startup can also be invoked from the desktop command line through `StartupPuzzle`.

**Product fit:** Low as a standalone user mode. It is not part of the simulation-first core.

**Important exception:** `forge-gui/src/main/java/forge/gamemodes/tutorial/HowToPlay.java` loads a `.pzl` file and constructs a `Puzzle` to run the tutorial. Therefore, removing the Puzzle menu/library does not automatically mean the Puzzle model/loader can be deleted.

**Recommendation:** Remove or hide the standalone puzzle browsing/creation workflow if desired, but retain the minimal puzzle-state loader needed by the tutorial until the tutorial is redesigned. Decide separately whether command-line puzzle startup is useful as a developer/test harness.

### 3.6 Tutorial / How to Play

**Observed structure**
- Five shared tutorial classes live in `forge-gui/src/main/java/forge/gamemodes/tutorial/`.
- Desktop and mobile each have tutorial overlay code.
- The tutorial uses `HostedMatch`, a scripted controller, and the Puzzle state format to demonstrate and then let a user try a game.

**Product fit:** Not part of automated simulation, but potentially useful for onboarding an interactive deck-playtest feature.

**Recommendation:** Preserve for now or redesign later. It is a small, self-contained onboarding experience compared with the campaign modes. Do not remove it as collateral damage from Puzzle cleanup.

### 3.7 Draft, Sealed, and Winston / Limited

**Observed structure**
- Shared limited package: `forge-gui/src/main/java/forge/gamemodes/limited/` — 35 Java files.
- Desktop sanctioned UI includes Draft, Sealed, and Winston screens/controllers.
- Mobile limited UI and a separate web-limited implementation/test area also exist.
- Draft resources: `forge-gui/res/draft/` — 293 tree entries; sealed resources include three saved pool files.
- `LimitedMatch` starts actual human-vs-AI matches through `HostedMatch`.
- `BoosterDraft` contains offline draft generation as well as a network-oriented creation path.
- The game engine has a separate `DraftEffect` card ability in `forge-game`.

**Product fit:** Not required for the Commander-first simulation MVP. It may become useful if Goldforge later supports limited formats or wants to test draft-generated decks.

**Recommendation:** Defer broad removal. If limited formats are not on the near-term roadmap, hide the UI and do not make it part of Goldforge's initial workflow. Keep a separate inventory of reusable deck-evaluation, archetype, booster, and card-ranking helpers before pruning. Never remove `DraftEffect` or other card-rule code merely because the draft product workflow is out of scope. Remove network-draft features independently from offline draft support if appropriate.

### 3.8 Gauntlet

**Observed structure**
- Core package: four classes under `forge-gui/src/main/java/forge/gamemodes/gauntlet/`.
- Desktop UI: 14 files under `forge-gui-desktop/src/main/java/forge/screens/home/gauntlet/`.
- `GauntletUtil` generates opponent decks from several sources, including format/archetype generators, precons, theme decks, Quest decks, and network deck pools.
- Gauntlet data is persisted separately and played as sequential rounds.

**Product fit:** Mixed. The current user-facing ladder workflow is not essential, but opponent-deck generation and repeatable sets of opponents could be useful for matchup testing.

**Recommendation:** Do not delete the entire package in the first cleanup pass. Separate the saved user-facing gauntlet workflow from reusable opponent-pool generation. A Goldforge experiment runner should eventually own its own immutable opponent set and provenance rather than relying on Forge's mutable gauntlet save state.

### 3.9 Tournament

**Observed structure**
- Ten shared Java classes under `forge-gui/src/main/java/forge/gamemodes/tournament/` and `system/`.
- Includes Swiss, single-elimination, round-robin, and gauntlet pairing structures.
- Tournament settings include AI match handling modes such as simulated/weighted results, and seeded result generation.
- Two tournament-focused test classes are present.
- The engine separates pairing/results from deck storage and UI.

**Product fit:** Potentially useful later. A tournament/field simulator could provide a structured way to compare a deck against a metagame or a collection of AI decks.

**Recommendation:** Preserve/defer rather than remove. It is not required for the first MVP, but its pairing engine and AI-result concepts may be useful references or reusable infrastructure for later matchup/benchmark features. Do not assume the current tournament implementation is already suitable as a statistically rigorous experiment runner.

## 4. Shared infrastructure and high-risk removal boundaries

### 4.1 `GameType` is a mixed-purpose enum

The inspected `forge-game/src/main/java/forge/game/GameType.java` includes both:
- Product-mode identifiers such as `Quest`, `QuestDraft`, `PlanarConquest`, `Adventure`, `AdventureEvent`, `Puzzle`, and `RogueCommander`.
- Rules variants/formats such as `Commander`, `Oathbreaker`, `TinyLeaders`, `Brawl`, `DuelCommander`, `Planechase`, `Archenemy`, `TwoHeadedGiant`, and `Vanguard`.
- Limited modes such as `Draft`, `Sealed`, `CommanderDraft`, and `Winston`.

The distinction is semantic, not just naming. Preserve game rules and variants needed by Goldforge even if a corresponding Forge menu is removed. In particular, preserve Commander, Planechase card/rules handling, Archenemy, Two-Headed Giant, and the multi-seat game engine. Any removal of enum constants must follow a full reference/build/test audit.

### 4.2 `FModel` is a central mode integration point

The inspected `forge-gui/src/main/java/forge/model/FModel.java` owns or exposes:
- Quest and Conquest controllers/preferences/world/plane storage.
- Limited match services and themed draft data.
- Achievement collections for Constructed, Draft, Sealed, Quest, Planar Conquest, Puzzle, Adventure, and Rogue Commander.
- Mode-specific achievement routing for Quest Draft and Adventure Event.

Removing a mode therefore requires updating its `FModel` suppliers, getters, achievement registration/routing, and any shared initialization paths. Do not remove unrelated card pools or general model services just because they are adjacent to mode-specific fields.

### 4.3 Resource and save-path registry

`ForgeConstants` contains many mode-specific resource and user-data paths, including Quest, Conquest, Adventure, Puzzle, Draft, and Sealed directories. A removal pass must audit:
- Default resources and content manifests.
- User save directories and preference files.
- Initialization/default-directory creation.
- Upgrade/migration logic for existing user data.
- Achievement and image lookup lists.
- Localization and menu identifiers.

Deleting source files without cleaning these registrations can leave dead menu entries, missing-resource errors, or orphaned save behavior. Conversely, deleting a user's existing save data is not an acceptable side effect; any future migration must be deliberate and non-destructive.

### 4.4 Desktop navigation

`forge-gui-desktop/src/main/java/forge/screens/home/VHomeUI.java` registers the desktop submenu screens for Draft, Sealed, Quest, Gauntlet, Rogue, and Puzzle. This is a clear product-navigation integration point, but the controller/model/resource references must be removed or retained consistently.

### 4.5 Match and game engine

The audited mode controllers use shared match infrastructure rather than private game engines. Protect:
- `Game`, `GameRules`, `RegisteredPlayer`, deck/card models, and player-seat management.
- `HostedMatch` / `PreparedMatch` and the retained desktop local-play path.
- AI controllers and the ability to run multiple AI seats.
- Headless simulation runner, deterministic seed handling, timeouts, and result classification.
- Card scripts, rules/effects, triggers, replacements, and variant mechanics.
- Event/telemetry instrumentation planned for Goldforge.

### 4.6 Cross-mode dependencies already identified

- `ConquestController` imports `forge.gamemodes.quest.BoosterUtils`. This is a concrete reason not to delete Quest's package wholesale.
- `HowToPlay` imports/uses `Puzzle` and loads a tutorial `.pzl` fixture.
- `GameType` is used by game rules, deck formats, achievements, and mode setup; removing a menu does not prove an enum constant is dead.
- `GauntletUtil` can source Quest decks, so removal of Quest requires updating opponent-generation options.
- Limited mode code contains both offline and network-oriented draft paths; they should be classified separately.

This is a first-pass dependency map, not an exhaustive whole-repository reference graph. A future implementation issue must include a compiler-guided reference sweep and tests before deleting shared packages.

## 5. Recommended Goldforge disposition

| System | Initial disposition | Reason |
|---|---|---|
| Constructed / Commander match engine | **Preserve** | Core simulation and optional solo play |
| AI controllers and multiple AI seats | **Preserve** | Core AI-vs-AI and Commander pod testing |
| Commander and other rules variants | **Preserve** | Rules correctness and future format support |
| Quest campaign | **Remove as product feature; extract shared helpers first** | Progression/economy mode, not core |
| Planar Conquest campaign | **Remove as product feature** | Progression layer; preserve Planechase rules |
| Adventure + Adventure Editor | **Strong removal candidate** | Large mobile RPG/editor feature, no desktop Adventure UI found |
| Rogue Commander | **Remove as product feature** | Separate roguelike progression mode |
| Puzzle browsing/creation | **Remove or defer** | Not a core workflow; preserve tutorial dependency |
| How-to-Play tutorial | **Preserve for now** | Useful onboarding for local interactive testing |
| Draft / Sealed / Winston | **Defer; hide from initial product UI if desired** | Limited-format roadmap not yet settled |
| Gauntlet user workflow | **Defer / redesign** | Current ladder is not core; opponent generation may be useful |
| Tournament pairing/simulation | **Preserve / defer** | Potential future matchup-field benchmark |
| Human multiplayer networking | **Separate removal track** | Already scoped by issues #21–24; not part of this mode audit |

## 6. Suggested cleanup sequence

This sequence is a recommendation only. It is not permission to begin implementation.

### Stage 0 — Lock product/platform boundaries
- Confirm desktop-first packaging target for the first Goldforge release.
- Decide whether browser solo play remains a supported target.
- Confirm that campaign/progression modes are not part of Goldforge's product plan.
- Keep human multiplayer removal on its separate issue track.

### Stage 1 — Lowest-coupling product exclusions
- Remove Adventure Editor from Goldforge packaging if desktop-only scope is confirmed.
- Exclude Adventure-specific runtime/content from Goldforge distribution if no retained target needs it.
- Remove standalone Puzzle navigation/content while preserving the Puzzle loader required by How-to-Play, or redesign the tutorial fixture format first.

### Stage 2 — Campaign/progression feature extraction
- Map and extract shared helpers from Quest before removing Quest campaign systems.
- Remove Quest/Conquest save, reward, collection, and progression integration after all external consumers are handled.
- Remove Rogue progression and its exclusive content after confirming no retained Commander/deck-generation code depends on it.
- Update `FModel`, `ForgeConstants`, desktop navigation, achievements, preferences, resources, and migration behavior.

### Stage 3 — Decide limited and benchmarking systems
- Decide whether Draft/Sealed/Winston are future deck-generation formats or out of scope.
- Separate network draft code from offline limited generation.
- Retain or replace reusable archetype/opponent-deck generation.
- Evaluate Tournament pairing as a future experiment/benchmark feature.
- Replace Forge's user-facing Gauntlet save workflow with Goldforge-owned experiment inputs if useful.

### Stage 4 — Build/test proof
For every removal batch:
- Build all retained Maven targets, not just the desktop module.
- Run existing tests for affected systems and add regression tests for retained workflows.
- Run headless two-player AI-vs-AI and four-player Commander simulations.
- Run deterministic repeated-seed comparisons and verify win/draw/timeout/error classification.
- Launch the desktop local human-vs-AI workflow if retained.
- Verify deck import/export, format legality, AI deck generation, and card database loading.
- Confirm no removed mode is still referenced by menus, preferences, achievements, resource paths, startup flags, or scripts.
- Preserve user saves; do not delete user data as part of feature removal.

## 7. Audit limitations

- This was a source/tree and targeted-file inspection of the repository's `master` ref, not a local checkout build.
- No Maven build, tests, runtime launch, dependency resolution, or package-size measurement was run.
- The file counts above are repository-tree counts for the named directories/patterns, not a precise estimate of removable binary size or build time.
- No exhaustive reference graph was generated for every class, resource key, localization string, or saved-data format.
- No claim is made that any candidate mode can be removed without follow-up tracing.
- The browser delivery decision remains open; this audit does not authorize deleting `forge-gui-web`, loopback networking, or platform modules.

## 8. Bottom line

Goldforge should not carry every Forge product mode simply because Forge contains it. Quest, Planar Conquest, Adventure, and Rogue Commander are the clearest progression-mode candidates for exclusion; Puzzle is also non-core but shares its model with the tutorial. Draft/Sealed/Winston deserve a roadmap decision rather than immediate deletion. Gauntlet and Tournament contain ideas or components that may support future matchup experiments.

The safe strategy is to trim product experiences and content around the engine—not the engine, rules variants, AI, deck infrastructure, or multi-seat simulation capabilities that make Goldforge valuable.
