# Goldforge Feature Catalog

**Status:** Authoritative capability inventory (consolidated 2026-12-31). This catalog describes **product classification**, not implementation status or authorization. No capability is implemented, complete, or approved for a new code change merely because it appears here. See [`PRODUCT-VISION.md`](PRODUCT-VISION.md), [`SCOPE.md`](SCOPE.md), [`ROADMAP.md`](ROADMAP.md), [`DECISIONS.md`](DECISIONS.md), and [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md).

## Classification rules

- **Core** — central to Goldforge's accepted product direction and workflows; implementation may still be incomplete or unstarted.
- **Planned** — product direction explicitly recorded in an existing owner-authored decision, epic, or issue, but not authorized for implementation now. Do not classify an idea as Planned without such a record.
- **Exploratory** — worth investigating or evaluating; no commitment to build, depend on, or prioritize it.
- **Deferred** — understood and intentionally postponed, typically until prerequisites exist or separate approval is granted.
- **Out of scope** — not a Goldforge product requirement; code removal still requires separate audit, approval, and regression protection.

Status labels are direction, not a promise of scope or schedule. Any implementation still requires explicit authorization under [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md).

## Catalog

| Capability / area | Classification | Basis / existing record | Notes and boundaries |
|---|---|---|---|
| Commander-first deck testing and analysis | Core | D-002; #21; [`PRODUCT-VISION.md`](PRODUCT-VISION.md) | Initial format focus. Keep format-specific rules behind format-aware boundaries; do not assume Commander rules everywhere. |
| Headless AI-vs-AI simulation (two-player and four-player Commander pods) | Core | D-001, D-002; #21, #25, #27; M0.5 | Preserve multi-seat game rules; M0.5 runtime proofs remain incomplete; PR #37's orchestration design is merged documentation, while worker implementation PRs remain open. |
| Goldfish consistency testing | Core | Existing project vision; #18 | Measure opening hands, mulligans, land drops, color access, ramp timing, and development. Keep goldfish results separate from full-game win rates and matchups. |
| Configurable, reproducible experiments | Core | D-006; #14, #17; [`ARCHITECTURE.md`](ARCHITECTURE.md) | Record immutable deck versions, engine/card-data versions, AI/controller configuration, seeds, seats, opponents, rules settings, and experiment configuration. |
| Simulation history, per-game records, and reproducibility metadata | Core | Existing project vision; #12, #14, #17, #31 | Preserve raw records and provenance; distinguish observed facts, deterministic derivations, and heuristics. |
| Deck import/loading and construction validation | Core | Existing project vision; #1, #26; M0.5.1 | Needed to submit legal decks to simulation. Format legality, singleton, color identity, banned/restricted, and commander rules should be explainable. |
| Deck composition, role, curve, and category analysis | Core | Existing project vision; #1, #13 | Descriptive composition metrics must be distinguished from simulation-backed causal findings. |
| Matchup analysis and representative opponent testing | Core | Existing project vision; #14, #17, #31 | Evaluate across representative matchup suites and seats, not one favorable opponent or aggregate win rate. |
| Card-level diagnostics and evidence lineage | Core | Existing project vision; #13 | Candidate diagnostics are future work; associations are descriptive unless backed by controlled experiments. |
| Paired deck-variant testing | Core | D-004; #14 | Baseline versus candidate variants under matched conditions where deterministic replay permits; retain negative/incomplete results and disclose uncertainty. |
| Evidence-based card recommendations | Core | Existing project vision; D-004; #14, #15 | Recommendations are testable hypotheses, not conclusions. Do not present popularity, heuristics, or ungrounded model output as measured proof. |
| Forge AI as initial baseline and fallback | Core | D-005; M0.5.7 | Retain Forge AI as benchmark and fallback; any improvement must be measured against it. |
| Structured simulation telemetry and engine adapter boundary | Core | D-006; [`ARCHITECTURE.md`](ARCHITECTURE.md); M0.5.5, M0.5.6; #12 | Architectural direction; implementation and validation remain incomplete. |
| Transparent statistical reporting, uncertainty, and trust limitations | Core | Existing project vision; #15, #17; external-research principles | Reports disclose sample sizes, uncertainty, coverage, failures, and limitations. No "black box" confidence score. |
| Rules correctness validation and interactive test harness | Core | Existing project vision; #16; external-project lessons | Rules correctness is evaluated separately from AI quality and throughput. Existing Forge tests should be inventoried before adding harnesses. |
| Dedicated deck library, deck editor, and immutable deck versioning | Planned | #1 (owner-authored long-term epic) | Explicitly outside active M0.5 scope; implementation not authorized. |
| Collection management and collection-aware recommendations | Planned | #2 (owner-authored long-term epic) | Optional explicit constraint: owned cards, budget, locked cards, or theoretical unrestricted optimization. Not M0.5 scope. |
| Assisted, experimental, and opt-in autonomous optimization modes | Planned | D-004; #1 | Applying changes remains under user control; autonomous modes require explicit configuration and user-defined constraints. |
| Desktop application installer and updater | Planned | D-003 | Desktop with a proper installer is an accepted target; concrete deployment architecture, packaging, and update mechanisms remain undecided. |
| Stronger / Goldforge-owned AI pilots beyond the controller seam | Planned (evaluation-gated) | D-005; #30; M0.5.7 | Forge AI is the baseline; improvements or replacement require benchmarks, archetype coverage, decision-quality measures, holdout decks, regression tests, and separate approval. |
| Optional local single-player playtesting against AI | Planned (optional supporting workflow) | #4; #21, #28 | Not the primary product; no human multiplayer. Reuse Forge gameplay UI only selectively and keep separate from batch evidence. |
| AI policy evaluation and decision-quality framework | Planned (evaluation-gated) | D-005; #30 | Needed before claiming a stronger pilot. |
| Browser deployment / browser UI | Exploratory | D-003; M0.5.8; #10 | Desirable option only; no commitment. Final deployment architecture remains unselected pending M0.5 evidence. |
| Scryfall card metadata / Oracle text source | Exploratory | [`ARCHITECTURE.md`](ARCHITECTURE.md); D-001 | Candidate external source subject to current API documentation, rate limits, terms, licensing, and availability review. No dependency added. |
| Archidekt deck import | Exploratory | Existing architecture and roadmap discussions | Candidate deck-source integration only through documented or permitted interfaces; no dependency or commitment. |
| Moxfield deck import | Exploratory | Existing architecture and roadmap discussions | Candidate deck-source integration only through documented or permitted interfaces; no dependency or commitment. |
| Remote / hosted simulation workers | Exploratory | Existing vision and architecture; M0.5.8 | Not required for core local-first functionality; requires separate privacy, cost, security, and operational evaluation/approval. |
| Forge Web reuse for a local browser service | Exploratory | M0.5.8 | A useful reference, not a ready-made Goldforge analytics UI; evaluate selectively. |
| Tournament and Gauntlet concepts for opponent pools / benchmark experiments | Exploratory | #32; Forge game-mode scope audit | Investigate reusable opponent-deck generation and pairing concepts; do not rely on mutable Forge save state or assume statistical validity. |
| Adaptive sampling and advanced statistical experiments | Exploratory | #15; external-project lessons | Requires sequential/multiple-testing safeguards and separate design review before adoption. |
| Replay samples and decision/event traces | Exploratory | #12, #13, #14 | Useful for explaining surprising results; scope and hidden-information boundaries must be designed. |
| Alternative engine comparison / engine migration research | Exploratory (research only) | #9, #20; D-001 | Forge remains the foundation. No migration, replacement, or engine abstraction implementation is authorized. |
| External reference-project watching and benchmarking | Exploratory (research process) | #19; external-project lessons | Ongoing reference inventory; not a commitment to copy, depend on, or adopt any project. |
| Additional constructed formats beyond Commander | Deferred | D-002 | Architecture should accommodate formats later; each format requires explicit scope, legality data, tests, and approval. |
| Limited / draft / sealed deck support and draft-generated decks | Deferred | Forge game-mode scope audit; #32 | Not required for Commander-first MVP. Preserve relevant rules code (for example draft effects) until a separate audit decides boundaries. |
| Full replacement of Forge AI | Deferred / not approved | D-005 | Only after evidence that evaluation and alternative policies justify it; preserve Forge AI baseline. |
| Standalone Puzzle browsing/creation mode | Out of scope (product feature) | Forge game-mode scope audit | Retain minimal puzzle-state loader if still needed by the How-to-Play tutorial until tutorial handling is decided. |
| Human multiplayer hosting/joining, lobbies, matchmaking, chat, remote sessions, and UPnP/router automation | Out of scope | #21, #22, #23 | Preserve multi-seat game rules and AI/headless simulation capabilities; do not delete engine multi-seat support. |
| Quest campaign, Planar Conquest, Adventure, and Rogue Commander product modes | Out of scope (product features) | Forge game-mode scope audit; #25 | Do not delete shared rules or engine support (for example Planechase rules or DraftEffect) merely because a product mode is excluded. Removal requires separate audit/approval. |
| Mandatory cloud services, paid subscriptions, or account requirements | Out of scope | Project principles; `AGENTS.md` guidance | Local-first, no mandatory paid services or external dependencies without explicit approval. |
| Automatic unauthorized deck changes | Out of scope / prohibited | D-004; existing project vision | Changes require explicit user control; opt-in autonomous modes must be bounded by recorded user configuration. |

## Capabilities with unresolved product questions

These are not silently decided by this catalog:

1. **Deployment architecture:** local service with browser UI, packaged desktop app, or another split. Desktop is a target; browser remains exploratory. M0.5.8 evidence and owner selection are required.
2. **Optional local single-player playtesting:** direction is recorded in #4, but priority, UI reuse boundary, and whether it ships in early milestones require separate decisions.
3. **Additional formats:** which formats, if any, follow Commander, and in what order.
4. **Collection-aware recommendations:** default behavior and import formats; owned-card constraints versus theoretical optimization.
5. **External sources and integrations:** Scryfall, Archidekt, Moxfield, or other services require terms/API/licensing review and approval before becoming dependencies.
6. **AI replacement criteria:** what benchmark, coverage, and quality thresholds would justify moving beyond Forge AI or selecting a Goldforge-owned controller.
7. **Remote workers and hosted execution:** whether needed after local performance/throughput evidence, and under what privacy/cost model.
8. **Release/versioning and production promotion:** `master` is the approved production/release branch and remains the default; `develop` is the testing/integration branch; `forge-upstream` is the clean reference mirror. Branch protections, release gates, and automation remain unresolved (see [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md) and issue #41).
