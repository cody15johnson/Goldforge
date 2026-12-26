# M0.5.3 isolated-worker proof harness (EXPERIMENTAL)

This directory contains experimental benchmark/failure-recovery evidence for the
M0.5.3 isolated-worker proof. **None of this is production Goldforge or Forge
code.** Nothing imports the worker or harness from product code, and no job
queue, scheduler, public protocol, or deployment change is proposed here.

The measured engine is the normal `develop`-branch build JAR produced without
any Stage A (PR #8) or other unmerged changes:

```
forge-gui-desktop/target/forge-gui-desktop-2.0.17-SNAPSHOT-jar-with-dependencies.jar
```

Exact JAR SHA-256, deck SHA-256 values, JVM arguments, Python/Java versions,
hardware and command invocations are recorded in `raw/metadata.json`. The
Stage A branch was not used for these measurements.

## Layout

```
worker/PersistentWorker.java       experimental harness-side Java worker (not product code)
harness/gf_harness.py              process supervisor, Windows RSS/CPU sampler, env isolation
harness/run_experiments.py         deterministic experiment suites (selftest/determinism/failures/measure)
harness/analyze.py                 aggregates raw/results.jsonl into raw/summary.json/.md
raw/metadata.json                  environment, JAR/deck hashes, commands
raw/results.jsonl                  one JSON record per experiment/trial/worker
raw/logs/                          raw JVM stdout/stderr, protocol transcripts, game logs
raw/summary.json, raw/summary.md   generated aggregates (measured + labeled derived fields)
REPORT.md                          Stage C evidence report and architecture recommendation
```

## Reproducing

Requirements: Windows 11 (for the RSS/CPU sampler; other platforms run but
sampler fields are null), JDK 17 (`javac`/`java`), Python 3 (standard library
only), and the built `develop` JAR above. Set `--java`/`--javac`/`--jar` if
your paths differ.

```powershell
# 1. Build the normal develop JAR (already done before this suite was run)
mvn -pl forge-gui-desktop -am -DskipTests package

# 2. Run suites (from the repository root)
python docs/benchmarks/m0.5.3/harness/run_experiments.py --suite selftest
python docs/benchmarks/m0.5.3/harness/run_experiments.py --suite determinism
python docs/benchmarks/m0.5.3/harness/run_experiments.py --suite failures
python docs/benchmarks/m0.5.3/harness/run_experiments.py --suite fresh-2p --trials-fresh-2p 3
python docs/benchmarks/m0.5.3/harness/run_experiments.py --suite fresh-4p --trials-fresh-4p 2
python docs/benchmarks/m0.5.3/harness/run_experiments.py --suite persistent-2p --trials-persist-2p 2
python docs/benchmarks/m0.5.3/harness/run_experiments.py --suite persistent-4p --trials-persist-4p 2

# 3. Recompute aggregates from raw/results.jsonl
python docs/benchmarks/m0.5.3/harness/analyze.py
```

Failure scenarios are named `protocol-validation`, `timeout-behavior`, `supervisor-hang`,
`exit-after-game` and `crash-cancel-isolation`; `--suite failures --only-scenario <name>`
reruns just one. Worker JVMs refuse to reuse an existing per-worker profile directory, so a
partial rerun into the same `raw/` tree first requires deleting that scenario's
`raw/logs/failures/<name>` directory (or use a fresh `--raw-dir` for a fully clean run). The
home directories under Windows may carry OneDrive read-only attributes; remove them with
`Remove-Item -Recurse -Force` if needed.

`run_experiments.py` compiles `worker/PersistentWorker.java` with `javac`
against the target JAR into a temporary directory (default
`%TEMP%/gf-m053-worker-classes`) and launches it with the same JVM arguments
as M0.5.2 (`-Xmx4096m`, `-Dio.netty.tryReflectionSetAccessible=true`,
`-Dfile.encoding=UTF-8`) plus `-Duser.home=<per-worker profile>`.

## Experimental worker protocol (temporary; not a public API)

Newline-delimited JSON on stdin/stdout; engine stdout/stderr are redirected to
per-worker/per-job files by the worker so the protocol channel stays clean.

Ready message: `{"type":"ready","worker_id","mode","init_ms","pid","state"}`.

Request fields: `job_id`, `config` (`2p`/`4p` label only), `format`
(`Commander`), `decks` (array of deck filenames), `deck_dir`, `seed`,
`game_config` (`timeout_seconds`, `quiet`, optional `ai_profiles`), and optional
harness-only fault injection (`fault`, `fault_ms`).

Response fields: `type:"response"`, `worker_id`, `mode`, `job_id`,
`worker_init_ms`, `format`, `seed`, `decks`, `status` (`completed`/`error`),
`execution_status` (`completed_game`/`failed`/`rejected`), `game_result`
(`win`/`draw`/`timeout_draw`/null), `winner`, `draw`, `timeout_draw`,
`timeout_interrupt_trace`, `error`, `result_line`, `match_result_line`,
`turn`, `game_ms`, `request_handling_ms`, `log_file`, `state` (heap, live
thread count, `Game.maxId`, `AITimeoutTracker` static slot count, identity
hashes of `FModel.reader`, `FModel.getMagicDb()`, `Localizer`).

Modes and temporary assumptions:

* `init-once` — call `FModel.initialize(null, null)` once at worker startup,
  then for each request build a new `GameRules`/`RegisteredPlayer`/`Match` and
  call `SimulateMatch.simulateSingleMatch(match, 0, !quiet)`. The worker sets
  `MyRandom.setRandom(new Random(seed))` on its main thread before building
  players, mirroring the production CLI seeding point; the timeout executor
  thread inherits the stream through `InheritableThreadLocal`. This mode is
  harness-only code, not an existing Forge entry point.
* `sim-call` — invoke production `SimulateMatch.simulate(args)` once per
  request in one JVM. That production method calls `FModel.initialize(null,
  null)` again on every call; this tests the existing entry point as-is.
* `selftest` — feed synthetic engine output lines (win, ordinary draw, Stage A
  timeout draw, develop timeout inconsistency, missing result, failure marker
  plus result) to the worker's response classifier; no Forge engine init.

Supervisor-side classification uses structured response parsing and engine log
failure markers, never the JVM exit code alone. On the `develop` JAR:
`Main` still exits 0 unconditionally for CLI simulation, malformed CLI options
lack validation, and a timeout abort prints an internally inconsistent
"both players won / Ai has won" segment rather than the clean timeout-draw
output produced by the unmerged Stage A build. The harness therefore labels
such an output as an error instead of inventing a draw or success.

Fault injection (harness-only request fields): `throw_before_game`,
`sleep_before_game` + `fault_ms`, `exit_during_game_after_ms` + `fault_ms`
(`Runtime.halt(23)`), and `exit_after_game_before_response` (`Runtime.halt(17)`
after writing the job log but before emitting a response). These are used only
by the failure/recovery suite.

## Isolation and measurement details

Every JVM gets its own profile directory (under `<raw>/logs/.../profiles/`) and
environment: `APPDATA`, `LOCALAPPDATA`, `HOME`, `USERPROFILE`, `TEMP`, `TMP`,
and `-Duser.home`. All workers share the read-only repository `forge-gui/`
working directory and resource files; no worker writes there. The supervisor
records whether `git status` changed.

Process resource sampling uses `psapi.GetProcessMemoryInfo` and
`kernel32.GetProcessTimes` on independently opened process handles every
0.2 s for working set, peak working set, private bytes and CPU user/kernel
seconds. `peak_total_rss` is the peak of the sum of concurrently live workers'
sampled working sets, not a separate OS counter. `groups of workers` are
launched within a few milliseconds and the group wall clock starts before
launch.

Definitions:
* `group_wall_seconds` — launch to all worker processes finished/shut down.
* `observed_games_per_hour` — completed games / wall × 3600 (includes startup
  and any shutdown time).
* `steady_window_seconds_derived` — from synchronized post-init game start to
  the last response in the group; added during analysis as an arithmetic
  derivation from measured timestamps, not a separately timed run.
* `steady_state_games_per_hour_derived` — completed games / steady window ×
  3600; derived from measured records, excludes worker initialization.
* `game_ms` — engine-reported `Game Result` milliseconds; `request_wall_seconds`
  is supervisor round-trip time for a request (includes deck deserialization,
  match setup, logging, response serialization).
* `worker_rss_growth_first_to_last_mb` — last minus first post-game sampled
  RSS within a worker lifetime; sampled at job responses, not a GC-heap metric.
