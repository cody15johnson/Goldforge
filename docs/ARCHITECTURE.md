# Goldforge Architecture Principles

## Initial logical boundaries

Goldforge should separate these responsibilities even if the first implementation runs in one process:

1. **Forge rules engine** — Executes game rules, card scripts, and game state transitions.
2. **AI decision layer** — Chooses actions for a player from legal game options and observable game state.
3. **Simulation runner** — Creates games and pods, configures players/decks, executes batches, and records reproducibility metadata.
4. **Telemetry and evaluation** — Captures outcomes, turn-level metrics, decision traces, and benchmark scores.
5. **Deck analysis** — Ingests decklists and computes structural, statistical, and synergy-related analysis.
6. **Optimization** — Generates candidate deck variants, schedules experiments, compares results, and prepares recommendations.
7. **Application/API layer** — Exposes workflows to desktop and/or browser clients.

## Design constraints

- Do not couple deck analysis or optimization directly to Forge UI classes.
- Prefer stable, explicit interfaces between the simulation runner and AI implementations.
- Keep baseline Forge AI available as a benchmark when technically possible.
- Version AI implementations, decklists, card-data snapshots, experiment configurations, and metrics definitions.
- Preserve raw experiment records so derived reports can be recalculated.
- Make experiments reproducible: record random seeds where available, Forge revision, rules/configuration, player order, pod composition, deck versions, and AI versions.
- Distinguish observed simulation outcomes from estimates about real-world play.
- Treat Commander multiplayer as a first-class scenario, while retaining controlled two-player tests for narrower experiments.

## Deployment direction

The desktop installer is a product goal, but the final desktop/browser architecture is not yet decided. Keep simulation and analysis services separable from presentation. Evaluate at M0 whether local embedded execution, a local service, or a separately hosted worker model is the best fit.

## Data and integrations

Scryfall is a candidate primary source for card metadata and Oracle text, subject to current API documentation, rate limits, and terms. Deck-platform imports must use documented or otherwise permitted interfaces. Do not assume unofficial APIs are stable or authorized.

## Security and user control

- Treat imported decklists and external metadata as untrusted input.
- Avoid executing arbitrary user-provided code or card scripts.
- Keep user data local by default where practical.
- Require explicit user approval before applying recommended deck changes.
- Make autonomous optimization opt-in and constrained.


## Reference-project findings — Proliferate (2027-01-01)

The research-only [Proliferate foundation comparison](PROLIFERATE-FOUNDATION-COMPARISON.md) confirms that a separate product UI does not necessarily remove Forge GUI modules or dependencies. Proliferate's normal desktop path still selects Forge's `GuiDesktop` adapter and builds `forge-gui-desktop`; its custom `ForgeHeadlessGui` is an alternate Android/explicit-headless path. Its packaging filters selected unused resources, but that is distinct from module/classpath reduction.

Proliferate also maintains a substantial overlay against a pinned Forge revision (159 Java source files and 71 resource files), with patch fingerprints and package verification. Its patch notes document a real shared-token-cache race exposed by concurrent games. These are useful lessons for patch provenance and concurrency testing, not a reason to adopt its full patch/build approach.

Goldforge's experimental worker has a narrower no-`forge-gui` runtime path, but that proof remains on unmerged PR branches and still consumes resources from `forge-gui/res`. The bootstrap and resource-closure risks in the M0.5 audit remain open. No foundation, extraction, dependency, or implementation decision is changed by this comparison.
