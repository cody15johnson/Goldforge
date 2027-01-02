# External Project Lessons and Goldforge Design Reference

**Status:** Research/design reference; not an implementation authorization  
**Prepared:** 2026-12-24  
**Repository:** https://github.com/cody15johnson/Goldforge

## 1. Purpose and decision

This document consolidates the external-project audit into an implementation-oriented reference for Goldforge and its local coding agent.

Goldforge remains based on MTG Forge. The external projects are references for selected ideas, not proposed replacement foundations. Do not copy code from these projects without a separate license and provenance review.

Keep four evaluation dimensions distinct:
- **Rules correctness:** Did the engine resolve the game and card interactions correctly?
- **AI decision quality:** Did the pilot make strategically sensible decisions?
- **Simulation throughput:** How quickly and reliably can games be executed?
- **Analytical validity:** Do the resulting metrics support the conclusions being drawn?

A high win rate does not establish rules correctness or AI strength. Correct game execution does not establish that the pilot is strategically strong.

## 2. Executive recommendations

### Adopt as design principles

1. Capture structured game events from Forge's event system; do not build analytics around parsing human-readable console output.
2. Give every run and game durable provenance: immutable deck snapshots/hashes, engine and card-data versions, AI/controller configuration, seed, seats, opponents, rules settings, and termination status.
3. Treat baseline-versus-variant testing as a controlled experiment. Match seeds and conditions where possible, rotate seats, and retain incomplete and negative results.
4. Separate observed facts, deterministic derivations, and heuristic classifications in storage and user-facing reports.
5. Display sample sizes, uncertainty, coverage gaps, and known biases alongside results.
6. Make every diagnostic traceable to the games and events that support it.
7. Validate engine/card correctness independently of win-rate testing, using targeted interaction tests, illegal-action checks, and runtime invariants.
8. Keep the UI responsive during long simulations; make batch execution cancellable, observable, and resource-aware.
9. Keep solitaire goldfish consistency tests separate from full-game matchup strength.
10. Treat recommendations as hypotheses. A suggested swap is not an improvement until it survives controlled evaluation.

### Prototype or investigate after foundations

- Adaptive sampling: allocate more simulations to ambiguous candidates, with sequentially valid stopping rules.
- Common random numbers (matched seeds) for variant comparisons.
- A per-run simulation trust/coverage report.
- Calibration against external tournament or known-deck results where reliable ground truth exists.
- Goldfish consistency diagnostics for opening hands, mulligans, land drops, mana, and early ramp.
- Replay samples and decision/event traces to explain surprising results.
- Parallel batch simulation after deterministic isolation and resource limits are established.

### Do not copy uncritically

- Card win rate when cast/seen as a causal measure of card quality.
- Heuristic “turning point” or “causal pivot” labels as proof of causation.
- Ratings without uncertainty, matchup context, or adequate samples.
- Simplified goldfish models as substitutes for complete rules-engine games.
- Card-count coverage percentages as proof that interactions are correct.
- Adaptive p-values or repeatedly inspected ordinary confidence intervals without sequential/multiple-testing safeguards.
- Project-reported throughput or coverage claims as independently verified benchmarks.
- Proprietary or license-incompatible code.

## 3. Project-by-project findings

### Grimório — Forge-native telemetry and deck diagnostics
Repository: https://github.com/hubertdungen/grimorio

**Useful lessons**
- Integrates with Forge's event bus and emits structured records for zone changes, hand/library state, tapping, counters, attachments, player status, eliminations, and other game transitions.
- Uses a Python orchestration layer for jobs, timeouts, cancellation, retries, resource-aware concurrency, and result processing.
- Provides diagnostics such as cards seen/played/stranded, damage and other effects, battlefield presence at victory, threat categories, and explainable swap suggestions.
- Demonstrates that ordinary Forge logs are not necessarily sufficient for detailed card-level analytics; direct event instrumentation is the stronger integration point.

**Limitations**
- The inspected normal orchestration path did not pass a fixed seed to the Java launcher, despite the launcher accepting one.
- Card “win rate when played/seen” is descriptive association, not causal card value. Selection and game-state confounding remain.
- Some effect attribution is heuristic; a structured event stream is not automatically a complete causal graph.
- Recommendations are explainable, but the inspected workflow did not demonstrate a verified matched-seed A/B loop for candidate swaps.
- License caution: the current LICENSE/NOTICE indicate PolyForm Noncommercial for main application code and GPL-3.0 for specified extensions, while repository metadata has shown GPL labeling. Do not reuse code until exact files and license interpretation are reviewed.

