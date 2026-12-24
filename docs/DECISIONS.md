# Goldforge Decision Log

Record meaningful project decisions here. Add dates, context, alternatives, and consequences as decisions are made.

## D-001 — Use Forge as the foundation

**Status:** Accepted

Goldforge will be based on a fork of Card-Forge/forge. Forge provides the initial rules engine, card implementation, and AI baseline.

**Consequence:** Maintain awareness of upstream changes and preserve attribution/licensing obligations. Avoid unnecessary divergence from upstream.

## D-002 — Commander first, formats later

**Status:** Accepted

Commander is the initial product and testing focus. Architecture should accommodate additional formats without assuming Commander-specific rules apply everywhere.

## D-003 — Desktop target; browser remains open

**Status:** Accepted direction; implementation undecided

A desktop application with a proper installer is a target. A browser-based version is also desirable. Select the concrete deployment architecture after the M0 feasibility review.

## D-004 — Multiple optimization autonomy levels

**Status:** Accepted

Support assisted recommendations, experimental variant testing, and opt-in autonomous optimization. Recommendations should be backed by measured experiments, and applying changes remains under user control unless explicitly configured otherwise.

## D-005 — Forge AI is the baseline, not the end state

**Status:** Accepted

Evaluate Forge AI first, then pursue improvements. Compare new AI versions against Forge AI using repeatable benchmarks, archetype coverage, decision-quality measures, holdout decks, and regression testing.

## D-006 — Separate rules, AI, simulation, and optimization

**Status:** Accepted architectural principle

Keep the rules engine, AI decision layer, simulation runner, telemetry/evaluation, deck analysis, and optimization logically separate.

## D-007 — Documentation-first start

**Status:** Accepted

Establish project vision, roadmap, architecture principles, and benchmark plan before changing Forge behavior. The initial documentation should live in the Goldforge fork and be developed on a dedicated branch.
