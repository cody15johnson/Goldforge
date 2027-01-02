# IronSmith — Initial Design Audit

**Status:** Exploratory research; no adoption or implementation authorization  
**Prepared:** 2027-01-02  
**Goldforge tracking:** [Issue #43](https://github.com/cody15johnson/Goldforge/issues/43)  
**Project:** [Chiplis/ironsmith](https://github.com/Chiplis/ironsmith)  
**Inspected revision:** `65c253e64a8701e408b2665fe99cb091c7f5d020` (`main`, commit dated 2027-01-01)  
**Task type:** Research/design only; read-only source and documentation inspection

## 1. Purpose and boundary

This is an initial audit to identify design choices Goldforge could learn from IronSmith. It is not a complete technical review, runtime proof, security assessment, rules-correctness certification, legal opinion, or recommendation to replace Forge.

Goldforge remains a Forge-derived, Commander-first simulation and deck-analysis application. Forge remains the authoritative rules/game engine. Desktop/local-first remains strongly preferred; browser deployment is exploratory. The P27-1 resource experiment and current foundation sequence are independent and must not be delayed or reopened by this review.

The review distinguishes:
- **Inspected:** visible repository source/configuration/docs examined at the pinned revision.
- **Reported:** claims or results stated by IronSmith documentation.
- **Inferred:** design implications reasoned from inspected structure.
- **Unverified:** behavior or quality not demonstrated by this read-only audit.

## 2. Executive assessment

IronSmith is worth retaining as a serious architecture and product-design reference. Its strongest design contribution is not simply “Rust instead of Java” or “browser instead of desktop.” It is the explicit separation of a card-text compiler, typed semantic model, runtime engine, compiled card catalogue, browser/CLI adapters, and multiplayer verification layer.

The most promising transferable choices are:

1. A staged compiler with strict ownership and dependency direction.
2. Source provenance and typed semantic facts carried through compilation.
3. Precompiled card artifacts separated from the runtime engine and served through an indexed, lazy, bounded catalogue.
4. A narrow card-catalogue interface at the engine boundary.
5. Explicit card-support/fidelity gates and diagnostics instead of silently accepting incomplete definitions.
6. Reproducible test positions, seeded generation, and shareable puzzle fixtures.
7. User-facing game logs and diagnostic reports that make failures inspectable.
8. Explicitly separated multiplayer trust models.

These are design references only. Some concepts may already be available in Forge or Goldforge and should be evaluated as adapters/workflows rather than reasons to build parallel systems.

## 3. What was inspected

### Repository and product structure

**Inspected**
- Root `README.md`, `LICENSE.md`, workspace `Cargo.toml`.
- Rust workspace manifests for engine, compiler facade, compiler grammar, compiler lowering, and compiler semantic crates.
- `crates/ironsmith-engine/src/lib.rs`, `session.rs`, and representative compiler/catalogue source.
- `crates/ironsmith-card-catalog/src/lib.rs`.
- `web/ui/src/App.jsx`, `GameTable.jsx`, and `web/ui/package.json`.
- `web/relay/package.json`.
- `crates/ironsmith-duel-ai/README.md`.
- Architecture documents: `parser-final-ownership.md`, `parser-lowering-dry.md`, `effect-composition.md`, and `mental-poker-ironsmith-multiplayer.md`.

**Repository state**
- The reviewed revision is pinned above; it is not a statement about later changes.
- GitHub's repository metadata reported a size of approximately 3 GB in the intake review. The cause was not established. The visible tree includes many custom-set image assets, but the review did not calculate their share or distinguish current-tree size from Git history.
- The README documents a Rust workspace, browser UI, relay, CLI, deck catalogue tooling, and generated card artifacts.

**Not inspected in this first pass**
- Every engine/compiler source module, every integration test, the complete frontend component tree, all vendored licenses, full CI/release history, and the full generated-data pipeline.
- No local clone was made.

## 4. Design findings

### 4.1 Staged Oracle-text compiler

**Inspected**

The workspace separates compiler concerns into crates for source, syntax, AST, semantic representation, reference resolution, grammar, lowering, and a top-level compiler facade.

The architecture note `architecture/parser-final-ownership.md` assigns three ownership roots:
- `front_end/`: document preparation, grammar, structured recognition outcomes, and semantic-document construction;
- `model/`: compiler facts, provenance, typed symbols/references, control flow, canonical AST, and traversal;
- `lowering/`: the materialization boundary from validated AST nodes to runtime objects.

The compiler facade's `src/lib.rs` says it owns no individual phase and is the only place that composes grammar recognition with lowering. The grammar and lowering crates therefore do not depend on each other in the production graph. The grammar manifest documents a dev-dependency used by tests and explicitly distinguishes that test-only coupling from the production dependency graph.

**Inferred — transferable lesson**

A pipeline with named phases and a single composition point makes dependency direction auditable. It also provides natural places to classify failures: source normalization, syntax, grammar recognition, semantic resolution, validation, or lowering.

This is especially relevant if Goldforge ever needs to interpret imported card text, validate card metadata, or expose card-support diagnostics. It does not justify replacing Forge's existing card scripts or rules model.

**Caution**

This is a large, specialized compiler architecture with substantial maintenance cost. Goldforge should not recreate it unless a concrete Forge limitation justifies doing so. Forge's current card scripts and loaders remain authoritative.

### 4.2 Provenance and typed semantic information

**Inspected**

The compiler API defines `TextSpan` and `ParseAnnotations`, including original and normalized lines, character maps, and tag spans. The source crate exposes document/CST and provenance modules. The grammar crate re-exports typed semantic structures for references, scopes, symbols, control flow, effects, and other rules concepts.

The parser/lowering checklist says behavior-changing parser facts should be typed; `ParseAnnotations` should remain for diagnostics, source spans, text maps, and presentation support.

**Inferred — transferable lesson**

Goldforge's simulation and recommendation evidence should preserve the distinction between:
- source evidence;
- normalized/derived semantic facts;
- diagnostic annotations;
- runtime behavior;
- heuristic interpretation.

For recommendations, this reinforces the need to show where a classification or claim came from rather than treating all extracted data as equally authoritative.

### 4.3 Compiler/runtime separation and effect composition

**Inspected**

The top-level compiler facade produces runtime `CardDefinition` values. The engine crate exposes gameplay state/session APIs and a `CardCatalog` trait rather than requiring a specific catalogue implementation.

The effect-composition architecture note distinguishes public serialized effect payloads from transient internal execution programs. It emphasizes retaining transaction boundaries for effects that require simultaneous actions, replacement ordering, entry-time changes, or a shared payment lifecycle.

**Inferred — transferable lesson**

Keep external formats and authored descriptions separate from runtime execution structures. Preserve exact lifecycle/transaction ownership when composing operations; a superficially simpler sequence may change rules semantics.

For Goldforge, the applicable lesson is architectural discipline around Forge adapters and simulation orchestration—not adopting IronSmith's effect model.

### 4.4 Precompiled catalogue and lazy data access

**Inspected**

`ironsmith-card-catalog` is designed as an indexed catalogue that can be read without depending on the compiler or engine. Its reader validates a bundle header, directory, byte ranges, chunk counts, and decoded-size limits. It lazily decompresses requested chunks and retains a bounded four-chunk cache.

The README says the browser bundle contains compiled definitions, source text, aliases, and metadata; only needed chunks are decompressed. The catalogue tests visible in the library source cover round-tripping source data, missing routes, lazy loading, and bounded cache behavior.

**Inferred — transferable lesson**

Separate the card-data update/build pipeline from simulation-time lookup. An immutable, versioned data artifact can make worker startup, cache behavior, and experiment provenance easier to reason about.

Goldforge should first assess Forge's existing resource formats and loader behavior (including the P27-1 work). A second card database or compiler pipeline is not warranted by this observation alone.

### 4.5 Support gates and failure transparency

**Reported**

The README describes a card-fidelity threshold in table settings, reports deck-load issues, and restricts random-board eligibility to decks whose cards meet a selected threshold.

**Inspected**

The catalogue preserves source routes and source text even when a compiled definition is absent; its test fixture includes a route with a compile error and verifies the source can still be read.

**Inferred — transferable lesson**

Do not collapse “card exists,” “card parsed,” “card has a compiled definition,” and “card behavior is sufficiently trustworthy for this experiment” into one boolean. A simulation result should be qualified when relevant card coverage is partial or uncertain.

**Caution**

A fidelity score or support tier is not a substitute for targeted rules tests. The threshold's calibration and predictive value were not evaluated here.

### 4.6 Deterministic positions and diagnostic UX

**Reported**

The README describes:
- seeded random test positions;
- exact puzzle setup and shareable board links;
- deck import and per-seat assignment;
- deck-load issue reports;
- an event/game log with optional system events;
- engine timings, peer latency, recent actions/events, and copyable/downloadable diagnostics.

It explicitly describes random positions as generated test positions rather than replays of prior turns.

**Inferred — transferable lesson**

Goldforge's simulation workspace could benefit from saving and reopening an exact experiment fixture: deck snapshots, seat assignment, board state, seed, engine/data version, and settings. A diagnostic bundle should make a surprising result or failure reproducible without requiring a user to reconstruct the session manually.

The random-position workflow must not be confused with a real game replay or a complete Commander matchup simulation.

### 4.7 UI and workflow

**Inspected**

The app entry point lazy-loads the game table and defers starting the table on non-desktop viewports unless the mobile preview is explicitly selected. The table is assembled through context providers and a shell/layout component.

**Reported**

The README describes a table-first workflow, deck catalogue/editor, paste import, local deck testing, random games, puzzle setup, and multiplayer lobbies. It also documents desktop-specific table controls and a separate mobile preview that remains in development.

**Inferred — transferable lesson**

The table-first workflow reduces time from opening the application to trying a game, while deck import, test-position setup, and diagnostics are available from the same workspace. Goldforge should evaluate whether a simulation-focused workspace can similarly reduce navigation between deck selection, experiment configuration, execution, and result inspection.

**Caution**

IronSmith is a play client and browser-first application, whereas Goldforge's primary value is repeated deck testing and analysis. Its table UI is not automatically a suitable Goldforge simulation UI. Native desktop packaging was not demonstrated in the inspected materials.

### 4.8 Multiplayer trust model

**Reported**

The README distinguishes trusted-host play from verified play. It describes peer-to-peer connections, a relay that forwards messages without owning game state, local engine validation, cryptographic shuffle/reveal proofs, signed action transcripts, and replay-based verification.

The README also explicitly says the protocol and cryptographic library have not received independent security audits and lists limitations.

**Inferred — transferable lesson**

Trust assumptions should be explicit and separated from the game rules engine. A relay, authoritative host, local simulation worker, and rules engine have different responsibilities.

**Caution**

Goldforge does not currently need this architecture for its foundational local simulation goals. Do not adopt the cryptographic protocol without a separate threat model, implementation review, independent security assessment, and explicit product need.

### 4.9 AI and simulation evidence

**Reported**

The README describes a local duel AI. The AI package README says it is the only AI used for “Play vs AI,” describes tactical search and heuristics, and reports a 50 wins / 43 losses / 3 timeouts result across 96 scheduled games against a prior checkpoint. It explicitly states this result does not establish a statistically significant advantage.

The repository also contains a Forge AI port example, but that does not make Forge AI the active/default opponent in the documented UI.

**Inferred**

IronSmith's AI work is a potentially useful reference for search structure, tactical enumeration, and evidence-aware comparisons. It is not evidence that IronSmith currently provides a stronger Commander opponent or a mature AI for Goldforge's needs.

**Caution**

Do not compare AI strength from unlike formats, decks, seeds, or test drivers. A duel result or successful game execution is not a Commander AI benchmark.

## 5. Licensing and provenance

**Inspected**
- Root `LICENSE.md` declares `BUSL-1.1 OR AGPL-3.0-or-later`.
- The root notice says vendored code has its own licenses.
- The Forge AI port has a separate GPL-3.0-or-later notice and is excluded from the BSL grant.
- The inspected engine, compiler, compiler grammar, compiler lowering, compiler semantic, web UI, and relay manifests declare AGPL-3.0-or-later.

**Unresolved**
- Complete file-level license and provenance inventory for all crates, vendored code, generated artifacts, fonts, card frames, images, and card data.
- Whether each generated artifact inherits source terms or has additional provenance constraints.
- Whether any proposed reuse path is compatible with Goldforge's eventual distribution model.

**Recommendation**

No code reuse is recommended in this initial audit. Treat conceptual design inspiration separately from copying code, assets, data, or generated artifacts. Obtain a component-specific legal review before any reuse decision.

## 6. Comparison with Goldforge's current references

| Dimension | Forge (current foundation) | Proliferate | Phase | IronSmith |
|---|---|---|---|---|
| Primary reference value | Mature authoritative rules/game engine, card scripts/data, AI and headless execution | Closest end-to-end desktop product/workflow reference built around Forge | Alternative engine/AI and simulation research reference; prior Phase study remains the source of detail | Compiler-first engine architecture, compiled card catalogue, browser play UX, explicit multiplayer trust model |
| Goldforge fit | Foundation | Product workflow and integration patterns | Comparative research only | Design/architecture reference only |
| Main lesson | Preserve and adapt proven rules/game infrastructure | Deck workflow, AI-vs-AI testing, reporting, local history and upstream refresh patterns | Evaluate alternatives without assuming replacement | Typed staged compilation, provenance, artifacts, support gates, reproducible positions |
| Main caution | Upstream complexity and integration boundaries | Do not assume its optimizer proves improvements or that its shell is a drop-in | Revalidate findings against the pinned Phase study | Large specialized compiler, browser-first runtime, unverified AI strength, licensing/security caveats |

The Phase column is intentionally high-level in this initial IronSmith audit; no new Phase source inspection was performed for this document. Use the existing Phase study/issue for detailed claims.

## 7. Candidate design lessons for Goldforge

| Candidate | Why it may help | Goldforge disposition now |
|---|---|---|
| Compiler phase ownership and acyclic dependency graph | Makes transformations and failures auditable | Reference only; no new compiler proposed |
| Typed facts and source provenance | Supports explainable diagnostics and evidence lineage | Compare with Forge card/script/resource evidence |
| Immutable compiled card-data artifacts | Separates updates from runtime lookup | Revisit only after P27-1 resource closure |
| Lazy, bounded catalogue reads | Can control startup/memory costs | Potential future packaging/performance study |
| Explicit support/fidelity tiers | Prevents partial card coverage being hidden | Consider in simulation trust/coverage design |
| Exact board fixtures and seeded positions | Makes bugs and comparisons reproducible | Align with future experiment/run provenance design |
| Copyable diagnostic bundles | Reduces friction in debugging and agent handoffs | Candidate UX pattern |
| Separate trust models | Clarifies multiplayer authority | Defer; not a foundational local-simulation need |

No candidate is approved or promoted to Planned by this audit.

## 8. Follow-up questions for a deeper review

1. What portion of repository size is current source/assets versus historical Git objects, generated data, or other binaries?
2. How are compiler support scores produced, calibrated, and validated against actual rules correctness?
3. How does the compiler handle unsupported clauses, ambiguous text, and partial definitions at runtime?
4. What is the exact headless CLI/session contract, and can it run deterministic multi-seat Commander workloads without browser dependencies?
5. What does the AI actually control in Commander games, and what benchmark evidence exists beyond the documented duel checkpoint?
6. How are card data, Oracle text, printing metadata, and image assets updated and pinned?
7. Which CI workflows execute compiler, engine, browser, multiplayer, and artifact tests on each change?
8. What is the complete component-level license/provenance inventory?
9. What are the actual WASM/native runtime boundaries and feasible embedding options for a desktop application?

## 9. Verification limits and handoff

**Inspected:** pinned README, selected source modules, manifests, architecture notes, and Goldforge reference document.

**Reported:** IronSmith's documented format/card support, determinism, multiplayer protocol behavior, test commands, and AI duel results.

**Inferred:** potential transfer value described above.

**Not tested:** no clone, builds, tests, card compilation corpus, game execution, simulation, benchmark, desktop packaging, protocol adversarial test, or security audit was performed.

**Not changed:** no IronSmith files, Goldforge product decisions, Forge foundation decisions, roadmap priorities, or dependencies.

**Next research step:** continue with a focused source audit of the compiler support/fidelity scoring and unsupported-card path, then inspect the CLI/headless session contract and the actual Commander AI path. Keep the work read-only and within Issue #43. Any runtime proof, benchmark, build, or security test requires separate authorization.

---

## Revision-pinned evidence links

All IronSmith links below refer to `65c253e64a8701e408b2665fe99cb091c7f5d020`.

- [README](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/README.md)
- [Root license](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/LICENSE.md)
- [Workspace manifest](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/Cargo.toml)
- [Compiler facade](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/crates/ironsmith-compiler/src/lib.rs)
- [Compiler API diagnostics](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/crates/ironsmith-compiler-api/src/lib.rs)
- [Compiler phase ownership](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/architecture/parser-final-ownership.md)
- [Parser/lowering checklist](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/architecture/parser-lowering-dry.md)
- [Effect composition contracts](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/architecture/effect-composition.md)
- [Engine module boundary](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/crates/ironsmith-engine/src/lib.rs)
- [Card catalogue reader](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/crates/ironsmith-card-catalog/src/lib.rs)
- [Local duel AI notes](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/crates/ironsmith-duel-ai/README.md)
- [Multiplayer protocol architecture](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/architecture/mental-poker-ironsmith-multiplayer.md)
- [Web UI package and scripts](https://github.com/Chiplis/ironsmith/blob/65c253e64a8701e408b2665fe99cb091c7f5d020/web/ui/package.json)
