# Goldforge Roadmap

**Status:** Proposed roadmap for owner review (2026-12-31). Milestones below are directional proposals, not implementation authorization or an approved schedule. Existing approved decisions, issues, and evidence take precedence; see [`DECISIONS.md`](DECISIONS.md) and [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md).

## Current state (2026-12-31)

- **Milestone 0.5 — Architecture proof of concept** is in progress and is **not complete**.
  - The read-only source/dependency/resource audit work has been performed, but the combined #26/#32 review, disposition of findings, and owner-approved foundation boundary remain open. Runtime proofs remain on unmerged feature branches; reported evidence must not be treated as integrated.
  - M0.5.1 baseline and result-classification work: PRs #3, #6, and #8 are open/unmerged; follow-up issue #5 tracks timeout/draw classification and failure exit codes.
  - M0.5.2 benchmark evidence: PR #7 is open/unmerged.
  - M0.5.3 isolated workers/orchestration: PR #33 (older runner proof), PR #34 (minimal headless worker module), PR #35 (single-request two-/four-player worker), and PR #36 (layered keyword-normalization fix) remain open/unmerged. PR #37's revision 3 orchestration/job-ledger design was merged into `develop` on 2026-12-31 (merge commit `b192d01260bc03c52894bef0c9cbd2dfea0b9142`); the design is integrated, but implementation remains unapproved and unimplemented.
  - M0.5.4–M0.5.8 have Markdown task specifications and open linked research/design issues; implementation proofs are not complete.
  - No M0.5 workstream or proposed milestone below is claimed complete.
- **Branches:** `master` is the Goldforge production/release branch; `develop` is the testing and integration branch; `forge-upstream` is the clean Card-Forge/forge reference branch created 2026-12-31. `master` remains the default branch; no `main` migration is planned (see [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md)).
- **Decisions:** D-008 approves SQLite only as the architectural direction for the M0.5.3 authoritative ledger/accepted-result store; no dependency, driver, containment mechanism, snapshot tooling, or implementation is approved.

## Milestone structure

Each milestone is **Proposed** until the owner approves it. Dependencies are sequencing constraints: later milestones may run research in parallel, but implementation still requires explicit authorization and the relevant prerequisites.

### Milestone 1 — Foundation and Forge Integration

**Status:** Proposed; partially explored by M0.5 work.

**Objective:** Establish a reproducible, maintainable, Forge-derived foundation that runs trustworthy headless simulations and optional local play without carrying unrelated Forge product surfaces.

