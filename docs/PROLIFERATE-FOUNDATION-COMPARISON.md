# Proliferate and Goldforge Forge-foundation comparison

**Status:** Research-only source comparison. This report records reference-project lessons; it does not approve a foundation boundary, engine migration, extraction, deletion, dependency change, Forge patch, or implementation.

**Date:** 2027-01-01  
**Goldforge branch/base inspected:** `develop` at `2b244dd8f8b6cc809436af050f759cde8e069754`  
**Proliferate inspected:** `cmiles7888/Proliferate` `main` at `3edd76a209c3f30062ab3a65c2a89c547e0fddb3` (Proliferate 0.3.9)  
**Proliferate Forge baseline:** `59f88f8f8e79f15e79fb993e5833ef74e2a562d0` (`engine/FORGE_COMMIT`)  
**Goldforge upstream reference:** `forge-upstream` at `76c6d508aa37b6257b91bdb09289c8195bb6ce7a`  
**Related Goldforge work:** M0.5 combined #26/#32 audit; PRs #34–#36 (headless worker proof, open/unmerged at inspection); P27-1 follow-up documentation remains separately on `docs/m05-p27-1-resource-bootstrap` at `8556d0c84c774596823eb43846ff4461415b86fb` (one commit ahead of `develop` at inspection).

## 1. Executive findings

Proliferate demonstrates that a complete application can own its product interface and workflows while using Forge for rules, card data, game execution, and AI. It does **not** demonstrate that Forge's desktop modules and dependencies can be removed from a desktop distribution.

The source shows a hybrid approach:

1. Proliferate owns a substantial Java bridge and web application.
2. Its normal desktop path still initializes Forge with `GuiDesktop` as the default `IGuiBase` implementation.
3. It has a separate `ForgeHeadlessGui` implementation for Android and an explicitly selected headless test path; this is not the default desktop path.
4. Its setup builds Forge's `forge-gui-desktop` Maven target and its required reactor dependencies.
5. Packaging excludes selected unused resources, but does not establish that the desktop module or its dependency graph has been removed.
6. It maintains a sizeable overlay of Forge source and resource changes, pinned to a specific upstream commit.

Goldforge's experimental `forge-worker` takes a narrower route for automated simulations: the worker module depends on `forge-ai` (transitively `forge-game` and `forge-core`) and avoids `forge-gui` classes on the tested path. That proof is on open, unmerged PR branches and is not integrated into the inspected `develop` commit. It also still reads authoritative resources from `forge-gui/res`, and its bootstrap/resource contract has unresolved gaps documented in the M0.5 audit.

**Conclusion:** Proliferate is a useful reference for application integration, resource packaging, patch provenance, and concurrency testing. It is not evidence that Goldforge should adopt Proliferate as its base or copy its complete dependency/build approach. The existing Forge foundation remains the approved direction; no decision changes here.

## 2. Comparison matrix