**Goldforge application:** Use the Forge event-bus integration concept and card-level diagnostic questions. Build a versioned event schema, provenance, evidence lineage, and controlled recommendation validation more rigorously.

### Commander Playtester — local-first simulation UX and uncertainty
Repository: https://github.com/RafaelAugustScherer/commander-playtester

**Useful lessons**
- Keeps the engine in a Web Worker so simulation does not block the interface.
- Uses deterministic per-match seed derivation from a run seed and match index.
- Reports wins by seat, match length/action count, and a Wilson interval for win rate.
- Separates quick goldfish consistency checks from full multiplayer games.
- Pins engine artifacts with version/hash metadata and has an engine smoke-test concept.

**Limitations**
- Uses Phase WASM rather than Forge.
- Its batch experience is sequential and designed for an interactive 1–50 game range, not high-throughput optimization.
- Its goldfish model is intentionally simplified: mulligan heuristics, land drops, and greedy ramp casting are not full-game strategic play.
- The overall Wilson interval does not adjust for seat, matchup, opponent, or repeated testing.
- Seat summaries do not by themselves prove balanced seat rotation.

**Goldforge application:** Adopt responsiveness, cancellable progress reporting, per-game seed derivation, engine-artifact pinning, and simple uncertainty display. Extend seed and provenance handling to full immutable experiment inputs.

### auto-goldfish — paired randomness and adaptive search
Repository: https://github.com/jmusiel/auto-goldfish

**Useful lessons**
- Implements common-random-number comparisons: baseline and candidate configurations are evaluated using matched seeds, then paired differences are analyzed.
- Uses adaptive sampling/racing so ambiguous candidates receive more simulations.
- Factors some deck construction variables (such as land, draw, and ramp counts) before exploring combinations.
- Offers per-card marginal diagnostics and replay samples.

**Limitations**
- It is primarily a simplified solo goldfish simulator, not a complete MTG rules engine with opponents and interaction.
- Its optimizer mainly explores land counts and synthetic draw/ramp archetypes, not arbitrary named-card substitutions.
- Per-card marginal comparisons are observational and can be confounded.
- The inspected factored optimizer's p-value handling for some transformed consistency/floor objectives did not directly test the transformed objective. Do not copy the statistical implementation without independent review.

**Goldforge application:** Borrow matched-seed experimental design and adaptive allocation as future methods. Use Forge games as the authoritative evaluator for actual matchup claims; keep goldfish metrics as a separate consistency dimension.

### Tolaria — trust reports, coverage, calibration
Repository: https://github.com/Locke-Werks/tolaria

**Useful lessons**
- Attaches a simulation trust report to results: engine/compiler versions, seed, deck snapshots, coverage tiers, dropped text clauses, pilot warnings, panics, and forced draws/time limits.
- Distinguishes full, partial, proxy, and unplayable card implementations and reports unsupported clauses.
- Compares simulated matchup results with tournament data and exposes calibration error.
- Records seeds and replay references and supports parallel simulation.

**Limitations**
- Its AI is a relatively simple greedy/one-ply pilot; the engine has documented missing rules/effects.
- Its own reported Modern calibration error is substantial, which is useful transparency but not proof of predictive strength.
- Commander calibration is not supported by the described calibration harness.
- Its inspected Commander pod runner rotates the starting player but retains the user's deck in seat zero.
- Its reported performance is project-reported on developer hardware, not independently reproduced.

**Goldforge application:** Adopt per-run trust/coverage reports and calibration as first-class concepts. Report unsupported or partially modeled cards and known limitations instead of allowing aggregate win rates to imply complete fidelity.

### MTG Carlo — product workflow and controlled deck tuning
Website: https://mtgcarlo.com/

**Useful lessons**
- Publicly describes matchup/gauntlet simulation, multiplayer Commander, seat rotation, card-level analysis, replays, deck tuning, and an external API.
- Its tuning workflow compares original and modified lists against the same opponents and shuffles, keeping the replacement in the original card position.
- Publishes methodology and validation limitations for Commander bracket estimation, including confidence and examples where classification does not match labels.

**Limitations**
- The simulation engine is proprietary; API access is account-based and rate-limited.
- API games may be retained to improve the service's AI; privacy and data handling need consideration before sending private decklists.
- Public card-support claims and product outcomes are not independent proof of perfect rules fidelity.

**Goldforge application:** Use as a product/UX benchmark and a reference for paired deck tuning and broad opponent fields. Do not make it a required runtime dependency or send private decks without explicit user authorization.

### HexDek — correctness harness, event analytics, and modular AI
Repository: https://github.com/hexdek-labs/HexDek