**Key work and dependencies:**
- Complete M0.5.1–M0.5.8 proof points and resolve open PR/issue findings.
- Foundation/dependency audits: #25, #26, #32; scope and removal boundaries: #21–#24; optional local play proof: #28.
- Clean upstream reference and synchronization process: `forge-upstream`, #29, and the monthly synchronization objective in [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md).
- Headless worker and orchestration direction: #27 and PR #37 design; implementation requires separate approval of the design's remaining owner decisions and Gate 1/Gate 2 tests.
- Engine adapter (#M0.5.5), resource inventory/snapshots (M0.5.4), structured telemetry foundation (#12), AI controller seam (M0.5.7), and rules/correctness harness direction (#16).
- Investigate, without committing to migration, foundation independence (#20) and alternate-engine comparisons (#9).
- Use the research-only [Proliferate foundation comparison](PROLIFERATE-FOUNDATION-COMPARISON.md) as reference input for resource-closure, adapter, concurrency, packaging, and upstream-maintenance reviews; it does not change the Forge foundation direction or approve extraction.

**Dependencies:** Legal/licensing and provenance review; owner decisions on foundation boundary and M0.5.3 items; host/build environment validation. No broad extraction or deletion before audits are reviewed.

**Acceptance criteria:**
- Reproducible clean build and documented supported environment.
- Reproducible headless two-player and four-player Commander runs with correct result classification and documented nondeterminism.
- Reviewed foundation boundary and resource manifest/snapshot contract; evidence that retained capabilities are traced to real code/resources/dependencies.
- Worker/orchestration design reaches its defined gates with tests actually run and limitations recorded: no unverified containment, durability, or snapshot claims.
- Optional local single-player-vs-AI path is proven or explicitly deferred with evidence.
- Upstream synchronization reference branch and process are operational and documented.

**Definition of success:** Another developer can build, run, and verify the foundation from documented inputs; the retained Forge boundary and deliberate deviations are understood; upstream updates can be reviewed without blind merges; M0.5 exit criteria are satisfied with evidence.

### Milestone 2 — Deck Management and Simulation

**Status:** Proposed; future work (not active M0.5 implementation).

**Objective:** Give users a reliable deck workspace and a reproducible simulation pipeline for goldfishing and AI-vs-AI testing.

**Key work and dependencies:**
- Deck library, import/export, validation, immutable versions, variants, and editor: Epic #1.
- Goldfish consistency diagnostics: #18.
- Two-player and four-player Commander simulation, configurable experiment inputs, cancellation/progress/retry/result workspace: #31, #27, #12.
- Simulation history, per-game records, and reproducibility metadata.
- Optional local single-player playtesting (Epic #4, #28) remains a separate supporting track and must not displace core simulation work.

**Dependencies:** Milestone 1 foundation/adapter and telemetry foundations; canonical card identity/catalog; format-aware validation; orchestration and storage decisions (D-008 direction, with implementation and driver approvals still required).

**Acceptance criteria:**
- Users can create/import, validate, save, version, and reopen decks; immutable deck versions can be submitted directly to simulation without accepting recommendations.
- Baseline and variants can be simulated under controlled, configurable conditions with recorded seeds, seats, decks, engine/data/AI identity, and run configuration.
- Simulations run without blocking the UI; progress, cancellation, timeout, failure, and partial results are visible and retain provenance.
- Partial/failed games are preserved and never silently replaced; reruns/retries follow recorded rules.
- Goldfish results are clearly separated from full-game matchup results.

**Definition of success:** A user can manage decks, run reproducible local goldfish and Commander bot experiments, and inspect trustworthy per-game and aggregate records.

### Milestone 3 — Deck Analysis and Recommendations

**Status:** Proposed; future work.

**Objective:** Turn decklists and simulation evidence into interpretable diagnostics, matchup insights, and evidence-linked findings.

**Key work and dependencies:**
- Deck composition/category analysis: #1, #13.
- Card-level diagnostics and evidence lineage: #13.
- Matchup analysis and controlled deck-variant experiments: #14.
- Statistical confidence, bias controls, and adaptive/sequential safeguards: #15.
- Simulation trust, rules/card coverage, and calibration reporting: #17, #16.
- Goldfish consistency diagnostics integration: #18.

**Dependencies:** Milestone 2 immutable deck/run records and telemetry; rules-coverage and correctness evidence; statistical design review. Analysis must not present correlation or heuristic scores as causal proof.

**Acceptance criteria:**
- Deck analysis distinguishes descriptive composition metrics from simulation-backed findings.
- Diagnostics trace to supporting games/events and disclose coverage, sample size, uncertainty, and known limitations.
- Matchup and variant comparisons use controlled conditions (matched seeds/opponents/seat rotation where supported) and preserve negative/incomplete results.
- Reports distinguish rules correctness, AI quality, throughput, and analytical validity.

**Definition of success:** Users can see which deck characteristics and matchups are supported by evidence, with limitations visible and findings reproducible from stored records.

### Milestone 4 — Recommendation and Optimization Engine

**Status:** Proposed; future work.

**Objective:** Generate candidate deck changes and evaluate them through controlled experiments before presenting recommendations.

**Key work and dependencies:**
- Paired deck-variant experiments and statistical safeguards: #14, #15.
- Evidence-based card recommendations and alternative testing.
- Assisted, experimental, and opt-in autonomous optimization modes with user constraints (D-004).
- Collection-aware recommendations and optional collection constraints: Epic #2.
- AI policy evaluation/decision-quality framework: #30, if recommendations depend on pilot behavior.
- Candidate constraints: locked cards, budget, collection availability, archetype/theme, format legality.

**Dependencies:** Milestones 2–3; reliable deck identity/versioning; statistical and trust-report foundations; explicit constraint model; benchmark/held-out deck suite; user-control safeguards.

**Acceptance criteria:**
- Proposed substitutions/candidates are tested as hypotheses under controlled conditions and reported with uncertainty, tradeoffs, and evidence links.
- Recommendation constraints (including collection ownership where enabled) are explicit and recorded with the experiment/recommendation.
- No deck or collection is changed without explicit user approval; autonomous modes remain opt-in and bounded by user-defined rules.
- Unsupported/low-confidence results are reported honestly rather than hidden by aggregate scores.

**Definition of success:** A user can test proposed upgrades, compare variants, understand why a change is suggested (or rejected), and apply approved changes with reproducible evidence.

### Milestone 5 — Application Experience and Distribution

**Status:** Proposed; a polished desktop application is strongly preferred for the initial experience. Browser deployment remains exploratory.

**Objective:** Deliver the preferred initial desktop experience as a polished, local-first application that makes simulations, analysis, and recommendations understandable and installable. The UI technology, runtime boundary, installer, and updater remain unresolved until supported by foundation and packaging evidence.

**Key work and dependencies:**
- Application shell, navigation, experiment/run workspace, responsive progress/status, result review, and UX principles informed by research (#10, #31).
- Local service/UI boundary and packaging evaluation: M0.5.8.
- Installer and updater strategy; packaging, signing, distribution, maintenance, and support documentation.
- Privacy/security: local data by default, localhost-only service binding unless explicitly approved, no mandatory paid/cloud dependency, import untrusted input safely.
- Optional local single-player playtesting experience only if separately prioritized; Forge gameplay UI reuse must stay selective (#4, #28).
- Evaluate browser deployment as an exploratory option (M0.5.8; D-003) without making it a prerequisite for desktop.

**Dependencies:** Stable core simulation/analysis workflows (Milestones 1–4); packaging/resource decisions; security review; owner selection of concrete distribution architecture and update mechanism.

**Acceptance criteria:**
- A user can install, launch, update, and uninstall a supported desktop build using documented steps.
- Long-running simulations stay responsive/cancellable and survive UI refresh/restart according to recorded semantics.
- User data remains local by default; external integrations and network exposure are explicit, documented, and approved.
- Packaging includes required resources/licenses/notices and excludes unneeded or unapproved components.

**Definition of success:** Goldforge is usable as a polished standalone desktop application with a clear, supportable release and update path; browser deployment is decided based on evidence, not assumption.

### Milestone 6 — Format Expansion and Advanced Capabilities

**Status:** Proposed; exploratory/long-term scope.

**Objective:** Extend beyond the Commander-first foundation without compromising correctness, reproducibility, or user control.

**Key work and dependencies (each separately approved):**
- Additional constructed formats with format-aware validation, legality, and test suites (D-002).
- More capable AI opponents/pilots and policy evaluation (#30; D-005) measured against Forge AI benchmarks.
- Advanced statistical and experiment capabilities such as adaptive sampling, expanded matchup/field simulation, and decision/event traces (#15, #12, #13).
- External data-source integrations (for example Scryfall, Archidekt, Moxfield) only after terms/API/license review and explicit approval.
- Evaluate reuse of Forge tournament/gauntlet/limited concepts (#32 audit) and future limited formats only if prioritized.
- Investigate potential alternate-engine boundaries (#20, #9) without committing to migration; preserve Forge as current foundation.

**Dependencies:** Proven core product and data contracts; format/card data architecture; benchmark and regression suites; separate owner decisions for each advanced capability; licensing/terms reviews.

**Acceptance criteria:**
- Each added format has explicit validation, legal-set/rules coverage, regression tests, and honest coverage reporting.
- AI changes show measured comparisons against preserved Forge AI baselines on representative suites.
- Advanced methods/features are evidence-gated, documented, and do not silently alter existing results.
- New integrations respect licensing/terms, remain optional, and do not create mandatory paid or cloud dependencies.

**Definition of success:** Goldforge can expand into approved formats/capabilities while retaining reproducible, evidence-based behavior and the ability to resynchronize with upstream Forge.

## Maintenance objective — Monthly upstream Forge synchronization

**Target:** Review upstream Card-Forge/forge changes on a monthly cycle aligned with upstream major releases; update the clean `forge-upstream` reference branch when appropriate; selectively evaluate relevant upstream changes for Goldforge.

- Synchronizing `forge-upstream` never automatically merges or promotes changes into `develop`, `master`, or release artifacts.
- A monthly synchronization does not require a monthly public release, and a problematic upstream release may be reviewed and deferred.
- Goldforge integration happens through a reviewed upstream-integration branch and PR to `develop`, with compatibility/regression tests and documented intentional deviations.
- Detailed procedure, automation, and current synchronization record are in [`REPOSITORY-GOVERNANCE.md`](REPOSITORY-GOVERNANCE.md).
- Related issues: #29 (synchronization proof/process), #32 (upstream-risk audit).

## Cross-cutting requirements

- Preserve upstream Forge attribution, licensing, and contribution boundaries; do not copy third-party code/assets without license/provenance review.
- Keep rules-engine modifications isolated and justified; maintain a clean upstream reference for comparison.
- Automate tests and reproducible benchmark runs; record exact environment, commands, results, and limitations.
- Distinguish observed evidence, source inspection, executed tests, and inference.
- Keep changes scoped; no milestone implies permission to implement unrelated work.
- Update roadmap status only when acceptance criteria are actually satisfied and recorded.