| Area | Proliferate | Goldforge evidence / implication |
|---|---|---|
| Product interface | Own web-based table, Deck Builder, Deck Lab, collection, and application shell | Goldforge should own its deck-testing, analysis, experiment, and recommendation experience. Proliferate proves a separate UI can sit above Forge, not that Forge's UI modules disappear from the build. |
| Forge GUI integration | `LiveGame.initForge()` sets `GuiBase` using `Platform.forgeGui(GuiDesktop::new)`. Unless a host supplies another interface or `-Dproliferate.forgeGui=headless` is set, `Platform` returns `GuiDesktop`. | The Goldforge worker proof deliberately avoids `forge-gui` classes on its tested path. This is a stronger separation for batch simulation, but does not prove local human-vs-AI play can use the same boundary. |
| Headless adapter | Includes `ForgeHeadlessGui`, an `IGuiBase` implementation with a serialized UI-thread executor and safe dialog defaults. Its class comment identifies Android and explicit PC headless testing as uses; the desktop path keeps `GuiDesktop`. | Goldforge's `HeadlessBootstrap` initializes required engine state directly and does not install a Forge GUI adapter. This avoids the GUI abstraction on the worker path but duplicates part of `FModel.initialize`, creating upstream drift risk. |
| Game invocation | Java bridge calls Forge APIs directly; `LiveGame` loads Forge's card database and creates games/seats, including Commander pods. Forge remains the rules engine. | Goldforge's worker also calls Forge game/AI APIs directly through an additive adapter/worker module. The proof's scope is a single request in a worker JVM, not a full application session or production orchestration system. |
| Maven/build boundary | Launcher runs `mvn -pl forge-gui-desktop -am -DskipTests package`: it builds the desktop module plus required reactor dependencies. | The worker proof's POM depends on `forge-ai` only (transitively core/game) and test-scope TestNG, with no `forge-gui` runtime dependency. The module is absent from inspected `develop`; PRs #34–#36 remain open/unmerged. |
| Resources | Uses Forge's resource tree, then selectively filters files during packaging. | Goldforge's worker reads the Forge resource tree at `forge-gui/res` without modifying or relocating it. The current proof manifest is presence-oriented and incomplete; resource closure/content validation remains a gate, not a settled boundary. |
| Resource exclusions | Package script excludes card-name translations, desktop music, Swing skins, selected machine-local CardSync state, and developer fixtures. It deliberately retains `res/quest` because Forge preconstructed decks are used. | This is a good model for a later packaging allow/deny manifest. It does not justify deleting source modules or removing resource directories before tracing consumers. |
| Forge modifications | Maintains `engine/patches` overlays against an exact Forge commit, including engine, AI, and resource changes. | The Goldforge worker proof does not modify Forge source. Prefer additive Goldforge adapters/tests where they can satisfy the requirement; any unavoidable Forge patch should be narrowly justified and tracked separately. |
| Upstream maintenance | Launcher applies overlays to a fresh Forge checkout, fingerprints patch sources, and package verification checks that the built JAR contains the current patch fingerprint. Patch README records changes given back, kept, or adapted during refresh. | Goldforge has a clean `forge-upstream` reference and a manual, review-gated sync process. Proliferate's patch manifest/fingerprint/reconciliation approach is worth studying, but its large overlay is a warning about maintenance burden. |
| Concurrency | Proliferate documents a real race in Forge's lazy token cache when multiple games ran concurrently; it synchronized `TokenDb` access and returned a copy from `iterator()`. | Goldforge's fresh-JVM worker isolation avoids sharing process-global Forge state between independent worker processes in the tested design. If games are later parallelized inside one JVM, audit shared caches/statics and add concurrency stress tests rather than assuming thread safety. |
| Packaging | Builds a desktop application image with bundled runtime and ships the web application plus selected Forge resources. | Goldforge's desktop installer is strongly preferred, but the packaging/runtime boundary remains unresolved pending M0.5 evidence. Resource exclusions and module exclusions must be evaluated separately. |

## 3. What Proliferate actually excludes

### 3.1 It primarily excludes resources from the distributable

The inspected `tools/package-app.ps1` copies Forge resources into the packaged `forge-run/res` tree while excluding:

- `languages/cardnames-*.txt` (the script documents approximately 55 MB unpacked; Proliferate keeps English UI language).
- `res/music` (script documents approximately 16 MB).
- `res/skins` (script documents approximately 18 MB).
- Machine-local CardSync check/pending state and other local runtime state.
- Developer-only web fixtures and preview pages.

It deliberately retains `res/quest` because preconstructed decks used by the application are stored there. The script also distinguishes the required fresh `cardsync.json` record from transient machine state so an installed user's manually changed cards are not accidentally overwritten by updates.

This is a **distribution-resource filter**, not proof of source-module removal. The inspected script does not remove the Forge source modules from the build, and the launcher explicitly builds `forge-gui-desktop`.

### 3.2 It does not remove the Forge desktop build target

The Proliferate launcher invokes:

```text
mvn -B -q -pl forge-gui-desktop -am -DskipTests package
```

The target is `forge-gui-desktop`, with Maven also building its required reactor dependencies. The normal desktop initialization path selects `GuiDesktop`. The custom `ForgeHeadlessGui` path is selected only through a host override or the `proliferate.forgeGui=headless` system property.

Therefore, the accurate description is: **Proliferate replaces the user-facing Forge application experience, while retaining Forge's desktop integration/build path for its normal desktop application.** It does not establish a small, standalone, GUI-free engine artifact.

## 4. Patch and upstream-maintenance findings

At the inspected Proliferate `main` tree, `engine/patches` contains 231 tracked entries:

| Patch area | Files | Java files | Non-Java files |
|---|---:|---:|---:|
| `forge-ai` | 77 | 77 | 0 |
| `forge-core` | 9 | 9 | 0 |
| `forge-game` | 69 | 69 | 0 |
| `forge-gui` | 75 | 4 | 71 |
| README | 1 | 0 | 1 |
| **Total** | **231** | **159** | **72** |

The 72 non-Java entries include the patch README; the payload therefore consists of 159 Java source overlays and 71 resource/card-script overlays.

These are whole-file overlays copied onto a fresh checkout, not a small set of line-oriented Git patches. The README documents a broad mix of:
- AI decision improvements and card-specific AI behavior.
- Rules/game correctness fixes and user-facing game-log/choice behavior.
- A synchronization fix for the shared token database.
- Card scripts, upcoming-card scripts, and format/legality adjustments.
- Application-specific bridge/UI compatibility changes.

