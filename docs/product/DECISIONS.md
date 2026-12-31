# Goldforge Decision Register

**Status:** Living register  
**Last reconciled:** 2026-12-31

## How to read this register

- **Approved** means the user has established the direction. It does not automatically authorize a particular implementation.
- **Proposed** means a direction is under consideration and needs confirmation or evidence.
- **Superseded** means an earlier direction was replaced.
- **Rejected** means the user explicitly declined the approach.
- Dates are included only when supported by available project history. Where the exact decision date is not established, it is marked unknown or approximate.
- GitHub issue/PR references are evidence/tracking links, not proof that implementation is complete.

## Approved decisions

| ID | Date | Decision | Rationale | Status | Evidence / references |
|---|---|---|---|---|---|
| GF-D001 | 2026-12 (exact date unknown) | Use MTG Forge as the base project. | Reuse its mature rules, cards, game engine, AI, and infrastructure rather than starting from scratch. | Approved | Goldforge project discussions; #25 |
| GF-D002 | 2026-12 (exact date unknown) | Goldforge is a standalone application and is not intended to replace MTG Forge. | Give Goldforge a focused product identity and workflow. | Approved | Product direction; #25 |
| GF-D003 | 2026-12 (exact date unknown) | Primary focus is deck testing, analysis, and recommendations. | Solve the deck evaluation/refinement problem rather than reproducing all Forge functionality. | Approved | Product direction; #25 |
| GF-D004 | 2026-12 (exact date unknown) | Commander is the initial target format. | Establish a clear initial format while allowing future expansion. | Approved | Product direction; #25 |
| GF-D005 | 2026-12 (exact date unknown) | Goldfish simulation and AI-opponent testing are foundational. | Support repeatable deck testing beyond isolated manual games. | Approved | Product direction; #25–#27 |
| GF-D006 | 2026-12 (exact date unknown) | Forge AI is the initial fallback; more capable AI is a long-term goal. | Start with existing infrastructure while recognizing opponent quality affects conclusions. | Approved | Product direction; #25, #30 |
| GF-D007 | 2026-12 (exact date unknown) | Recommendations should be evidence-based and proposed changes require user approval. | Keep the user in control and avoid unsupported or silent deck edits. | Approved | Product discussions; #14–#18, #30 |
| GF-D008 | 2026-12 (exact date unknown) | Maintain a clean upstream Forge reference branch separate from Goldforge development/integration and release branches. | Preserve a clear source-of-truth reference and isolate Goldforge changes. | Approved | Recent project planning; #29 |
| GF-D009 | 2026-12 (exact date unknown) | Target monthly upstream synchronization, aligned where practical with Forge major releases. | Keep card/rules improvements current without forcing a Goldforge release every sync. | Approved target | Product/project planning; #29 |
| GF-D010 | 2026-12 (exact date unknown) | SQLite is the approved architectural direction for the M0.5.3 authoritative orchestration ledger and accepted-result store. | Provide an authoritative local persistence boundary for orchestration and accepted results. | Approved direction; implementation not thereby approved | M0.5.3 design discussion and PR #37 revision 2 report |
| GF-D011 | 2026-12 (exact date unknown) | Keep the core product local-first; browser deployment remains an option to investigate rather than a settled requirement. | Avoid premature hosting/runtime commitments. | Approved direction | Product discussions; #31 |
| GF-D012 | 2026-12 (exact date unknown) | Preserve useful Forge gameplay and bot capabilities until their relevance to simulation and optional local play is evaluated. | Avoid discarding useful engine/UI dependencies prematurely. | Approved principle | Product discussions; #25–#28 |

## Proposed or unresolved decisions

| ID | Date | Question / proposal | Why it matters | Status | Evidence / next step |
|---|---|---|---|---|---|
| GF-P001 | 2026-12-31 | Confirm the exact initial-release boundary for optional local human-vs-AI playtesting. | Affects UI, runtime dependencies, and foundation size. | Proposed / unresolved | #28 proof and review under #25 |
| GF-P002 | 2026-12-31 | Select the final desktop UI/application technology. | Affects packaging, engine integration, and long-term maintenance. | Unresolved | Audit findings and prototype evidence |
| GF-P003 | 2026-12-31 | Decide whether browser deployment should be pursued after runtime audit. | Affects architecture and potential hosting requirements. | Exploratory | #31 and #26 |
| GF-P004 | 2026-12-31 | Define the exact Forge-derived/Goldforge-owned module boundary. | Determines extraction scope and upstream merge friction. | Unresolved pending evidence | #26 and #32 combined review |
| GF-P005 | 2026-12-31 | Validate SQLite packaging, dependency distribution, crash recovery, transaction semantics, backups, and runtime durability. | Architectural approval alone does not prove operational suitability. | Unresolved validation | M0.5.3 design and implementation evidence |
| GF-P006 | 2026-12-31 | Decide the exact upstream automation level after the synchronization prototype. | Determines how updates are staged, tested, and promoted. | Unresolved; blind merge/promotion excluded | #29 |
| GF-P007 | 2026-12-31 | Decide whether collection tracking is part of the first public product release or a later milestone. | Affects data model and recommendation workflow. | Planned capability; release placement unresolved | Product discussion |
| GF-P008 | 2026-12-31 | Evaluate integrations with Scryfall, Archidekt, and Moxfield. | Could improve import and recommendation context but adds external dependencies. | Exploratory | Data-source and terms evaluation required |
| GF-P009 | 2026-12-31 | Determine whether hosted simulation or multi-user/cloud features have sufficient value to justify cost and operations. | Could create recurring infrastructure obligations. | Exploratory / deferred | No approval to make core functionality hosted |
| GF-P010 | 2026-12-31 | Determine the long-term AI architecture and evaluation benchmarks. | Avoid conclusions distorted by weak Forge AI. | Long-term planned; design details unresolved | #30 |

## Superseded or rejected approaches

| ID | Date | Earlier approach | Current standing | Rationale / evidence |
|---|---|---|---|---|
| GF-S001 | 2026-12 (exact date unknown) | Treat Cockatrice as the primary base with Forge bots/rules or a Cockatrice/Forge hybrid. | Superseded | User selected a Forge-based fork as the current direction. |
| GF-S002 | 2026-12 (exact date unknown) | Treat Goldforge as a replacement for MTG Forge or carry the full Forge application forward unchanged. | Rejected as product framing | Goldforge is standalone and focused; preserve useful Forge capabilities selectively. |
| GF-S003 | 2026-12 (exact date unknown) | Begin broad foundation extraction before understanding all required capabilities and upstream conflicts. | Rejected sequencing | #25 requires #26/#32 audit review before fixing the foundation boundary or expanding extraction. |
| GF-S004 | 2026-12 (exact date unknown) | Blindly merge upstream Forge updates or automatically promote them to production. | Rejected | Updates must be classified, reviewed, tested, and explicitly promoted. |

## Decision change protocol

When a decision changes:
1. Record the new decision and date.
2. Mark the prior entry superseded rather than deleting it.
3. Explain the reason and evidence.
4. Update the affected vision, roadmap, feature catalog, and scope documents.
5. Identify affected GitHub issues/PRs and local-agent instructions.
6. Ask for user confirmation when the change is not already explicit.

## Important SQLite qualification

The approved SQLite direction is limited to the M0.5.3 authoritative orchestration ledger and accepted-result store. It must not be generalized into an approved database choice for every Goldforge domain, nor treated as proof that dependency packaging, implementation, migration, crash recovery, backups, or runtime durability are complete. Those require separate validation.