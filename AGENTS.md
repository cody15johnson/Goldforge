# Goldforge Agent Instructions

These instructions apply to local coding agents and AI coding assistants working in this repository.

## Project source of truth

Read these files before starting work:
1. `docs/PROJECT-VISION.md`
2. `docs/ROADMAP.md`
3. `docs/ARCHITECTURE.md`
4. `docs/DECISIONS.md`
5. `docs/AGENT-HANDOFF.md`
6. The relevant task record in `docs/MILESTONE-0.5-BACKLOG.md` / `docs/issues/`, or the linked GitHub Issue when Issues are enabled.

For Milestone 0.5, also read `docs/MILESTONE-0.5-STATUS.md`.

When sources disagree, do not silently choose. Report the conflict and identify which files/issues disagree. Accepted decisions in `docs/DECISIONS.md` and explicit owner direction take precedence over speculative proposals.

## Branch and change safety

- The active development integration branch is `develop`. Do not commit implementation work directly to `master`.
- Create a focused feature branch from the latest `develop` for code changes and submit a pull request back to `develop`.
- Keep changes scoped to the task. Do not bundle unrelated cleanup or broad refactoring.
- Do not change application code, schemas, build configuration, dependencies, or runtime behavior unless the owner has authorized implementation for the relevant task.
- For audit/research tasks, remain read-only unless the task explicitly authorizes documentation changes.
- Do not merge pull requests, modify release branches, or change production data without explicit owner approval.
- Preserve upstream Forge compatibility where practical. Isolate Goldforge-specific code and document unavoidable divergence.
- Do not add paid services, subscriptions, or external dependencies without explicit approval.

## Required workflow

1. Inspect the current branch, working tree, relevant source, tests, and task acceptance criteria.
2. Report a short plan and risks before broad or destructive changes.
3. Implement the smallest coherent change.
4. Add/update tests proving behavior; never weaken or delete tests merely to get a pass.
5. Run narrow relevant tests, then broader validation when practical.
6. Record exact commands, environment, commit SHA, test results, failures, and limitations.
7. Update the task record and, when enabled, the associated GitHub Issue with progress, decisions, blockers, and links.
8. Update `docs/WORK-LOG.md` and `docs/AGENT-HANDOFF.md`.
9. Open a PR to `develop`; do not merge it without owner approval.

Never claim a test passed unless it was actually run. Distinguish source inspection, static reasoning, local execution, and CI validation.

## Handoff requirements

Every completed or interrupted work session must leave a handoff another agent can continue without reconstructing the conversation. Use the format in `docs/AGENT-HANDOFF.md`.

Separate clearly:
- Findings
- Work implemented
- Tests actually run and results
- Remaining work
- Blockers and risks
- Safeguards / things deliberately not changed
- Exact next steps

Keep the handoff concise but technically specific. Include task ID, file paths, branch, commit SHA, commands, and test output summaries where applicable.

## Collaboration

GitHub is the shared communication channel between the repository owner, ChatGPT, and local coding agents:
- Use the relevant GitHub Issue for task-specific discussion when repository Issues are enabled.
- Until then, use the Markdown task records under `docs/issues/` as canonical tickets.
- Use pull requests for reviewable code and documentation changes.
- Use `docs/WORK-LOG.md` for durable chronological project history.
- Use `docs/AGENT-HANDOFF.md` for the latest cross-agent state and next actions.
- Record lasting architectural choices in `docs/DECISIONS.md`; do not bury them only in issue comments or chat.
- If a decision is uncertain, label it as a proposal and request owner direction rather than treating it as accepted.

Do not put secrets, access tokens, private keys, personal data, or local machine credentials in issues, commits, logs, or handoffs.