The launcher records the exact Forge commit, applies overlay files, fingerprints the Java patch sources, and triggers a rebuild when the patch fingerprint differs. The package script verifies the built JAR's recorded patch fingerprint. The patch README also records how overlays were reconciled when moving the Forge baseline: changes were given back where upstream had adopted them, retained where still needed, or adapted where upstream code had changed.

This is a strong provenance and release-integrity practice. It does not eliminate the ongoing cost of reviewing full-file overlays against upstream changes.

### 4.1 Version-distance check

The Proliferate Forge baseline `59f88f8f8e79f15e79fb993e5833ef74e2a562d0` is an ancestor of Goldforge's inspected `forge-upstream` head `76c6d508aa37b6257b91bdb09289c8195bb6ce7a`. GitHub's commit comparison reports the current reference is **74 commits ahead** of Proliferate's pinned baseline.

This is not a statement that all 74 commits conflict with Proliferate's patches. It does show that the current Proliferate snapshot is not a direct demonstration of compatibility with Goldforge's latest upstream reference. A real synchronization rehearsal would be needed to measure patch conflicts, adaptations, and regression risk.

## 5. Important concurrency lesson

Proliferate's patch README documents a concrete failure discovered when several games ran at once: Forge's lazy token cache was not synchronized. Two games creating tokens concurrently could trigger a `ConcurrentModificationException` or leave game threads spinning in a hash-multimap lookup. Proliferate synchronized the token-cache access methods and returned a copy from `iterator()`.

Treat this as a **reported and documented Proliferate engineering finding**, not a defect independently reproduced in this comparison.

The Goldforge worker proof uses separate JVM processes as the intended isolation boundary. That reduces exposure to process-global Forge statics and caches across jobs, but it does not establish that every Forge subsystem is thread-safe inside a worker, nor does it validate running multiple games concurrently within one JVM. Any future in-process parallel-game design needs a targeted audit of static caches, lazy resource loading, random-number state, IDs, and shared collections, followed by concurrency stress tests.

## 6. Comparison with Goldforge's current evidence

### 6.1 Goldforge's worker proof is narrower and more isolated

The worker proof branch adds `forge-worker` as an additive Maven module. Its POM depends on `forge-ai`, which brings in `forge-game` and `forge-core`; TestNG is test-scope only. Its README explicitly excludes runtime dependencies on `forge-gui`, `forge-gui-desktop`, mobile GUI modules, Swing, AWT, JavaFX, audio, image, and desktop services.

The inspected `HeadlessBootstrap` initializes language, dynamic game data, card/token readers, editions, formats, AI profiles, and static AI data without calling `FModel` or loading Forge GUI preferences. The inspected `ResourceManifest` lists 15 entries (9 required, 6 optional), but the combined M0.5 audit identifies missing content validation and resource-closure concerns, including `blockdata/printsheets.txt`, reachable lazy blockdata, and `cardsfolder/cardsfolder.zip`.

The PR state was rechecked during this comparison:
- PR #34: open/unmerged, head `0b98c450fbbe997e4239815e0e654fcbee719a77`.
- PR #35: open/unmerged, head `cc27cc173afb19b00f3307448b288c58a794896e`.
- PR #36: open/unmerged, head `26f75ad20edc31f00e8f966fb7d90d45174c7b6c`, based on `m05/worker-two-four-player`.

No `forge-worker` module is present in the inspected `develop` root POM. The worker findings are therefore proof-branch evidence, not integrated `develop` behavior.

### 6.2 Goldforge should not confuse module boundaries with resource ownership

Goldforge's worker has no `forge-gui` runtime dependency on the tested path, but it reads resources located under `forge-gui/res`. Proliferate reinforces the need to distinguish:
- Java/module dependency boundaries;
- resource ownership and runtime closure;
- package-time resource selection;
- optional product UI and local-play dependencies.

A resource directory can remain authoritative even when the Java module hosting it is not on the worker classpath. Conversely, removing an unused resource from a distributable is not the same as deleting its source or the code that may consume it.

### 6.3 Proliferate is not a drop-in replacement for Goldforge's M0.5 work

Proliferate's bridge and product workflows are useful reference implementations, but adopting them would bring a broad application scope (live table, friends/online play, deck builder, collection, card updates, and its own large patch set) that is not Goldforge's accepted product boundary. Goldforge's core remains Commander-first deck testing, goldfishing, AI-vs-AI simulation, evidence, and recommendations; human multiplayer and hosted rooms remain out of scope.

## 7. Lessons and research recommendations (not decisions)