**Useful lessons**
- Separates card/rules correctness tests, runtime invariants, tournament execution, event analytics, and AI interfaces.
- Includes targeted interaction testing and negative-legality checks, not only end-to-end win/loss tests.
- Uses structured event streams for post-game analytics and supports different event-retention policies.
- Provides a replaceable AI/pilot boundary and parallel tournament execution.
- Records seed contracts and exposes analytics such as card lifecycles, combat, resources, and interaction patterns.

**Limitations**
- Its “causal pivot” is a heuristic evaluator-score turning point, not a causal counterfactual.
- Card rankings are observational and may mix denominators or exposure units; treat as exploratory until metric definitions are independently verified.
- Its composition prior validation is based on limited synthetic all-AI self-play and has acknowledged pilot-strength and coverage assumptions.
- A seed contract is only reproducible if it binds all relevant inputs, including immutable deck contents and AI settings.
- Some rich observations are not available in database-only historical paths unless the relevant event persistence is enabled.
- Project-reported throughput and invariant results are not independent evidence of complete rules correctness.

**Goldforge application:** Adopt the testing philosophy (targeted interactions, illegal-action tests, invariants), event-driven analytics, explicit AI interfaces, and durable provenance. Treat causal-sounding labels and card rankings conservatively.

### Autotrice and Phase — related references

These projects are covered more fully by Goldforge issues #10 and #9.
- **Autotrice:** reference for rules-automation coverage, manual-play preservation, and multiplayer Commander stress testing. Project-reported coverage figures are not equivalent to independent correctness validation.
- **Phase:** reference for alternative AI architecture, matchup harnesses, seeded suites, and policy attribution. It remains a research comparison, not a reason to replace Forge.

## 4. Goldforge baseline: what already exists

The repository audit found:
- A headless Forge simulation runner (SimulateMatch) with repeated games, multiplayer support, seed input, and AI profile configuration.
- Forge's typed GameEvent hierarchy and Game.subscribeToEvents(...) event integration point.
- Existing replay recording.
- Existing AI simulation infrastructure, including game copying and Flat Monte Carlo decision refinement.
- FlatMonteCarloStats records rollout counts, decision reasons, latency percentiles, failures, and cards that could not be simulated.
- Existing M0.5.1 headless result-classification work in PR #6. At the time of this audit it was open and unmerged; verify its current state before building on it.

**Important gaps identified**
- No established normalized, durable, versioned game-event history for analytics.
- No complete per-game provenance contract tying immutable deck content, engine/card data, AI configuration, seed, seats, and opponents together.
- A global batch seed is not equivalent to independent per-game seeds and matched-pair reproducibility.
- No complete controlled deck-variant experiment workflow.
- No integrated statistical confidence/bias reporting for deck comparisons.
- No complete card-level evidence/diagnostics system.
- No established per-run trust report combining card coverage, unsupported effects, pilot warnings, and execution failures.
- No dedicated card-interaction correctness harness matching the breadth of the HexDek testing philosophy.
- No demonstrated high-throughput parallel batch runner; measure before assuming current execution is parallel.

These are audit findings, not claims that no related code exists anywhere. Re-check the current branch and implementation before each ticket is started.

## 5. Proposed Goldforge backlog

Existing issues #12–#15 capture the core telemetry, diagnostics, paired experiments, and statistical reporting work. Incorporate the cross-project lessons into these issues rather than creating duplicates.

