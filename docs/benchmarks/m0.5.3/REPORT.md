# M0.5.3 isolated-worker proof — Stage B/C evidence report

**Status:** Experimental proof completed on a focused branch from `origin/develop`. Findings
below are measured/derived evidence; the architecture recommendation in §6 is a **proposal
pending owner direction**, not an accepted decision. No product code or production protocol
was added.

Branch: `m05/isolated-worker-proof` (base `fa3a4c4c220` on `origin/develop`; PR #33 to `develop`, open/unmerged: https://github.com/cody15johnson/Goldforge/pull/33; evidence commit `81cf79e161e`).
Measured artifact: `forge-gui-desktop/target/forge-gui-desktop-2.0.17-SNAPSHOT-jar-with-dependencies.jar`
(SHA-256 `E58F80AA656EDC8B26C71D4DBD534126F2350B40875D0596B44297900ED6AF8E`, 34,044,519 bytes),
built from `develop` without unmerged PR #6/#7/#8. Harness is under `docs/benchmarks/m0.5.3/`.

---

## 1. Stage A recap (M0.5.1 CLI validation; PR #8)

Stage A was completed before this proof on its own branch from `origin/develop`:
`fix/m05-cli-input-validation` (PR #8, open/unmerged, https://github.com/cody15johnson/Goldforge/pull/8).
PR #6 (`27ade497256`) and PR #7 (`0ea573700a8`) were left open/unmerged.

* Root cause (source inspection + rebuilt-JAR probes): `SimulateMatch.simulate` indexed option lists
  (`params.get("D").get(0)`, `-n`, `-m`, `-c`, `-s`, `-f`, etc.) without checking for empty lists and
  let `Integer.parseInt` / `Long.parseLong` / `GameType.valueOf` exceptions escape. Probes reproduced
  exit 1 with stack traces for missing `-n` and `-n abc`, after paying Forge initialization.
* Fix: added `SimulateMatch.parseAndValidateArguments` (all option/format/deck checks; `-f` enum
  validation deferred until after `FModel.initialize` because `GameType.<clinit>` needs `Localizer`)
  returning controlled stderr diagnostics + exit 2. Stage A branch re-applied PR #6's unmerged
  implementation commit `456cdf4de2d` as `f9993218496` so exit statuses 0/1/2 are real on `develop`.
* Tests/probes actually run (Stage A): `SimulateMatchCliValidationTest` + `SimulateMatchResultTest`
  → 28 passed, Checkstyle 0; forked-JVM `HeadlessSimulationExitCodeTest` → 4 passed in 142.4 s.
  Rebuilt Stage A JAR probes: malformed options exit 2 in <1 s; invalid `-f` exit 2 (30.0 s);
  missing deck exit 2 (28.1 s); valid 2p seed 1001 exit 0 (34.268 s, 4680 ms game, Ai(1) won);
  `-c 1` timeout draw exit 0 (29.425 s, `Game Result: Game 1 ended in a Timeout Draw! Took 1121 ms.`,
  Match Result 0–0, no winner).
* Separation: Stage B did **not** cherry-pick Stage A; all Stage B measurements use the unmerged
  `develop` build. Stage A fixes remain required for a trustworthy production contract because the
  `develop` CLI always exits 0 and develop timeout output is internally inconsistent (§4.2).

---

## 2. Forge shared-state and concurrency audit (source inspection)

### 2.1 What Forge already supports

* Headless simulation entry point: `forge-gui-desktop/src/main/java/forge/view/SimulateMatch.java`.
  `simulate(String[] args)` initializes the model and plays one or more games sequentially in one
  JVM (`-n N` loops `simulateSingleMatch`; match mode loops until match over).
  `simulateSingleMatch(Match, int, boolean)` is public and runs one game via
  `TimeLimitedCodeBlock.runWithTimeout`.
* `SimulateMatch.simulateOffthreadGame(...)` is a stub returning `null`; there is no existing
  process-worker or multi-JVM simulation API, and no thread-safe concurrent simulation API.
* `Main.main` on `develop` calls `SimulateMatch.simulate(args)` and then unconditionally
  `System.exit(0)`; no structured result object/exit classification is exposed by `Main`.

### 2.2 Shared mutable state found (not exhaustive)

| State | Location | Nature / reset behavior | Measured/source implication |
|---|---|---|---|
| `FModel.reader`, `tokenReader`, `customReader`, `customTokenReader` | `forge-gui/.../FModel.java:91,384-399` | static; reassigned by every `FModel.initialize` | identity changed across repeated `simulate` calls; old readers become garbage, no explicit close |
| `FModel.magicDb` (`Suppliers.memoize`), preferences, formats, blocks, decks, quest/conquest, card pools (`cardPools`, `CardPoolCache`) | `FModel.java:92-302, 659+` | static memoized caches/shared mutable suppliers | never reset between games/calls; second `initialize` reuses populated card DB (`~30 s` saved) |
| `FModel.initialize` side effects | `FModel.java:304-467` | mutates `GamePlayerUtil.getGuiPlayer().setName`, `ForgePreferences.DEV_MODE`, AI profiles, CardTranslation, deck-gen matrix, etc. | not a clean reset; global settings/profile state persists across games in one JVM |
| `Localizer.instance` / `Lang` | `forge-core/.../Localizer.java:15,27` | process singleton, re-initialized per `FModel.initialize` | same identity across repeated calls (observed) |
| `SimulateMatch.flatMonteCarlo`, `flatMonteCarloMax` | `SimulateMatch.java:41-42` | static flags reset per `simulate` only based on args (`-mc`); shared globally | not safe for concurrent in-JVM simulations with different `-mc`; not reset by init-once helper unless caller does |
| `FlatMonteCarloStats.reset()` | `SimulateMatch.java:115` | static stats reset per `simulate` invocation | global stats/changed static caches; not per-game isolation |
| `MyRandom` RNG | `forge-core/.../MyRandom.java:64-121` | `InheritableThreadLocal<CountingRandom>`; `setRandom` replaces current thread's stream | seeds are per thread and inherited by new executor threads; code running on a pre-existing pool thread that does not inherit or calls `setRandom` separately can diverge; static RNG state is process-wide by thread |
| `BagRandomizer.random` | `forge-core/.../BagRandomizer.java:15` | `static Random = new SecureRandom()` | unseeded global RNG; used by `ChaosBoosterSupplier` (chaos/booster generation), not observed in Commander `sim` fixture path |
| `ThreadLocalRandom` | `PaperToken.java:213`, `RoguePlanebound.java:45` | JVM thread-local, not controlled by `MyRandom` seed | token-art index / rogue avatar only; unseeded outside simulation seed; not observed changing Commander game outcomes here |
| `AITimeoutTracker.SLOTS` (+ `ThreadLocal LIMIT`, static `repaintHook`) | `forge-core/.../AITimeoutTracker.java:55-56,191` | static `ConcurrentHashMap<Long, Slot>` per (game, player); `ThreadLocal` deadline stack | grows +2 slots per 2p game and +4 per 4p game, purges at 64→2 (measured); persistent reuse retains state until purge; no reset API |
| `Game.maxId` | `forge-game/.../Game.java:68-69` | static counter incremented per `Game` | monotonic process lifetime (`game_max_id` 1..36 in soak); unbounded for practical job counts, but observable cross-game state |
| `AiProfileUtil.loadedProfiles` | `forge-ai/.../AiProfileUtil.java:43` | static loaded profile map | cached profiles; changing profile files/config in a running worker is not isolated |
| Per-game/listener state (`GameLog`, event visitor subscription) | `Game.java:99,411,1151-1154`, `GameLog.java` | per-Game instance; `subscribeToEvents` registers per game | no static listener registry found for game events; per-game objects become garbage after completed games |
| Preferences / config / deck data | `FModel.java` memoized preferences; `CardPreferences.load`, `DeckPreferences.load`, `ItemManagerConfig.load` in `initialize` | static/memoized global state; loaded once/again without clearing | isolation assumption holds only if games do not change global prefs/deck config, or each worker gets isolated profile dirs |

### 2.3 Audit conclusion (source-only, before runtime numbers)

Forge is a single-process application with process-wide memoized card data, preferences and several
mutable static counters/maps (`AITimeoutTracker.SLOTS`, `Game.maxId`, `SimulateMatch` flags/stats,
`FModel.reader` identities). Per-game `Game`/`Match` objects own their logs/listeners, but reusing a
JVM does **not** reset static state; `FModel.initialize` re-runs some setup while memoized suppliers
keep prior data. Nothing here proves in-process thread safety for concurrent games. This supports
process-level worker isolation as the safe unit; sequential persistent reuse needs its own
determinism/leak evidence (below).

---

## 3. Worker architecture implemented (experimental only)

No production code changed. `docs/benchmarks/m0.5.3/**` adds:

* `worker/PersistentWorker.java` — experimental supervisor-side JVM worker, not wired to product.
  Modes: `init-once` (one `FModel.initialize`, then per job build `GameRules`/`RegisteredPlayer`/
  `Match` and call `SimulateMatch.simulateSingleMatch` with per-job `MyRandom` seed), `sim-call`
  (invoke production `SimulateMatch.simulate(args)` per request in one JVM), `selftest` (classifier
  probes). Captures engine stdout/stderr to per-job logs so stdout is a clean JSON-lines channel.
* `harness/run_experiments.py`, `harness/gf_harness.py`, `harness/analyze.py` — supervisor,
  per-worker isolated profiles (`APPDATA`, `LOCALAPPDATA`, `HOME`, `USERPROFILE`, `TEMP`, `TMP`,
  `-Duser.home`), fresh-CLI runner, Windows working-set/peak/private/CPU sampler, JSONL raw results.
* Temporary protocol documented in `docs/benchmarks/m0.5.3/README.md` (job id, fixtures, format,
  seed, game config; response fields status/game_result/winner/draw/timeout/error/timing/state).
  Process exit code alone is never treated as a game result; engine logs are classified separately.
* Experimental classification sees engine stdout only and returns `error` for inconsistent output
  rather than recording a draw/win. `develop` build lacks Stage A exit codes; all measurements are
  labeled accordingly.

---

## 4. Runtime evidence

All measurements below were taken with the `develop` build described above, using the fixed
M0.5.2 Commander fixtures and JVM args (`-Xmx4096m`, 120 s game timeout, `-q`, Deck directory
`forge-gui/res/quest/commanderprecons`). "Measured" fields come from harness timestamps, sampler
samples or engine JSON; "derived" fields are arithmetic on measured values (labeled as such).

### 4.1 Determinism and sequential reuse (measured)

**Init-once persistent worker, 2p** (`seq-2p`): worker ready (single `FModel.initialize`) in
**29.519 s**; six sequential games in one JVM:

| job | seed | wall s | game ms | winner | turn | slots | heap MB | RSS after MB |
|---|---|---|---|---|---|---|---|---|
| 0 | 1001 | 5.081 | 5003 | Ai(1)-Abzan Armor | 8 | 2 | 209.2 | 847.2 |
| 1 | 1001 | 2.331 | 2307 | Ai(1)-Abzan Armor | 8 | 4 | 209.2 | 855.3 |
| 2 | 1002 | 2.688 | 2668 | Ai(1)-Abzan Armor | 8 | 6 | 208.4 | 1316.0 |
| 3 | 1003 | 1.536 | 1516 | Ai(1)-Abzan Armor | 7 | 8 | 204.2 | 954.1 |
| 4 | 1001 | 1.705 | 1692 | Ai(1)-Abzan Armor | 8 | 10 | 209.4 | 946.5 |
| 5 | 1001 | 1.613 | 1601 | Ai(1)-Abzan Armor | 8 | 12 | 208.8 | 949.5 |

- Same seed (1001) repeated at jobs 0, 1, 4, 5: identical winner/result/turn; normalized engine
  log bodies (excluding `Game Result:` and `Match Duration` lines) are identical.
- Different seeds 1002 and 1003 produce different normalized log bodies; 1003 changes the winner
  turn (7 vs 8). The seeding is effective and per-game.
- A prior game does not change the next game's outcome on these fixtures: job 0 (first game after
  init) and jobs 4/5 (after games with other seeds) agree on winner/turn and normalized log body.
- `AITimeoutTracker.SLOTS` grew by exactly 2 per 2p game (2→12); `Game.maxId` 0→6; thread count
  stayed 7; heap used stayed 204.2–209.4 MB; `FModel.reader` identity stayed `872830530` (no
  re-initialize), `magicDb` identity stable. Shutdown clean, exit 0, sampler peak 1320.3 MB.

**Init-once persistent worker, 4p** (`seq-4p`): ready in **28.660 s**; two sequential seed-2001
games, both won by `Ai(3)-Ahoy Mateys` on turn 23; game ms 39,308 then 27,691 (normalized logs
identical; only wall-clock duration lines differ). Slots 4→8, heap ~285–299 MB, session peak RSS
845.0 MB, clean shutdown exit 0. The 4p game is roughly an order of magnitude longer than 2p, so
the bounded 4p persistent run uses fewer games per worker.

**Repeated production `SimulateMatch.simulate` in one JVM** (`sim-call` mode, 2p): worker JVM
startup 201 ms (no model init at startup). Job 0 (seed 1001) wall 32.916 s (game_ms 4824) — the
first call pays the full `FModel.initialize` cost. Job 1 (seed 1001) wall 2.344 s (game_ms 2314),
job 2 (seed 1002) wall 2.330 s (game_ms 2301). Thus repeated production CLI calls in one JVM
amortize the ~30 s card-DB/preferences initialization almost entirely: second/third call overhead
above game time is only ~20–30 ms. But each call constructs a new `CardStorageReader`
(`FModel.reader` identity 345127166 → 886259869 → 1589231485), while memoized `magicDb`
(168549346) and `Localizer` (796667727) remain identical. `SimulateMatch.simulate` therefore
amortizes via memoized static caches; it does **not** reset static state. Thread count stayed 7,
heap ~209 MB, slots 2→6, `Game.maxId` 1→3, exit 0, sampler peak 970.8 MB. Log bodies include
banner/init lines, so they are not directly comparable to init-once logs; outcome signature
(winner/turn) matches.

### 4.2 36-game soak in one persistent JVM (measured)

`soak2p`: one init-once worker (ready 30.268 s) played 36 games cycling seeds
`[1001, 1002, 1003]` twelve times.

- Outcome signatures are identical per seed across all 12 occurrences (seed 1001: turn 8;
  1002: turn 8; 1003: turn 7; all won by `Ai(1)-Abzan Armor`); normalized engine logs are
  byte-identical per seed across all 12 occurrences.
- Game time: first game 5.046 s (warm-up/JIT), subsequent games 1.204–2.751 s; no upward trend
  (median ~1.55 s).
- `AITimeoutTracker.SLOTS`: 2, 4, …, 64 after games 1–32, then **2** after game 33, 4, 6, 8.
  This matches a purge-at-threshold behavior (`AITimeoutTracker.PURGE_THRESHOLD = 64`): static
  per-game slots accumulate to 64 and are purged, then regrow. So the static map is bounded but
  retains up to 64 stale per-game slots between purges (source-verified constant).
- Heap used: 202.4–209.5 MB after every game (no growth); `Game.maxId` grew monotonically 1→36
  (unbounded static counter in normal operation); thread count 7 at diagnostics.
- RSS after responses: mostly 895–980 MB with periodic spikes to 1250–1335 MB (G1 GC/heap
  expansion); sampler peak **1348.9 MB**, session peak total RSS 1344.6 MB. No monotonic growth
  across 36 games, but the spikes are large enough to matter for worker sizing.
- Shutdown clean, exit 0.

**Interpretation (hypothesis, bounded by 36 games and one fixture pair):** sequential persistent
reuse of an initialized JVM preserved deterministic outcomes and stable heap over 36 2p games and
showed no cross-game result contamination on these fixtures. The engine is not stateless,
however: static slot maps, `Game.maxId`, reader identity and preferences persist, and 36 games is
short. This supports bounded persistent workers as a practical throughput design, **not** an
unbounded production worker assumption.

### 4.3 Failure and cancellation behavior (measured)

All fault-injection paths are harness-only request fields; no product code knows about them.

**Malformed requests and failed initialization** (`protocol-validation`, corrected rerun at
03:32:53–03:33:46 UTC; worker ready in 39.407 s):

| input / job | result | wall |
|---|---|---|
| malformed line `this is not json` | `error` / `rejected`, no result, no winner, malformed-JSON error | 0.006 s |
| malformed line `[1,2,3]` | `error` / `rejected`, "expected a JSON object" | 0.001 s |
| invalid requests: missing `format`, missing/non-numeric `seed`, missing `decks`, empty `decks`, `timeout_seconds=0`, missing `job_id` (6 cases) | `error` / `rejected`, no result, no winner, precise diagnostic | 0.001–0.004 s |
| engine failure: invalid deck name | `error` / `failed`, "Could not load deck …", no result | 0.024 s |
| engine failure: missing `deck_dir` | `error` / `failed`, "Could not load deck … does-not-exist …" | 0.006 s |
| engine failure: injected exception before game launch | `error` / `failed`, "injected fault before game launch" | 0.002 s |
| follow-up valid 2p seed 1001 game | `completed` / `completed_game`, win `Ai(1)-Abzan Armor`, turn 8, game_ms 11915 | 12.066 s |

Every malformed/invalid request was rejected before touching the engine (milliseconds, no
`game_result`/`winner`). `bad_jobs_all_non_success=true`; the worker stayed alive (7 threads,
heap ~209 MB, `AITimeoutTracker` slots 2, `Game.maxId` 1) and shut down cleanly. The follow-up
game took 11.9 s (longer than the 1.5–5 s in the determinism run; raw value kept as measured).
One earlier run of this scenario had a harness bug (the `deck_dir` override was overwritten by
`prepare_request()`, so the "missing directory" case actually ran the valid fixture); the
harness was fixed and the corrected scenario re-run; the stale record and logs were removed.

**Timeout abort on the develop build** (`timeout-behavior`, 1 s game timeout, non-quiet):

- The 1 s game timeout returned in **1.387 s** (supervisor wall). The worker classified it as
  `status=error`, `execution_status=failed`, `game_result=null`, `winner=null`,
  `draw=false`, `timeout_draw=false`, because the develop JAR printed an internally inconsistent
  result: `Stopping slow match as draw`; `Game Outcome: Turn 0`; **both** players "has won
  because all opponents have lost"; `Match Result: Ai(1) 1 — Ai(2) 0`; `Game Result: Game 1 ended
  in 1219 ms. Ai(1)-Abzan Armor [TDC] [2025] has won!`. It was **not** reported as success and
  not invented as a draw. (Stage A / PR #8 fixes the engine-side classification to print a clean
  `Timeout Draw`; Stage B intentionally measured the unmerged `develop` build.)
- **Lingering thread:** the diagnostics snapshot taken immediately after the timeout response
  showed `thread_count=8` including `pool-34-thread-1|RUNNABLE|non-daemon`; the next jobs begin
  after that snapshot. `TimeLimitedCodeBlock.runWithTimeout` creates a new single-thread
  executor and on `TimeoutException` only calls `future.cancel(true)` without joining the task
  (source-verified, `forge-gui-desktop/.../TimeLimitedCodeBlock.java:23-35`). The timed-out game
  task can therefore still be running/unwinding when `simulateSingleMatch` returns and a
  persistent worker accepts the next request.
- After the timeout, the same worker completed two valid 2p seed-1001 jobs: wall 9.425 s
  (game_ms 9391) and wall 5.310 s (game_ms 5289), both `Ai(1)-Abzan Armor` turn 8, identical
  outcome; diagnostics afterwards showed 7 threads, 4 slots, `Game.maxId=3`, clean shutdown
  exit 0. Outcome did not visibly contaminate, but both follow-up games were slower than the
  1.5–2.7 s typical steady games, consistent with the lingering task still winding down for
  part of that interval (hypothesis; not directly timed). `AITimeoutTracker` slots read 0 right
  after the timeout (normal games add 2).

**Hung worker / supervisor timeout and replacement** (`supervisor-hang`): two workers were
started concurrently (`init_ms` 49,477 and 49,705 — about 49.7 s each, versus ~28.7–29.5 s for
a single worker; concurrent initialization is CPU-heavy). Worker w1 received a 60 s
`sleep_before_game` fault under a 2.0 s supervisor timeout: attempt result
`supervisor_timeout` (wall 2.015 s), no response, not marked successful; the supervisor killed
the process (exit code 1 from termination). Meanwhile the healthy worker completed two valid
2p seed-1001 games during/after the hang: wall 14.170 s (game_ms 13988) and wall 6.895 s
(game_ms 6865), both win `Ai(1)-Abzan Armor` turn 8 (`other_worker_unaffected=true`, clean
shutdown). A fresh replacement worker for the killed slot initialized in 56.011 s and
completed a valid job (win `Ai(1)-Abzan Armor`, turn 8, game_ms 12366; `replacement_clean=true`,
clean shutdown).

**Worker exits after completing a game but before returning the response** (`exit-after-game`,
fault exits code 17 after writing the job log, before emitting JSON): the job attempt ended
`worker_exited` after 9.118 s with `EOF while awaiting response for job lose-result`; the
supervisor reported **no result** and did not mark it successful. The orphaned job log on disk
*does* contain the complete game and `Game Result: Game 1 ended in 8839 ms. Ai(1)-Abzan Armor
has won!`, showing the game finished but the result was never acknowledged. A replacement
worker initialized in 48.386 s and completed a valid job (wall 9.06 s, game_ms 8924, win
`Ai(1)-Abzan Armor` turn 8, clean shutdown). Implication: the supervisor must treat "no
response" as incomplete/failed even if a log exists; reconciling a completed-but-unreported
game requires a durable job ledger keyed by `job_id` (otherwise a retry after a lost response
would re-run the game and could double-count without one). Deterministic seeding makes the
re-run reproduce the same outcome, but that does not by itself solve accounting.

**Crash during game and cancellation isolation** (`crash-cancel-isolation`, rerun
03:34:13–03:36:49 UTC):

- Two workers A and B initialized concurrently in ~50.3 s / 50.1 s.
- **Crash isolation:** A was injected to `Runtime.halt(23)` 1.2 s into a game. Its job ended
  `worker_exited` after wall 1.319 s, exit code 23, with EOF awaiting response; it was not
  marked successful. Worker B, started in parallel, completed its valid 2p seed-1001 game
  normally (wall 12.221 s, game_ms 12079, win `Ai(1)-Abzan Armor` turn 8); B's diagnostics
  afterwards: 7 threads, heap 219.5 MB, slots 2, `Game.maxId=1` — unaffected.
- **Cancellation isolation:** a replacement A2 became ready in 36.938 s and began a 4p
  seed-2001 game; the supervisor killed it 2 s in. The cancelled job ended `worker_exited`
  after 2.077 s, exit code 1, never marked successful (`cancelled_job_marked_success=false`,
  supervisor outcome `cancelled_by_supervisor_worker_killed`). Worker B concurrently completed
  another valid 2p game (seed 1002: wall 6.938 s, game_ms 6925, win `Ai(1)-Abzan Armor` turn 8);
  B diagnostics: 7 threads, heap 218.9 MB, slots 4, `Game.maxId=2`.
- **Recovery:** a second replacement A3 initialized in 36.839 s and completed a valid 2p
  seed-1001 job (wall 10.125 s, game_ms 9991, win `Ai(1)-Abzan Armor` turn 8) and shut down
  cleanly; B also shut down cleanly (exit 0). No failed/cancelled job was reported as a win,
  draw, or completed game; no stale result from the killed worker appeared.

**What the failure evidence does and does not prove:** process isolation contains crashes,
kills, hangs, malformed requests and pre-game exceptions; the supervisor can detect worker
death/timeout, does not fabricate a result, and can replace a worker cleanly. In the timeout
case the engine process survives but is *not* proven clean: the game thread is still alive at
response time on develop, so production should recycle the worker after a timeout rather than
reuse it. When a worker dies after completing a game but before responding, the game is
neither acknowledged nor counted; recovery at-least-once semantics and duplicate prevention
need a durable job ledger in a future orchestration layer (not implemented here).

### 4.4 Concurrency and memory scaling (measured)

**Measurement window:** 2026-12-26 03:37:12–04:20:27 UTC, run sequentially with no other
deliberate workload on the same machine (Windows 11, Ryzen AI 9 365 10 cores / 20 logical
processors, 31.12 GiB RAM, Liberica JDK 17.0.21.1, `develop` JAR `E58F80…AF8E`, metadata in
`raw/metadata.json`). Trials: fresh 2p ×3, fresh 4p ×2, persistent 2p ×2, persistent 4p ×2;
27 run records, **93/93 games completed, 0 failures, 0 timeouts**. Persistent games per worker
`K` were fixed before measurement: 2p w1/w2/w4 = 5/3/2; 4p = 2/2/1.

**Cross-session caveat (important):** Absolute durations in this window were slower than the
M0.5.2 baseline and than the earlier Stage B determinism/soak session (2026-12-24). Fresh 2p-w1
group wall mean was 48.50 s here vs 42.96 s in M0.5.2; fresh 4p-w1 was 100.49 s vs 71.40 s, with
4p game mean 62.25 s vs 36.65 s. Persistent 2p steady games took 4.1–5.9 s after the first game
here vs 1.5–2.7 s in the 2026-12-24 soak. No deliberate load was running; the cause of the drift
was not identified. All configurations were run back-to-back in the same window on the same JAR,
so **within-window comparisons** (worker counts, fresh vs persistent, memory scaling) are the
valid evidence. Comparisons to M0.5.2 are labeled and are not used to claim absolute speedups.

#### Fresh JVM per game (`-n 1`, one process per game)

| Config | Workers | Trials | Completed | Group wall s, mean (min–max) | Init to `Simulation mode` s, median | Game ms, median (mean) | Games/h mean (min–max) | Peak total RSS MB mean (max) | Per-worker peak RSS MB range | CPU cores mean |
|---|---|---|---|---|---|---|---|---|---|---|
| 2p | 1 | 3 | 3/3 | 48.502 (47.051–49.236) | 38.552 | 10019.0 (9722.0) | 74.257 (73.118–76.512) | 804.6 (815.1) | 796.6–828.2 | 2.17 |
| 2p | 2 | 3 | 6/6 | 56.688 (55.536–57.492) | 44.721 | 11848.5 (11462.2) | 127.039 (125.234–129.645) | 1375.5 (1390.6) | 685.4–706.5 | 4.15 |
| 2p | 4 | 3 | 12/12 | 73.233 (72.355–74.942) | 57.222 | 15282.5 (14384.2) | 196.685 (192.148–199.017) | 2722.2 (2753.4) | 685.4–709.0 | 7.48 |
| 4p | 1 | 2 | 2/2 | 100.486 (94.295–106.677) | 37.984 | 62247.0 (62247.0) | 35.962 (33.747–38.178) | 822.2 (832.0) | 813.9–843.5 | 1.88 |
| 4p | 2 | 2 | 4/4 | 117.047 (110.576–123.519) | 43.972 | 72826.0 (72621.0) | 61.703 (58.291–65.114) | 1586.5 (1630.9) | 723.8–836.2 | 3.74 |
| 4p | 4 | 2 | 8/8 | 145.873 (138.519–153.227) | 57.845 | 87291.5 (86558.3) | 98.968 (93.978–103.957) | 3022.3 (3245.5) | 703.8–835.8 | 7.16 |

All fresh runs exited 0 and produced the expected outcome for their seed. `Group wall` starts
before launching all workers; `peak total RSS` is the peak of the sum of concurrently sampled
working sets; per-worker peak RSS is the process working-set peak.

#### Persistent init-once JVM workers (one `FModel.initialize`, then K bounded games)

| Config | Workers | Trials | K/worker | Completed | Group wall s mean | Ready s median (range) | Steady window s mean (derived) | Games/h incl startup mean | Steady games/h mean (derived) (range) | Game ms median (mean) | Peak total RSS MB mean (max) | Per-worker peak RSS MB range | Heap used MB range | CPU cores mean |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 2p | 1 | 2 | 5 | 10/10 | 65.124 | 37.151 (36.741–37.561) | 27.798 | 276.393 | 647.679 (637.786–657.572) | 4370.5 (5514.2) | 1078.3 (1232.1) | 928.0–1239.9 | 203.9–209.3 | 2.30 |
| 2p | 2 | 2 | 3 | 12/12 | 67.857 | 43.873 (43.091–44.810) | 23.400 | 318.453 | 924.492 (888.191–960.792) | 6226.0 (7658.1) | 1528.3 (1550.1) | 706.9–825.9 | 204.3–209.5 | 4.50 |
| 2p | 4 | 2 | 2 | 16/16 | 81.859 | 55.030 (54.477–57.957) | 25.186 | 352.526 | 1152.084 (1052.798–1251.370) | 13003.5 (12306.7) | 2955.1 (3104.4) | 705.6–965.1 | 203.9–209.5 | 8.37 |
| 4p | 1 | 2 | 2 | 4/4 | 144.160 | 36.831 (36.767–36.895) | 107.178 | 50.031 | 67.383 (63.662–71.105) | 51759.0 (53499.8) | 860.8 (861.9) | 859.7–864.4 | 247.4–285.9 | 1.72 |
| 4p | 2 | 2 | 2 | 8/8 | 164.414 | 43.331 (43.060–44.128) | 120.406 | 87.740 | 120.029 (112.813–127.245) | 58846.0 (59818.0) | 1449.2 (1450.6) | 723.9–733.0 | 248.5–285.4 | 3.39 |
| 4p | 4 | 2 | 1 | 8/8 | 140.887 | 54.450 (53.386–55.229) | 85.688 | 102.368 | 168.810 (157.499–180.121) | 84237.0 (84419.4) | 2844.2 (2880.0) | 702.8–745.8 | 248.2–285.7 | 7.35 |

All persistent workers initialized, completed every assigned game, and shut down cleanly
(`exit 0`). `Ready` is supervisor launch to worker `ready` message (one `FModel.initialize`);
`steady window` is derived from the synchronised post-init start barrier to the last response;
`steady games/h` divides completed games by that window and excludes initialization. `K` is
small by design (bounded workload), so steady-window rates are short-horizon estimates, not
long-run capacity.

**Scaling and warm-up observations (measured):**

- Fresh throughput scales sublinearly: 2p 74.26 → 127.04 (**1.71×**) → 196.69 (**2.65×**)
  games/h for 1/2/4 workers; 4p 35.96 → 61.70 (1.72×) → 98.97 (2.75×). Group wall still grows
  with worker count (2p 48.5 → 56.7 → 73.2 s; 4p 100.5 → 117.0 → 145.9 s) because each
  concurrent JVM's initialization stretches (median `Simulation mode` 38.6 → 44.7 → 57.2 s for
  2p) and its game slows (2p game median 10.0 → 11.8 → 15.3 s; 4p 62.2 → 72.8 → 87.3 s).
- Persistent steady-window throughput (derived): 2p 647.7 → 924.5 (**1.43×**) → 1152.1
  (**1.78×**) games/h; 4p 67.4 → 120.0 (1.78×) → 168.8 (2.50×). Individual games also slow as
  workers increase: 2p mean game ms 5,514 → 7,658 → 12,307; 4p 53,500 → 59,818 → 84,419. The
  4p-w4 figure rests on K=1 (one game per worker) and is the least robust rate.
- Within a persistent worker, the first game after initialization is slowest
  (2p-w1 9,277/10,354 ms, later games 3,403–5,892 ms; 2p-w4 first games 15,429–17,105 ms,
  second games 6,626–10,578 ms), consistent with warm-up/JIT after the single init. Slower
  concurrent times are measured; the mechanism is a hypothesis (CPU/memory-bandwidth/GC
  contention), not profiled.
- Persistent "games/h incl startup" ratios for 1→2→4 are 276.4 → 318.5 → 352.5 (2p) and
  50.0 → 87.7 → 102.4 (4p). They are **not** pure scaling measures: K drops as workers rise
  (5→3→2 for 2p; 2→2→1 for 4p) and concurrent init grows (median ready 37.2 → 43.9 → 55.0 s
  for 2p; 36.8 → 43.3 → 54.5 s for 4p), so startup is spread over fewer games per worker.

**Fresh vs persistent (same window; ratios derived from measured totals):**

- 2p-w1: five fresh JVMs would take `5 × 48.50 = 242.5 s` (derived) vs **65.1 s** for the
  K=5 persistent worker — **3.72×** less wall (incl-startup 276.4 vs 74.3 games/h). The
  persistent steady-window rate (647.7 games/h) is 8.7× the fresh-w1 rate, but excludes the
  ~37 s init and covers only 5 games. Compare M0.5.2's sequential cold rate of 83.8 games/h
  (cross-session caveat applies).
- 4p-w1: two fresh JVMs would take `2 × 100.49 = 201.0 s` vs **144.2 s** for K=2 — **1.39×**
  less wall (incl-startup 50.0 vs 36.0 games/h; steady derived 67.4 vs 36.0). Gains are smaller
  because 4p games (45–66 s at w1) dominate the ~37 s init and concurrency slows 4p games more.
- Startup remains the floor for short horizons: for K=1, a persistent worker's estimated
  `ready + first game` is roughly 37 + 9.3 ≈ 46 s (derived projection from measured parts, not
  a separately measured run) vs 48.5 s fresh — only a modest gain. The persistent advantage
  grows with games per worker. Repeated `SimulateMatch.simulate` in one JVM (`sim-call`, §4.1)
  also amortizes init (~20–30 ms overhead after the first ~33 s call) but relies on memoized
  statics and still recreates `FModel.reader`/re-runs initialization.

**Memory and CPU scaling (measured):**

- Peak total RSS is roughly linear in worker count: fresh 2p 804.6 → 1375.5 → 2722.2 MB;
  persistent 2p 1078.3 → 1528.3 → 2955.1 MB; fresh 4p 822.2 → 1586.5 → 3022.3 MB; persistent 4p
  860.8 → 1449.2 → 2844.2 MB. Typical per-worker peak is ~0.70–0.85 GB; the largest single
  worker peak observed was 1239.9 MB (2p-w1). A planning budget of **~1 GB per worker** covers
  the observed spread; 4 workers peaked at 3.25 GB (fresh 4p-w4 trial 1), ~10% of 31.12 GiB.
- Heap used after responses was stable: 203.9–209.5 MB for every 2p job and 247.4–285.9 MB for
  every 4p job (higher with 4 players); RSS-after-response fluctuates from GC/heap commit and
  working-set behavior rather than steady used-heap growth. With K≤5 and 1–2 trials, no
  long-run leak slope can be estimated from these runs; the 36-game soak (§4.2) is the longest
  sequential evidence and showed stable heap but RSS spikes to ~1.35 GB.
- CPU cores used (sum of worker CPU time / group wall): fresh 2p 2.17 → 4.15 → 7.48, fresh 4p
  1.88 → 3.74 → 7.16; persistent 2p 2.30 → 4.50 → 8.37, persistent 4p 1.72 → 3.39 → 7.35. At 4
  workers only ~7–8.4 of 20 logical cores are busy, so the machine is not CPU-saturated;
  sublinear throughput scaling is therefore not explained by lack of cores and points to
  per-worker contention/initialization overhead (hypothesis; no profiler breakdown was run).

**Outcome consistency across all suites (measured):** for every (config, seed) tested, the
recorded outcome signature was identical in sequential determinism, 36-game soak, fresh-JVM,
and persistent runs: 2p seed 1001 — 36 observations, all win `Ai(1)-Abzan Armor` turn 8; seed
1002 — 40 observations, all same winner turn 8; seed 1003 — 28 observations, all same winner
turn 7; 4p seed 2001 — 16 observations, all win `Ai(3)-Ahoy Mateys` turn 23; seed 2002 — 17
observations, all win `Ai(4)-Animated Army` turn 14; seed 2003 — 3 observations, all win
`Ai(1)-Abzan Armor` turn 17. **140 observations, 0 conflicts.** (Normalized log-body identity
was separately verified over the determinism and soak runs; fresh CLI logs include
initialization output and were not byte-compared.)

**Practical worker count on this benchmark machine:** 1, 2 and 4 workers all completed 100% of
their requested games with consistent outcomes; 4 workers used at most ~3.25 GB total RSS and
~7–8.4 logical cores. That leaves substantial RAM/CPU headroom on a 31.12 GiB / 20-thread
machine, so **4 is validated as a bounded-workload ceiling**; the diminishing throughput return
(2p steady 1.43× at 2 workers and 1.78× at 4 vs 1) suggests 2–4 workers is the practical initial
pool range. 8 workers is only a linear projection (~6–8 GB RSS, not measured) and must be tested
before use.

---

## 5. Stage C decision answers

1. **Can Forge safely execute multiple games sequentially in one JVM?** Conditionally yes for
   bounded reuse on tested fixtures. One init-once worker preserved deterministic outcomes per
   seed across 6-game determinism runs, a 36-game soak, and 2–5 game measurement runs, with
   stable used heap (204–209 MB 2p; 247–286 MB 4p) and clean shutdown. It is not a clean reset:
   `AITimeoutTracker.SLOTS` accumulates +2 (2p) / +4 (4p) per game until purge at >64,
   `Game.maxId` grows monotonically, `FModel.reader` is replaced by each `simulate` call,
   preferences/AI profiles/card caches are memoized globals, and a timed-out game leaves a live
   non-daemon thread at response time. Evidence covers two Commander fixtures and short
   horizons; long soaks, more decks/formats/settings, and timeout reuse are unproven.
2. **Can independent JVMs run concurrently without interference?** Yes for result isolation
   within this workload. 1/2/4 fresh and persistent JVMs completed 93/93 measurement games with
   outcomes identical to sequential runs; the failure suite showed a crashed, hung, or killed
   worker did not change a coexisting worker's result, and replacements ran cleanly. Workers
   share only read-only resources/cwd and use isolated profile directories. The interference
   observed is performance contention (longer init and game times as workers increase), not
   result corruption. In-process (thread) concurrency remains unproven and is not recommended.
3. **Does persistent reuse produce meaningful measured throughput improvement?** Yes for
   multi-game workloads, and the gain grows with games per worker. Same-window 2p-w1 K=5 took
   65.1 s for 5 games vs an estimated 242.5 s for 5 fresh games (3.72× less wall; 276.4 vs 74.3
   games/h including startup); the steady-window rate was 647.7 games/h (8.7× fresh w1, short
   horizon, init excluded). 4p-w1 K=2 improved 1.39× in wall (144.2 vs 201.0 s; steady 67.4 vs
   36.0 games/h). For K=1 the gain is small because ~37 s init still dominates. Persistent
   concurrency returns diminish: 2p steady derived 647.7 → 924.5 → 1152.1 games/h at 1/2/4
   workers, with individual games slowing under concurrency.
4. **How does memory scale with worker count?** Roughly linearly with a ~0.7–0.85 GB typical
   per-worker peak and occasional spikes to ~1.24 GB; peak total RSS was ~0.80–0.86 GB at 1,
   ~1.4–1.6 GB at 2, and ~2.7–3.25 GB at 4 workers across fresh/persistent and 2p/4p. Used heap
   stays ~204–209 MB (2p) or ~247–286 MB (4p); most RSS is JVM/GC/native overhead. Budget
   ~1 GB per worker; no long-run leak slope is established.
5. **What is the practical worker count on the benchmark machine?** 1–4 workers are proven
   stable on this machine; 4 workers fit in ~3.25 GB of 31.12 GiB and use ~7–8.4 of 20 logical
   cores. Given sublinear scaling, 2–4 workers is the practical initial local pool range with
   4 as the validated ceiling; 8+ is unmeasured projection.
6. **What failure modes remain unresolved?** (a) Timeout abort can leave a live engine thread
   after the response on the develop build; timed-out workers must be killed and replaced, not
   reused. (b) A worker can finish a game and die before returning the result (orphan log shows
   a win, supervisor has no acknowledged result): durable job accounting/idempotency is
   unsolved and required to prevent lost or duplicate counting on retry. (c) Detecting hangs
   relies on supervisor timeouts; replacement readiness costs ~37–56 s. (d) The develop CLI
   always exits 0 and emits inconsistent timeout output; Stage A/PR #8 (and PR #6) must land
   before a trustworthy production contract. (e) Static state is never fully reset
   (`AITimeoutTracker`, `Game.maxId`, caches/preferences, static flags), and `sim-call` re-runs
   initialization; long-horizon leak/contamination risk is not characterized beyond 36 games /
   one fixture pair. (f) The worker protocol and log classifier are experimental, stdout-based,
   and locale/log-format sensitive. (g) No cooperative in-worker cancellation was tested — only
   supervisor process termination. (h) Only Windows 11 on one machine and four decks were
   tested.
7. **Is isolation sufficient to begin a Goldforge orchestration layer?** Yes for a local
   process-pool prototype, with explicit safeguards: one game per worker process, isolated
   profile directories, a supervisor-owned job ledger keyed by `job_id` for idempotent
   acceptance, structured result validation that never trusts process exit code alone, worker
   recycling on any timeout/cancellation/failure and after a bounded number of games, bounded
   `-Xmx`/memory budget, and readiness/replacement handling. Before production, the CLI
   result/exit-code fixes must be merged, timeout/cancellation cleanup confirmed, longer soaks
   with more fixtures run, and retry/accounting semantics designed and tested.
8. **Fresh JVMs, persistent JVMs, or hybrid?** A **hybrid built around a bounded persistent
   worker pool**: persistent JVM workers reuse initialization across games, while the
   supervisor recycles a worker after faults/timeouts/cancellation and periodically (bounded
   lifetime), replacing it with a fresh JVM. Fresh-JVM-per-game alone wastes ~30–39 s of
   initialization per game and is only justified for clean-state recovery/verification; purely
   unbounded persistent reuse is not supported because static state is never reset and the
   timeout path is unclean.
9. **What additional evidence is needed before production?** Longer soaks (hundreds–thousands
   of games across more decks, formats, AI profiles, timeouts, and draws) to characterize
   caches/RSS/GC/static maps; verification of timeout/cancellation cleanup with the Stage A
   engine fixes merged; explicit cancellation semantics; 6/8/16-worker scaling on target
   hardware (memory bandwidth/CPU contention); repeated fail/replace cycles under load; a
   durable job ledger with idempotency/deduplication tests; schema/versioning and hardening of
   the worker protocol and classifier; profile/preferences isolation and cleanup checks;
   re-baselined absolute timings under a fixed power plan with more trials; and Linux/macOS
   validation if those targets matter.
10. **Isolated-worker architecture direction (proposal):** Use **process-isolated persistent
    JVM workers in a bounded pool** (not in-process threads), supervised over a minimal
    structured request/response protocol carrying `job_id`, fixture/deck identity, format,
    per-game seed, and game config, with a durable supervisor job ledger and worker recycling
    rules. Start with 2–4 workers and ~1 GB/worker planning budget on hardware like this
    benchmark machine; increase only with measured soak evidence. Keep the harness protocol
    and worker experimental until the owner accepts an architecture decision and the CLI
    fixes land.

---

## 6. Recommendation and next steps (proposal; not yet an accepted decision)

**Recommended direction:** a supervisor-owned, process-isolated persistent worker pool with
bounded worker lifetimes, per-game persisted seeds, a durable `job_id`-keyed ledger, and strict
result classification/recycling. Rationale in one line: sequential reuse is deterministic and
fast after one ~37 s initialization, 1/2/4 independent JVMs do not contaminate each other, 4
workers fit comfortably in memory, and process isolation contains the crashes, hangs, and
cancellations that in-process workers could not.

**Why not the alternatives now:**

- *Fresh JVM per game:* simple and clean, but pays ~30–39 s initialization per game; only
  appropriate as the replacement/recovery path or for clean-reference checks.
- *In-process / threaded workers:* no thread-safety proof for Forge's static state, readers,
  caches, RNG thread-locals, or timeout executor; not recommended.
- *Unbounded persistent workers:* static maps/counters are never reset (`AITimeoutTracker.SLOTS`
  purge only at >64, `Game.maxId`, memoized prefs/caches) and the timeout path can leave live
  engine threads; periodic and fault-triggered recycling is required.

**Evidence to gather next (in order):**

1. Merge/land Stage A/PR #8 (CLI validation + reliable 0/1/2 exits + clean timeout-draw
   output) and PR #6's result classification; re-run the timeout-behavior and exit-after-game
   failure scenarios on that build to confirm clean engine behavior and thread cleanup.
2. Write a short orchestration design/ADR (owner decision) covering worker lifecycle, protocol
   schema, durable job ledger/idempotency, retry policy, recycling thresholds, and observability.
3. Build a minimal supervisor prototype (not part of this branch) with integration tests for
   crash/hang/cancel/timeout/replacement, duplicate suppression, and result validation.
4. Extend measurements: longer soak (hundreds of games, more decks/formats), 6–8 worker scaling,
   memory/CPU profiling, and a fixed-power-plan baseline with more trials.
5. Update `docs/DECISIONS.md` only after owner approval of the architecture direction.