1. **Keep product UI replacement separate from engine dependency reduction.** A custom UI can replace Forge's visible application without removing Forge GUI modules from the build or runtime.
2. **Treat resource pruning as a packaging task with evidence.** Inventory consumers, distinguish required resources from optional assets, and test packaged output. Proliferate's selective exclusions are a useful example; its retention of quest precons demonstrates why directory names alone are not enough.
3. **Preserve a custom headless adapter only where its contract is understood.** Proliferate's `ForgeHeadlessGui` shows one way to satisfy Forge's `IGuiBase` contract without Swing, but its normal desktop path still uses `GuiDesktop`. Goldforge's separate worker bootstrap avoids that contract but must track upstream initialization changes.
4. **Prefer additive Goldforge integration over large recurring source overlays.** Proliferate's 159 Java overlays demonstrate the maintenance and review burden that can accumulate when application needs, AI changes, and engine fixes are carried as full-file replacements.
5. **Use explicit patch provenance and refresh verification if Forge patches are unavoidable.** Record the baseline SHA, reason and owner for every deviation, whether upstream has adopted it, and compile/test/package evidence after each refresh. Proliferate's fingerprint and package checks are useful process references.
6. **Test concurrency assumptions explicitly.** Proliferate's token-cache finding is a concrete warning against assuming Forge statics and lazy caches are safe for concurrent games in one process.
7. **Keep separate evidence for headless batch and local interactive play.** Proliferate's desktop GUI adapter and Goldforge's headless worker solve different host requirements. Goldforge's optional local human-vs-AI path still needs its own dependency map and proof.

### Suggested follow-up order

- Continue the already identified P27-1 resource/bootstrap closure and validation work as a separately assessed proof. Use Proliferate's resource packaging as a comparison point, not as a substitute for Goldforge's own resource manifest and tests.
- During the M0.5.5 adapter and upstream-sync research, compare Goldforge's initialization contract and patch/update strategy against Proliferate's overlay/fingerprint workflow.
- Keep local human-vs-AI analysis separate from headless worker work; Proliferate does not remove the need for Goldforge's own #28 proof.
- If future work proposes in-process parallel games, require a shared-state/concurrency audit and stress test before accepting the architecture.

These are research recommendations only. They do not reprioritize or authorize implementation of any M0.5 task.

## 8. Evidence and limitations

**Inspected in this comparison:**
- Proliferate `README.md`, `engine/FORGE_COMMIT`, `engine/patches/README.md`, `bridge/Launcher.java`, `bridge/src/mtgar/bridge/LiveGame.java`, `Platform.java`, `ForgeHeadlessGui.java`, and `tools/package-app.ps1`.
- Proliferate repository tree and tracked `engine/patches` file counts.
- Goldforge `develop` root POM, combined M0.5 audit, and the worker POM/bootstrap/manifest/README from the unmerged `m05/worker-two-four-player` proof branch.
- Live GitHub PR metadata for #34–#36 and the Forge commit comparison from Proliferate's pinned baseline to Goldforge's current `forge-upstream` head.

**Not run in this comparison:**
- No Proliferate or Goldforge checkout/build was performed.
- No Maven `dependency:tree`, class-load trace, packaged-size measurement, application launch, game simulation, resource deletion experiment, patch-application rehearsal, or concurrency stress test was run.
- No runtime compatibility claim is made beyond the prior Goldforge worker experiments already labeled **Reported** in `M0.5-FOUNDATION-AUDIT.md` and Proliferate's own documented patch rationale.
- The 74-commit upstream distance is a Git history comparison, not a patch-conflict count or compatibility result.

## 9. Sources

- [Proliferate repository](https://github.com/cmiles7888/Proliferate)
- [Proliferate engine patch inventory and refresh notes](https://github.com/cmiles7888/Proliferate/blob/main/engine/patches/README.md)
- [Proliferate launcher](https://github.com/cmiles7888/Proliferate/blob/main/bridge/Launcher.java)
- [Proliferate Forge platform adapter](https://github.com/cmiles7888/Proliferate/blob/main/bridge/src/mtgar/bridge/Platform.java)
- [Proliferate headless GUI adapter](https://github.com/cmiles7888/Proliferate/blob/main/bridge/src/mtgar/bridge/ForgeHeadlessGui.java)
- [Proliferate live game integration](https://github.com/cmiles7888/Proliferate/blob/main/bridge/src/mtgar/bridge/LiveGame.java)
- [Proliferate packaging script](https://github.com/cmiles7888/Proliferate/blob/main/tools/package-app.ps1)
- [Goldforge combined M0.5 foundation audit](M0.5-FOUNDATION-AUDIT.md)
- [Goldforge architecture principles](ARCHITECTURE.md)
- [Goldforge roadmap](ROADMAP.md)
