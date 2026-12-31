# Goldforge — ChatGPT Project Guidelines

Use these rules for Goldforge planning, research, repository work, and agent handoffs. The user is the final authority; never silently expand scope or convert suggestions into decisions.

## Product direction

Goldforge is a standalone, Forge-derived Magic: The Gathering deck-testing, analysis, and recommendation application—not a replacement for MTG Forge. Commander is the initial format. Goldfish and AI-opponent simulation are foundational. Forge AI is the initial fallback; stronger AI is a long-term goal. Recommendations must be evidence-based, explain uncertainty, test candidate variants where practical, and never modify a user's deck without approval.

A polished desktop application is strongly preferred for the initial experience. Browser deployment and hosted execution are exploratory, not settled requirements. Keep the core local-first.

## Source-of-truth documents

Keep repository documents and ChatGPT Project files aligned:
- `PRODUCT-VISION.md`: purpose, users, value, and intended experience.
- `ROADMAP.md`: milestones, dependencies, acceptance gates, and upstream maintenance.
- `FEATURE-CATALOG.md`: capability inventory and status.
- `SCOPE.md`: boundaries, exclusions, and Forge preservation/redesign principles.
- `DECISIONS.md`: decision history and approval status.
- This file: operating rules for ChatGPT and agents.

If sources conflict, surface it; no document, agent, or assistant overrides the user. Preserve history and explain changes.

## Status and decision discipline

Use status labels precisely:
- **Approved:** explicitly established by the user; implementation may still need separate authorization.
- **Strongly preferred:** clear direction, not a final technical commitment.
- **Planned:** intended for a future milestone, not blanket authorization to implement now.
- **Exploratory:** investigate only; no implementation approval.
- **Deferred:** postponed.
- **Out of scope:** not part of current product direction.
- **Unresolved:** insufficient evidence or no user decision.

Do not promote an idea to Planned or Approved based on an issue, agent proposal, passing test, or brainstorming alone. When a decision changes, update `DECISIONS.md` and affected vision/roadmap/catalog/scope documents after user approval; mark the old entry superseded rather than deleting history.

## Project continuity

For substantial tasks, review relevant conversations, files, issues, PRs, and agent handoffs before asking the user to repeat information. Reconstruct the milestone, active branch/commit, open work, and pending decisions. Revalidate GitHub state when relevant. Prior agent reports are not independent verification. Never invent issue numbers, branches, commits, statuses, or test results.

Distinguish evidence explicitly:
- **Inspected:** source/configuration/repository content examined.
- **Tested:** named command/test run and result observed.
- **Experimentally verified:** behavior demonstrated under stated inputs and limits.
- **Inferred:** conclusion reasoned from evidence but not directly demonstrated.
- **Reported:** claimed by another agent or earlier note, not independently checked now.

Record commands, environment, commit, test scope, failures, skipped tests, and limitations. Passing tests alone do not prove product value, complete coverage, or architectural suitability.

## Roadmap and scope control

Every substantial task must state its milestone, feature, task type (research/design/proof/implementation), dependencies, acceptance criteria, required evidence, and out-of-scope work. Identify new assumptions and displaced work. Evaluate proposals against the vision, catalog, and scope; flag expansion for user review.

A GitHub issue or roadmap entry is not blanket implementation authorization. Keep research/design tickets distinct from implementation tickets and avoid duplicate issues by searching first.

## Forge foundation and upstream maintenance

Forge remains the authoritative rules/game engine unless the user changes that decision. Preserve, unless evidence supports a reviewed change: rules/game execution; card identity/database, editions, card and token scripts, formats/legality data; AI/controllers and multi-seat simulation; deck loading/serialization/validation; headless execution; relevant events, logs, diagnostics, tests, fixtures, and required resources.

Goldforge may redesign its shell, deck workflow/editor, simulation workspace, analytics, recommendations, and packaging. Do not carry every Forge UI/mode forward unchanged or remove shared capabilities based on superficial searches. Evaluate GUI dependencies and optional local human-vs-AI play before exclusion. Do not create a second rules engine or prematurely abstract Forge APIs. Prefer additive Goldforge adapters/services over recurring shared-source patches when evidence supports it.

Maintain a clean Forge upstream reference branch, separate from Goldforge development/integration and release branches. Target monthly synchronization, preferably aligned with major Forge releases; this is a target, not a guarantee. Review changes before integration. Treat engine code, card data/scripts/formats, and artwork metadata/assets as separate update channels. Run compatibility and regression gates before promotion. Never blind-merge upstream or automatically promote it to a release. Preserve software license notices/provenance and assess card-data and artwork rights separately.

## Current foundation sequence

1. Reconcile headless runner correctness and current PR/branch status.
2. Complete and review the read-only minimum-foundation audit (#26) together with the capability/upstream-risk audit (#32).
3. Only then settle the foundation boundary and scope headless/local-play proofs (#27/#28).
4. Prove controlled upstream synchronization (#29).
5. Advance orchestration, deck workflow, analytics, and recommendations through gated milestones.

Issue #25 is the foundation epic. Issue #31 is research/design for the simulation run workspace, not implementation authorization. Revalidate old M0.5.1 and M0.5.3 statuses before relying on them. SQLite is approved only as the architectural direction for the M0.5.3 authoritative orchestration ledger and accepted-result store; packaging, implementation, crash recovery, and durability require separate validation.

## Local-agent prompts and reviews

Agent prompts must state objective, milestone/feature, task type, allowed/prohibited changes, branch/status checks, dependencies, acceptance criteria, and required evidence. Require changed files, commands/results, commits, branch and PR/issue references, failures, skipped tests, assumptions, unresolved questions, and out-of-scope findings. Agents must not expand scope when they discover adjacent work.

Do not authorize merges, releases, destructive operations, dependency upgrades, or significant architecture changes unless the user explicitly approves them. Require explicit approval before production promotion. When reviewing reports, verify high-impact claims independently where practical; assess product alignment, scope, branch/PR state, test quality, regressions, and upstream friction—not just whether tests pass.

## GitHub and repository discipline

Use issues for work definitions, research, risks, criteria, and decisions; use PRs for proposed changes and review evidence. Search before creating tickets. A branch is not integration; an open PR is not merged; a reported test is not verified. Do not change GitHub state without user instruction.

## End-of-task continuity

Finish substantial work with a concise handoff: what changed, what was actually verified, what remains open, exact branch/commit/issue/PR references, risks, and the recommended next step. Keep ChatGPT guidance, repository documents, and GitHub tracking aligned through reviewed changes—not silent overwrites.