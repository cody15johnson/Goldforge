# Goldforge Work Log

Append a dated entry for each meaningful audit, implementation session, benchmark, decision, or handoff. Keep entries factual and concise. Link relevant task IDs, PRs, branches, and commits.

## 2026-12-23 — M0.5 source audit and agent collaboration setup

**Agent:** ChatGPT  
**Branch reviewed/updated:** `develop`  
**Code changes:** None  
**Runtime validation:** Not performed

### Findings
- Forge provides headless AI simulation through `forge-gui-desktop/src/main/java/forge/view/SimulateMatch.java`.
- The existing runner's ordinary batch execution is sequential; `simulateOffthreadGame()` currently returns `null`.
- An existing Flat Monte Carlo benchmark is available, but Goldforge needs a dedicated four-player Commander benchmark.
- The simulation runner records elapsed time and applies a default per-game timeout. The timeout is not a performance estimate.
- Forge has structured game events and a `PlayerController` abstraction that can support Goldforge telemetry and an independent controller, subject to integration proof.
- Required card scripts and runtime resources are coupled to Forge application initialization; the GUI module cannot be assumed removable.
- Forge Web is a useful browser-service reference, but Goldforge needs its own analytics-oriented interface and local security boundary.

### Implemented
- Added `AGENTS.md` with shared coding-agent instructions and safeguards.
- Added `docs/AGENT-HANDOFF.md` as the cross-agent checkpoint.
- Added `docs/WORK-LOG.md` as the chronological record.
- Added `docs/MILESTONE-0.5-STATUS.md`.
- Added the M0.5 backlog index and eight Markdown task records under `docs/issues/`.

### Tracking limitation
Attempted to create native GitHub Issues, but GitHub returned HTTP 410: Issues are disabled for this repository. No native issues were created. Markdown task records are canonical until Issues are enabled.

### Not performed
- No Maven build or tests.
- No headless game execution.
- No local hardware measurements.
- No parallel worker validation.
- No application code changes.

### Next
Run M0.5.1 on the local development machine. Record exact environment, commands, fixtures, seeds, outputs and limitations before moving to the performance benchmark.

## 2026-12-24 — M0.5.1 Stage A CLI input validation (status cross-reference)

