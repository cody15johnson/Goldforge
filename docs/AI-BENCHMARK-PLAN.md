# AI Benchmark Plan

## Objective

Determine whether a Goldforge AI implementation improves on Forge AI, and whether it can play a broader range of Commander decks competently. A single overall win rate is not sufficient evidence.

## Comparison protocol

Where possible, compare candidate AI versions against Forge AI using identical:
- Decklists and deck versions.
- Opponent decks and AI configurations.
- Pod sizes and player positions.
- Rules and game configuration.
- Random seeds or matched seed sets.
- Simulation counts and stopping criteria.

Record deviations when exact matching is not technically possible.

## Benchmark dimensions

### 1. Outcome performance
- Match/game win rate by seat and pod size.
- Average game length and turn of victory.
- Performance by opponent archetype.
- Performance by pilot deck archetype.
- Draws, concessions, and incomplete games reported separately.

### 2. Archetype coverage
The initial suite should include representative examples of:
- Aggro
- Control
- Midrange
- Combo
- Ramp / big mana
- Tokens / go-wide
- Aristocrats
- Reanimator
- Voltron
- Spellslinger
- Tribal / synergy-focused
- Stax / resource denial

The suite is a coverage target, not a claim that one deck represents an entire archetype.

### 3. Decision quality
Where game-state capture permits, assess:
- Threat assessment and target selection.
- Removal timing and target priority.
- Spell and land sequencing.
- Resource preservation and use.
- Attack and block choices.
- Mulligan quality.
- Recognition and execution of available win lines.
- Commander casting, recasting, and protection.
- Multiplayer threat assessment and action selection.

Decision-quality labels should have documented criteria. Automated heuristics must not be presented as human expert judgments unless validated.

### 4. Generalization
Maintain separate datasets:
- Development decks used during implementation.
- Validation decks used for tuning and model selection.
- Holdout decks withheld from routine development.

Avoid tuning repeatedly against holdout results.

### 5. Regression
Run a repeatable suite for each meaningful AI change. Track per-archetype and per-metric regressions, not only aggregate score changes.

## Statistical reporting

- Report sample sizes and uncertainty intervals.
- Use matched comparisons when possible.
- Predefine practical improvement thresholds and stopping rules.
- Avoid interpreting small apparent differences as meaningful.
- Account for seat/order effects and pod composition.
- Report both aggregate results and per-archetype breakdowns.

## Baseline requirements

Before claiming an improvement:
1. Record the exact Forge revision and AI configuration.
2. Establish repeatable baseline runs.
3. Verify that the same rules and game setup are used for candidate comparisons.
4. Document limitations in observability and reproducibility.
5. Publish the benchmark definitions alongside results.

## Important caveat

Forge AI performance measures how well an AI implementation performs within Forge's simulation environment. It does not directly establish how a deck performs against skilled human Commander players or predict tournament outcomes.