| Issue | Consolidated scope | Main references |
|---|---|---|
| [#12 Structured Game Telemetry](https://github.com/cody15johnson/Goldforge/issues/12) | Versioned Forge event schema, event persistence, event ordering, hidden information, telemetry profiles, immutable game identity | Grimório, HexDek |
| [#13 Card-Level Diagnostics](https://github.com/cody15johnson/Goldforge/issues/13) | Observed/derived/heuristic metric catalogue, card lifecycle, stranded-card context, threat/loss diagnostics, evidence lineage | Grimório, HexDek |
| [#14 Paired Deck-Variant Experiments](https://github.com/cody15johnson/Goldforge/issues/14) | Common random numbers, immutable deck variants, matched opponents/seeds, seat rotation, incomplete-pair handling, broad gauntlets | auto-goldfish, MTG Carlo, Commander Playtester |
| [#15 Statistical Confidence and Bias Controls](https://github.com/cody15johnson/Goldforge/issues/15) | Paired methods, sequential stopping safeguards, multiple testing, uncertainty, confounding, practical significance | Commander Playtester, auto-goldfish, Tolaria, HexDek |

Additional proposed issues:

### Targeted Card-Interaction Correctness Harness
Design tests that instantiate controlled game states and verify card behavior, legal/illegal actions, interaction pairs, and runtime invariants. Keep this independent from AI win-rate tests. Track coverage by card/ability/interaction and preserve reproducible failure cases.

Reference: HexDek Thor/Feynman concepts. Forge remains the implementation engine.

### Simulation Trust and Rules-Coverage Report
Design a per-run report showing card implementation coverage, unsupported/partial effects, engine/card-data versions, pilot warnings, crashes, timeouts, forced draws, telemetry gaps, and known bias direction. Results with material coverage gaps should be visibly qualified.

Reference: Tolaria trust/coverage reports; HexDek provenance and diagnostics.

### Goldfish Consistency Diagnostics
Design a fast, explicitly non-gameplay analysis for opening hands, mulligans, land drops, mana availability, color access, early ramp, and consistency distributions. Keep it separate from opponent matchup win rate and do not use it as proof of deck strength.

Reference: auto-goldfish and Commander Playtester.

## 6. Recommended sequence and dependencies

1. Resolve and merge/reconcile the M0.5.1 headless result-classification work before building further automation on the runner.
2. Define immutable run/game provenance and per-game seed behavior, coordinated with existing Epic #1 versioning/experiment work.
3. Design the event schema and capture proof of concept (#12).
4. Design the trust/coverage report and targeted correctness harness at the specification level; both should feed into experiment evidence-quality gates.
5. Define diagnostics (#13) against actual event availability and evidence grades.
6. Define paired variant experiments (#14) with seed/seat/opponent matching.
7. Define statistics (#15), including sequential testing and multiple comparisons, before broad optimization.
8. Add goldfish consistency diagnostics as a separate report path.
9. Only then consider automated candidate generation and recommendation ranking.

No implementation should be started merely because an idea appears in this reference. Each ticket's scope, dependencies, acceptance criteria, and explicit authorization govern execution.

## 7. External references

- Grimório: https://github.com/hubertdungen/grimorio
- Commander Playtester: https://github.com/RafaelAugustScherer/commander-playtester
- auto-goldfish: https://github.com/jmusiel/auto-goldfish
- Tolaria: https://github.com/Locke-Werks/tolaria
- MTG Carlo: https://mtgcarlo.com/
- HexDek: https://github.com/hexdek-labs/HexDek
- Autotrice research: [Goldforge issue #10](https://github.com/cody15johnson/Goldforge/issues/10)
- Forge vs Phase research: [Goldforge issue #9](https://github.com/cody15johnson/Goldforge/issues/9)
- Broader automated simulation/analytics research: [Goldforge issue #11](https://github.com/cody15johnson/Goldforge/issues/11)

## 8. Audit limitations

This is a source-level research audit, not a formal security, licensing, rules-correctness, or performance certification. Source files and project documentation were inspected, but external projects were not independently built or benchmarked as part of this work. Project-reported metrics are labeled as such. Revalidate repository state, branch, licenses, and implementation details before adopting any specific technique.


### Proliferate — closest end-to-end desktop product reference
Repository: https://github.com/cmiles7888/Proliferate

**Why it matters:** Proliferate is a primary product/workflow reference for Goldforge. It is built around Forge rather than replacing the rules engine, and demonstrates a desktop application combining deck import/validation, AI-vs-AI Commander testing, reports, local history, card-data updates, and a pinned-engine refresh workflow.

**Useful patterns**
- A local Java application server with a lightweight browser UI and a clear bridge between application workflows and Forge.
- Full-game AI testing, including Commander pods, alongside deck import, validation, matchup reports, CSV/JSON exports, and mana/card diagnostics.
- Separate card-data synchronization from engine refresh; validate scripts against the installed engine, verify content hashes, stage updates, back up local files, and support rollback.
- Pin Forge to an exact commit and refresh through a build/test/reviewed-PR workflow rather than blindly following upstream.
- Preserve per-game seed assignment and detailed run records; use explicit experiment manifests when comparing variants.

**Limitations and cautions**
- Its optimizer is a heuristic candidate planner based on role, curve, theme, corpus frequency, and popularity. It does not establish that suggested swaps improve outcomes through controlled simulations.
- Same-seed behavior is not a complete deterministic replay guarantee. Goldforge should bind all relevant RNG, thread, AI, deck, engine, and configuration inputs and test replay empirically.
- Its paired-run comparison helper does not validate every experimental condition (including all opponent seats, per-game seeds, and complete run configuration).
- Early-ended “likely wins” are included in its reported win tally/interval; Goldforge should keep inferred outcomes separate from completed-game estimates.
- Its application shell is coupled to a broader product surface (live play, social/multiplayer, collection, deck builder, Deck Lab, and settings). The shell is not a drop-in Goldforge UI, though backend workflows and launcher patterns are valuable references.
- Its engine-refresh workflow and patches demonstrate that upstream drift is recurring maintenance work. Build/test success alone is insufficient; Goldforge should add representative gameplay, interaction, determinism, and performance regression checks.
- Review component-level GPL/NOTICE and attribution obligations before copying code. Conceptual and workflow inspiration does not itself authorize code reuse.

**Goldforge application:** Keep Proliferate as a primary product reference alongside Grimório. Adopt the workflow patterns for deck import/validation, batch testing, reporting, local run history, card-data update safety, and reviewed Forge refreshes. Improve on it with immutable run provenance, validated paired experiments, exact-versus-inferred outcomes, trust/coverage reporting, and simulation-backed recommendations. Do not decide to fork it without a separate cost, licensing, architecture, and upstream-maintenance comparison.

A deeper, dated source-level audit—including RNG findings, optimizer candidate provenance, updater behavior, engine-refresh workflow, application-shell assessment, and statistical caveats—is recorded in [Goldforge issue #11](https://github.com/cody15johnson/Goldforge/issues/11).

### IronSmith — compiler-first rules-engine and browser-play reference

Repository: https://github.com/Chiplis/ironsmith  
Initial inspected revision: `65c253e64a8701e408b2665fe99cb091c7f5d020` (2027-01-01)  
Goldforge tracking: [Issue #43](https://github.com/cody15johnson/Goldforge/issues/43)  
Initial audit: [IRONSMITH-INITIAL-DESIGN-AUDIT.md](IRONSMITH-INITIAL-DESIGN-AUDIT.md)

**Why it matters:** IronSmith is a useful independent comparison because it takes a substantially different approach from Forge: Oracle text is compiled through a staged Rust pipeline into executable card definitions, consumed by a deterministic rules engine, and packaged for browser execution. Its strongest immediate reference value is architectural separation and the way it exposes card support, reproducible positions, and diagnostics to users.

**Promising design lessons (initial source-level review)**
- Keep card-text source preparation, syntax/grammar recognition, typed semantic representation, reference resolution, and runtime lowering as explicit phases. Keep one facade responsible for composing the phases so dependency direction remains acyclic.
- Preserve source provenance and spans through parsing. Typed semantic facts should drive behavior; diagnostic annotations should remain diagnostic/presentation metadata.
- Compile card definitions ahead of gameplay and distribute them as versioned/bundled artifacts. The indexed catalogue uses independently compressed chunks, lazy reads, bounded cache retention, and structural range/size validation.
- Keep the runtime engine independent of a concrete card registry through a narrow catalogue interface.
- Make support/fidelity thresholds and unsupported-card diagnostics visible. A card-support score is an eligibility signal, not proof of rules correctness.
- Treat deterministic seeds, exact board snapshots, puzzle links, and event/diagnostic reports as first-class debugging and experiment workflows.
- Separate ordinary multiplayer trust assumptions from stronger verification modes; describe precisely what is and is not verified.

**Limitations and cautions**
- The public README's broad format/card-support statements are project claims, not independently validated here. Its seeded Random Game feature is described as 1v1 even though separate multiplayer lobbies describe Commander games with up to four players.
- The browser UI is the primary documented experience. Native desktop packaging and Goldforge-style headless batch orchestration have not been demonstrated in this review.
- The local duel AI is a distinct heuristic/search-based component. The AI README itself reports a 50–43–3 result over 96 scheduled games against a previous checkpoint and says this did not establish a statistically significant advantage. This is not evidence of strong Commander AI.
- The README states the verified multiplayer protocol has not had an independent security review and lists meaningful limitations. Do not treat cryptographic claims as a security certification.
- Root licensing is dual `BUSL-1.1 OR AGPL-3.0-or-later`; individual Rust/UI packages declare AGPL, the Forge AI port is separately GPL-3.0-or-later, and vendored components have their own licenses. Do not assume uniform licensing or reuse permission.
- GitHub reports a very large repository size. The current audit has not attributed that size to history, assets, generated artifacts, or other content; investigate before considering checkout/build costs.

**Goldforge application:** Retain IronSmith as an architecture and product-design reference, not a replacement foundation. The most transferable concepts are staged compilation with provenance, precompiled immutable card artifacts, lazy catalogue access, narrow engine/catalogue interfaces, explicit support gates, reproducible board fixtures, and user-facing diagnostics. Forge remains the authoritative engine. No implementation, dependency, port, or foundation change is implied.