**Agent:** OpenCode local coding agent  
**Branch:** `fix/m05-cli-input-validation` (PR #8, open/unmerged: https://github.com/cody15johnson/Goldforge/pull/8), from `origin/develop` `fa3a4c4c220`  
**Code changes:** `SimulateMatch` CLI validation + tests; re-applied PR #6 implementation (`456cdf4de2d` as `f9993218496`), validation `904cab0c6c5`  
**Runtime validation:** Yes (targeted tests + rebuilt-JAR probes)

### Findings
- `develop` lacks PR #6's result/exit plumbing, so Stage A re-applied it to make exit 0/1/2 real on the branch.
- Original CLI parser indexed missing option values and let parse exceptions escape (rebuilt-JAR probes: exit 1 stack traces for missing `-n` and `-n abc`).
- `-f` enum validation is deferred until after `FModel.initialize` because `GameType` requires `Localizer`; other option/deck checks run before card-DB startup.

### Implemented
- `SimulateMatch.parseAndValidateArguments`: missing/invalid option values → controlled stderr diagnostic + exit 2; valid behavior, bare `-mc`, case-normalized format preserved.
- 19 malformed-option unit cases + valid option coverage; forked-JVM process probe matrix and valid 2p Commander seed 1001 probe.

### Tests run
- `mvn -B -pl forge-gui-desktop -am test -Dtest=SimulateMatchCliValidationTest,SimulateMatchResultTest ...` → 28 passed, Checkstyle 0.
- `mvn -B -pl forge-gui-desktop -am test -Dtest=HeadlessSimulationExitCodeTest ...` → 4 passed in 142.4 s.
- `mvn -B -pl forge-gui-desktop -am package -DskipTests` → `BUILD SUCCESS`; JAR 34,048,798 bytes SHA-256 `8e68a2345afca1623173aa0f0a4d76dab87ce2b3340060b8e8df2287af8860d2`.
- Rebuilt-JAR probes: malformed options exit 2 in <1 s; invalid `-f` exit 2 (30.0 s); missing deck exit 2 (28.1 s); valid 2p seed 1001 exit 0 (34.268 s, 4680 ms, Ai(1) won); `-c 1` timeout draw exit 0 (29.425 s, `Timeout Draw`, 0–0).
- Not run: full Maven suite, tournament process probes, `forge-game` tests in this session.

### Remaining / blockers / safeguards
Open PR #8; owner decides review/merge order with overlapping PR #6. Invalid `-f`/deck errors still pay ~30 s init before exit 2. No dependency/deck/resource/AI/rules changes; no merge/force-push. Full session note is on `fix/m05-cli-input-validation` (`docs/issues/M0.5.1-headless-baseline.md`).

## 2026-12-26 — M0.5.3 Stage B/C isolated-worker proof

**Agent:** OpenCode local coding agent  
**Branch:** `m05/isolated-worker-proof`, from `origin/develop` `fa3a4c4c220`; PR #33 opened to `develop` without merging: https://github.com/cody15johnson/Goldforge/pull/33 (evidence commit `81cf79e161e`)  
**Code changes:** None to product code. Experimental harness/evidence only under `docs/benchmarks/m0.5.3/` (`worker/PersistentWorker.java`, `harness/{gf_harness,run_experiments,analyze}.py`, `README.md`, `REPORT.md`, `raw/`).  
**Runtime validation:** Yes — selftest, determinism, 36-game soak, 5 failure scenarios, 27 measurement trials (93 games)

### Findings
- Sequential persistent reuse in one init-once worker preserved deterministic outcomes and normalized logs per seed over 6-game/2-game determinism sequences and a 36-game soak; different seeds differ; heap used stable (204–209 MB 2p, 247–286 MB 4p). Static state is not reset: `AITimeoutTracker.SLOTS` grows +2/+4 until purge (>64→2); `Game.maxId` monotonic (1→36); production `simulate` re-creates `FModel.reader`; memoized prefs/caches persist.
- Independent JVMs run concurrently without result interference: 1/2/4 workers completed 93/93 measurement games (0 failures/timeouts), 140 outcome observations consistent per seed (0 conflicts). Sublinear throughput scaling and longer per-game times under concurrency are performance contention, not corruption.
- Same-window throughput: fresh 2p games/h 74.3→127.0→196.7 (1.71×/2.65×) and 4p 36.0→61.7→99.0 (1.72×/2.75×) for 1/2/4 workers; persistent steady derived 2p 647.7→924.5→1152.1, 4p 67.4→120.0→168.8 (short K; diminishing returns). 2p-w1 K=5 persistent 65.1 s vs derived 242.5 s for 5 fresh games (3.72× less wall); 4p-w1 K=2 144.2 s vs 201.0 s (1.39×). ~37 s init dominates short horizons.
- Memory: peak total RSS ~0.8 GB (1), ~1.4–1.6 GB (2), ~2.7–3.25 GB (4); ~1 GB/worker budget; 4 workers use ~7–8.4 of 20 logical cores. Practical validated range 1–4 workers; 8 is projection only.
- Failures: malformed/invalid requests rejected before engine; invalid deck/pre-game exception → error; worker crash/hang/cancel isolated and replaced cleanly (ready ~37–56 s). Develop timeout output is inconsistent (classified error, not success) and leaves a live non-daemon game thread at response time — recycle worker after timeout. Worker dying after completing a game but before response leaves orphan log with win/no acknowledged result — needs durable `job_id` ledger/idempotency (not implemented). `develop` CLI exits 0 unconditionally (Stage A PR #8 unmerged).
- Cross-session caveat: measurement window (03:37–04:20 UTC) ran slower than M0.5.2 baseline and 2026-12-24 session for unidentified environmental reasons (fresh 2p-w1 wall 48.5 s vs 42.96 s; 4p-w1 100.5 s vs 71.4 s); within-window comparisons are primary evidence.

### Implemented
- Experimental worker protocol/supervisor/raw evidence generator and report with Stage C answers and recommendation (proposal): bounded process-isolated persistent worker pool, 2–4 initial workers, ~1 GB/worker, durable job ledger, recycle on timeout/failure/cancel and bounded lifetime, strict structured result validation (never exit code alone).
- Updated `docs/issues/M0.5.3-isolated-workers.md`, `docs/issues/M0.5.1-headless-baseline.md` (cross-reference), `docs/MILESTONE-0.5-STATUS.md`, `docs/MILESTONE-0.5-BACKLOG.md`, this log, and `docs/AGENT-HANDOFF.md`. No `docs/DECISIONS.md` change (proposal not owner-approved).

### Tests run / exact commands
- `mvn -B clean package -pl forge-gui-desktop -am -DskipTests` → `BUILD SUCCESS`; JAR 34,044,519 bytes SHA-256 `E58F80AA656ED8C8B26C71D4DBD534126F2350B40875D0596B44297900ED6AF8E` (plain `develop` build).
- `C:\Python315\python.exe -u docs\benchmarks\m0.5.3\harness\run_experiments.py --suite selftest` → all classifier checks passed.
- `--suite determinism` → seq-2p ready 29.519 s (6 games), seq-4p ready 28.660 s (2 games), sim-call 3 calls: outcomes/logs deterministic; seeds differ.
- `--suite soak` → 36/36 2p games in one worker; identical per-seed outcomes/logs; slots 2→64→purge→2; heap 202.4–209.5 MB; clean exit 0.
- `--suite failures` (+ corrected reruns for protocol-validation and crash-cancel-isolation) → all failure scenario flags passed: malformed/invalid rejected, timeout classified error (inconsistent output; lingering thread observed), hang killed at 2.0 s + healthy worker unaffected + replacement ready 56.0 s, exit-after-game unacknowledged result + replacement ready 48.4 s, crash (halt 23)/cancel (exit 1) isolated + replacements ready 36.9/36.8 s.
- `--suite measurement` → 15 fresh records (35/35 games) + 12 persistent records (58/58 games) = 93/93 completed, 0 failed/timeouts; `analyze.py` regenerated `raw/summary.json`/`.md` (38 records).
- Not run: production orchestration/protocol, full Maven suite, >4 workers, long soak beyond 36 games, non-Windows platforms.

### Remaining
Owner review/merge-order decision for PR #8/#6/#7 and this PR; land Stage A result/exit fixes; if direction accepted, design durable ledger/idempotency and supervisor prototype; extend soak/fixtures/scale/profiling and re-baseline absolute timings.

### Blockers and risks
Unmerged PRs overlap docs/code; timeout thread lingering; lost-result accounting; short K and small trial counts; single machine/OS and two fixtures; cross-session timing drift; harness protocol/classifier experimental.

### Safeguards / deliberately not changed
No production code, schema, dependency, build config, deck, resource, AI, or game-rule changes; no job queue/scheduler/final protocol; PRs not merged/force-pushed; all work isolated in `docs/benchmarks/m0.5.3/` and docs.
