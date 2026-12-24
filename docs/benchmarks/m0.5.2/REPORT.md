# M0.5.2 Commander Simulation Performance Benchmark Report

**Date:** 2026-12-24  
**Task:** M0.5.2 — Benchmark Commander simulation throughput and resource use  
**Branch:** `m05/commander-performance-benchmark` (from `origin/develop` at `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`)  
**Status:** Pilot benchmark executed and analyzed; documentation/data-only branch, no product code changes. Stage A result-classification fix (PR #6) is not merged into `develop`.  
**Raw data:** `docs/benchmarks/m0.5.2/raw/`  
**Harness:** `docs/benchmarks/m0.5.2/run_benchmark.py`

## 1. Executive summary

- **20 cold fresh-JVM Commander games completed** (10 two-player, 10 four-player pod), all exit code 0, 0 timeouts, 0 failures.
- **10 additional games completed in 2 multi-game single-JVM runs** (`-n 5` each config), all exit code 0, 0 timeouts.
- **2p cold run:** median wall **41.07 s** (mean 42.96 s, min 39.33 s, max 60.46 s); median game execution **5.84 s** (mean 8.42 s, min 4.50 s, max 29.50 s). Measured sequential cold throughput: **83.80 games/hour**.
- **4p cold run:** median wall **69.43 s** (mean 71.40 s, min 54.19 s, max 85.67 s); median game execution **37.41 s** (mean 36.65 s, min 18.08 s, max 52.54 s). Measured sequential cold throughput: **50.42 games/hour**.
- **Resource/card initialization dominates 2p cold wall time (~79.8% of mean wall)** and is still ~48.3% for 4p. Startup to `Simulation mode` was similar for both configs (mean 34.28 s 2p vs 34.49 s 4p).
- **Peak working set:** median 873.4 MB (2p cold) and 886.6 MB (4p cold); single JVM running 5 successive games peaked at 1214.3 MB (2p) and 927.9 MB (4p).
- **Average CPU use:** ~2.3 logical cores active on average during cold runs (mean 234.5% of one core for 2p and 231.2% for 4p, or ~11.5–11.7% of the 20 logical processors). CPU was sampled at process level with no profiler breakdown; the multi-threaded card/resource loading and JVM activity are the likely contributors.
- **In-JVM reuse opportunity:** steady-state incremental game intervals (games 2–5 of a fresh JVM) averaged **3.58 s** for 2p (median 3.44 s) and **49.39 s** for 4p (median 40.15 s, one 90.4 s outlier). Reusing a JVM avoids repeating the ~34–35 s startup per game, but these steady-state estimates rest on only 4 incremental games per config.
- **All 100/500/1000-game figures in this report are projections** from measured means/medians, not measured batch runs. They assume one sequential process, stable machine state, and zero failures/timeouts.
- **Do not treat win/outcome frequencies here as authoritative win rates.** The Stage A fix for timeout/draw classification and failure exit codes (PR #6) is not merged into `develop`; no timeouts occurred in this benchmark, so completed-game timing is usable, but win-rate analysis needs the corrected result path and balanced seeds.

## 2. Environment and controls

| Item | Value |
|---|---|
| OS | Microsoft Windows 11 Home, version 10.0.26300, 64-bit |
| CPU | AMD Ryzen AI 9 365 w/ Radeon 880M, 10 cores / 20 logical processors, reported max clock 2000 MHz |
| RAM | 33,412,730,880 bytes (~31.12 GiB) |
| Power plan | `Balanced` (`381b4222-f694-41f0-9685-ff5bb260df2e`) |
| Java | BellSoft LibericaJDK 17.0.21.1+5-LTS (`openjdk version "17.0.21.1" 2026-11-17 LTS`) |
| Maven | Apache Maven 3.9.16 |
| Benchmark harness | Python 3.15.2, Windows `GetProcessMemoryInfo` / `GetProcessTimes` sampling |
| Source revision | `develop` commit `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633` |
| Build command | `mvn -B clean package -pl forge-gui-desktop -am -DskipTests` |
| Build result | `BUILD SUCCESS` in 2:34 min; 0 Checkstyle violations in all built modules; 2 recorded warnings (platform locale date/time formatting, `jre.path not set`) |
| Built jar | `forge-gui-desktop/target/forge-gui-desktop-2.0.17-SNAPSHOT-jar-with-dependencies.jar`; 34,044,519 bytes; SHA-256 `4FA001E480D1669CE6C40B040F02EC4A006CEDCF2D7246C62384E58A5AC8E3A9` |
| JVM args | `-Xmx4096m -Dio.netty.tryReflectionSetAccessible=true -Dfile.encoding=UTF-8` |
| Forge resources | Repository `forge-gui/res` at the same commit; startup logs report 34,491 card files and 865 token files read per cold JVM |
| Game mode | Commander (`-f Commander`), standard Forge AI profiles, `-c 120` timeout, `-q`, sequential only |
| Profile isolation | Fresh temporary `APPDATA` and `LOCALAPPDATA` directories per run; deleted after each run |

### Deck fixtures (unchanged from M0.5.1)

| Fixture | Commander | SHA-256 |
|---|---|---|
| `Abzan Armor [TDC] [2025].dck` | Felothar the Steadfast | `03412144B6F363F83873AA012E3AC77E5ECEA84C45D944B497190362195B8903` |
| `Adaptive Enchantment [C18] [2018].dck` | Estrid, the Masked | `A7553F18CF544A6440D67CE8698D9283566463533B33F838A4CE8D5D60B1821B` |
| `Ahoy Mateys [LCC] [2023].dck` | Admiral Brass, Unsinkable | `A9F79C6AD83FEBB330DACFA3F7B9D839CB3403615E406365FB47F4FD486A6C98` |
| `Animated Army [BLC] [2024].dck` | Bello, the Bard of the Brambles | `5E7ED7F8587387D2765915BC5B490D660B8C49FE9D8BE83C2A744D29975F238F` |

Two-player pod order: Abzan Armor, Adaptive Enchantment. Four-player pod order: Abzan Armor, Adaptive Enchantment, Ahoy Mateys, Animated Army.

## 3. Methodology

### Workloads

1. **Cold fresh-JVM matrix (primary measurement):**
   - 2p: seeds `1001` through `1010`, one game per fresh JVM, `-n 1`.
   - 4p: seeds `2001` through `2010`, one game per fresh JVM, `-n 1`.
   - Runs executed sequentially with no overlapping games or other deliberate workloads.
   - Seeds `1001` and `2001` repeat the M0.5.1 baseline seeds for direct comparison.
2. **Multi-game single-JVM measurement (steady-state incremental cost opportunity):**
   - 2p: one fresh JVM, seed `9001`, `-n 5`.
   - 4p: one fresh JVM, seed `9002`, `-n 5`.
   - Games share the JVM's card database, loaded classes/JIT state, and one RNG stream seeded once at process start. These runs measure only the cost of reusing a JVM; they are not independent per-game seed samples and are not used for win-rate inference.
3. **JVM startup control:**
   - 10 runs of `java -Xmx4096m -Dio.netty.tryReflectionSetAccessible=true -Dfile.encoding=UTF-8 -version`.

### Timing definitions

- **total_wall_seconds:** Python `perf_counter` from just before process spawn to process exit.
- **first_output_seconds:** process launch to the first non-empty Forge output line (`Error handling registered!`); includes JVM launch/early Forge bootstrap. The `-version` control isolates bare JVM startup (mean 0.1084 s).
- **simulation_mode_seconds:** process launch to the `Simulation mode` line printed after `FModel.initialize(...)`; includes JVM startup + Forge initialization/card database and script loading, but not deck file loading.
- **forge_init_card_load_seconds:** `simulation_mode_seconds - first_output_seconds`; Forge initialization/card loading after the earliest bootstrap output.
- **deck_setup_seconds:** `Simulation mode` to the matchup/seed banner printed after deck files are loaded and players are constructed.
- **game_execution_ms:** the runner's own printed `Game Result ... ended in N ms` (its `StopWatch` spans game creation and actual simulation).
- **simulation_phase_seconds:** last `Game Result` timestamp minus `Simulation mode`; includes deck setup, game creation/execution, and result output.
- **shutdown_seconds:** total wall minus last `Game Result` timestamp (output flush/JVM exit).
- **peak_working_set_mb:** OS `GetProcessMemoryInfo` peak working set sampled every 0.1 s and read once more at exit.
- **CPU times:** OS `GetProcessTimes` user/kernel CPU seconds; average active cores = `cpu_total_seconds / total_wall_seconds`; `cpu_percent_one_core` is the same value × 100 (can exceed 100% because Forge's card loading uses a thread pool). Divide by 20 logical processors for percent of the whole machine.
- **Statistics:** mean, median, min, max, sample standard deviation (`n - 1`), and nearest-rank p90. These are descriptive statistics over the measured runs, not significance tests.

### Exact invocation pattern

From repository root:

```powershell
$env:JAVA_HOME = 'C:\Program Files\BellSoft\LibericaJDK-17'
python docs/benchmarks/m0.5.2/run_benchmark.py --mode all --out-dir docs/benchmarks/m0.5.2/raw
```

Per cold run the harness launches the equivalent of (run from `forge-gui` with isolated `APPDATA`/`LOCALAPPDATA`):

```powershell
java -Xmx4096m -Dio.netty.tryReflectionSetAccessible=true -Dfile.encoding=UTF-8 `
  -jar ..\forge-gui-desktop\target\forge-gui-desktop-2.0.17-SNAPSHOT-jar-with-dependencies.jar `
  sim -f Commander -d "Abzan Armor [TDC] [2025].dck" "Adaptive Enchantment [C18] [2018].dck" `
  -D res\quest\commanderprecons -s <seed> -c 120 -n 1 -q
```

## 4. Results

### 4.1 JVM startup control (`java -version`, n = 10)

| mean | median | min | max | stdev | p90 |
|---:|---:|---:|---:|---:|---:|
| 0.1084 s | 0.1085 s | 0.1050 s | 0.1111 s | 0.0018 s | 0.1104 s |

This measures launcher/JVM startup without Forge class loading or resource initialization.

### 4.2 Cold fresh-JVM runs (n = 10 per configuration, all completed, 0 timeouts)

#### Two-player Commander (seeds 1001–1010)

| Metric | Mean | Median | Min | Max | Stdev | p90 |
|---|---:|---:|---:|---:|---:|---:|
| Total wall (s) | 42.959 | 41.075 | 39.325 | 60.460 | 6.308 | 43.636 |
| First output / early boot (s) | 0.444 | 0.434 | 0.428 | 0.473 | 0.018 | 0.467 |
| Process launch to `Simulation mode` (s) | 34.275 | 34.743 | 30.722 | 35.718 | 1.498 | 35.539 |
| Forge init + card load (s) | 33.832 | 34.295 | 30.294 | 35.253 | 1.488 | 35.067 |
| Deck setup (s) | 0.043 | 0.043 | 0.038 | 0.047 | 0.002 | 0.045 |
| Runner game execution (ms) | 8,424.7 | 5,843.5 | 4,496.0 | 29,503.0 | 7,471.1 | 7,738.0 |
| Simulation phase (s) | 8.492 | 5.910 | 4.556 | 29.569 | 7.471 | 7.804 |
| Shutdown (s) | 0.192 | 0.193 | 0.109 | 0.295 | 0.050 | 0.218 |
| Peak working set (MB) | 867.4 | 873.4 | 818.3 | 916.6 | 36.2 | 908.4 |
| CPU user (s) | 61.324 | 55.610 | 46.938 | 111.219 | 18.612 | 69.766 |
| CPU kernel (s) | 40.016 | 39.047 | 37.281 | 47.406 | 2.855 | 41.000 |
| CPU total (s) | 101.339 | 95.368 | 84.859 | 158.625 | 21.310 | 110.062 |
| Average active cores | 2.345 | 2.318 | 2.130 | 2.624 | 0.152 | 2.577 |
| CPU % of one logical core | 234.5% | 231.9% | 213.0% | 262.4% | 15.2% | 257.7% |

Sum of 10 run wall times: 429.6 s. Measured sequential cold throughput: **83.80 games/hour**. Startup to `Simulation mode` was 79.8% of mean wall time; runner game execution was 19.6%.

#### Four-player Commander pod (seeds 2001–2010)

| Metric | Mean | Median | Min | Max | Stdev | p90 |
|---|---:|---:|---:|---:|---:|---:|
| Total wall (s) | 71.404 | 69.427 | 54.185 | 85.667 | 10.072 | 85.349 |
| First output / early boot (s) | 0.445 | 0.448 | 0.417 | 0.458 | 0.012 | 0.455 |
| Process launch to `Simulation mode` (s) | 34.491 | 35.270 | 28.959 | 36.123 | 2.195 | 35.892 |
| Forge init + card load (s) | 34.046 | 34.821 | 28.510 | 35.667 | 2.194 | 35.451 |
| Deck setup (s) | 0.061 | 0.060 | 0.057 | 0.071 | 0.005 | 0.066 |
| Runner game execution (ms) | 36,653.3 | 37,409.5 | 18,083.0 | 52,541.0 | 10,286.0 | 48,910.0 |
| Simulation phase (s) | 36.742 | 37.491 | 18.166 | 52.631 | 10.287 | 48.994 |
| Shutdown (s) | 0.171 | 0.171 | 0.123 | 0.232 | 0.033 | 0.198 |
| Peak working set (MB) | 893.7 | 886.6 | 830.1 | 991.0 | 47.6 | 941.5 |
| CPU user (s) | 115.509 | 117.508 | 90.328 | 137.547 | 13.063 | 125.000 |
| CPU kernel (s) | 48.231 | 48.375 | 42.938 | 52.625 | 3.212 | 52.422 |
| CPU total (s) | 163.741 | 166.625 | 133.656 | 186.922 | 14.627 | 174.781 |
| Average active cores | 2.312 | 2.354 | 2.048 | 2.554 | 0.180 | 2.505 |
| CPU % of one logical core | 231.2% | 235.4% | 204.8% | 255.4% | 18.0% | 250.5% |

Sum of 10 run wall times: 714.0 s. Measured sequential cold throughput: **50.42 games/hour**. Startup to `Simulation mode` was 48.3% of mean wall time; runner game execution was 51.3%.

#### Per-run observations (all 20 cold runs)

| Config | Seed | Exit | Wall s | Startup s | Game ms | Peak RSS MB | Turn | Winner |
|---|---:|---:|---:|---:|---:|---:|---:|---|
| 2p | 1001 | 0 | 40.835 | 34.782 | 5,878 | 899.6 | 8 | Ai(1) Abzan Armor |
| 2p | 1002 | 0 | 39.327 | 33.194 | 5,771 | 886.0 | 8 | Ai(1) Abzan Armor |
| 2p | 1003 | 0 | 39.836 | 35.069 | 4,496 | 837.9 | 7 | Ai(1) Abzan Armor |
| 2p | 1004 | 0 | 39.325 | 33.315 | 5,809 | 864.3 | 7 | Ai(1) Abzan Armor |
| 2p | 1005 | 0 | 42.704 | 34.703 | 7,738 | 908.4 | 8 | Ai(1) Abzan Armor |
| 2p | 1006 | 0 | 40.419 | 34.677 | 5,468 | 818.3 | 8 | Ai(1) Abzan Armor |
| 2p | 1007 | 0 | 41.732 | 35.035 | 6,444 | 827.6 | 9 | Ai(1) Abzan Armor |
| 2p | 1008 | 0 | 43.636 | 35.718 | 7,627 | 916.6 | 10 | Ai(1) Abzan Armor |
| 2p | 1009 | 0 | 41.314 | 35.539 | 5,513 | 832.6 | 7 | Ai(1) Abzan Armor |
| 2p | 1010 | 0 | 60.460 | 30.722 | 29,503 | 882.5 | 14 | Ai(1) Abzan Armor |
| 4p | 2001 | 0 | 80.012 | 35.851 | 43,916 | 888.0 | 23 | Ai(3) Ahoy Mateys |
| 4p | 2002 | 0 | 71.096 | 33.846 | 36,980 | 919.8 | 14 | Ai(4) Animated Army |
| 4p | 2003 | 0 | 73.869 | 35.479 | 38,098 | 866.4 | 17 | Ai(1) Abzan Armor |
| 4p | 2004 | 0 | 62.131 | 35.061 | 26,779 | 845.3 | 19 | Ai(3) Ahoy Mateys |
| 4p | 2005 | 0 | 66.941 | 35.892 | 30,781 | 885.1 | 20 | Ai(2) Adaptive Enchantment |
| 4p | 2006 | 0 | 85.667 | 32.912 | 52,541 | 902.1 | 25 | Ai(1) Abzan Armor |
| 4p | 2007 | 0 | 54.185 | 35.862 | 18,083 | 941.5 | 15 | Ai(4) Animated Army |
| 4p | 2008 | 0 | 67.034 | 28.959 | 37,839 | 867.8 | 19 | Ai(3) Ahoy Mateys |
| 4p | 2009 | 0 | 67.758 | 34.927 | 32,606 | 830.1 | 22 | Ai(1) Abzan Armor |
| 4p | 2010 | 0 | 85.349 | 36.123 | 48,910 | 991.0 | 21 | Ai(1) Abzan Armor |

Outcome labels above are recorded for reproducibility/sanity checks only (for example, seed 1001 reproduced the baseline winner and turn). They are not authoritative win-rate evidence.

#### 2p vs 4p differences

- **Wall time:** 4p mean is **1.66×** 2p mean (71.40 s vs 42.96 s); median is **1.69×** (69.43 s vs 41.07 s).
- **Game execution:** 4p mean is **4.35×** 2p mean (36.65 s vs 8.42 s); median is **6.40×** (37.41 s vs 5.84 s). The 2p mean is inflated by seed 1010 (29.50 s game), so median is the better typical-game comparison; small seed counts and different pod sizes make this descriptive only.
- **Startup:** nearly identical (mean 34.28 s 2p vs 34.49 s 4p, +0.6%); startup is a much larger fraction of 2p wall time (~80% vs ~48%).
- **Memory:** 4p peak RSS mean is ~26 MB (~3%) higher; both fit well under 1 GB in cold runs.
- **CPU:** both average ~2.3 active cores on this 20-logical-processor machine; 4p total CPU seconds are ~1.62× 2p because games run longer.
- **Variance:** 4p game execution ranges 18.1–52.5 s (stdev 10.3 s); 2p ranges 4.5–29.5 s (stdev 7.5 s). Single-seed baselines are not representative of the distribution.

### 4.3 Multi-game single-JVM runs (`-n 5`, fresh JVM per run)

| Metric | 2p (seed 9001) | 4p (seed 9002) |
|---|---:|---:|
| Total wall for 5 games (s) | 57.556 | 270.388 |
| Startup to `Simulation mode` (s) | 36.939 | 34.312 |
| Peak working set (MB) | 1,214.3 | 927.9 |
| Total CPU (s) / % of one core | 149.438 / 259.6% | 410.141 / 151.7% |
| Game wall intervals, games 1–5 (s) | 6.082, 2.748, 3.923, 2.950, 4.707 | 38.309, 90.386, 26.876, 53.148, 27.158 |
| Runner game ms, games 1–5 | 6,055; 2,746; 3,922; 2,949; 4,705 | 38,280; 90,385; 26,874; 53,147; 27,157 |
| Steady-state intervals (games 2–5) mean / median (s) | 3.582 / 3.4365 | 49.392 / 40.153 |
| Steady-state intervals (games 2–5) min–max (s) | 2.748–4.707 | 26.876–90.386 |
| Steady-state intervals stdev (s) | 0.909 | 29.977 |
| Steady-state throughput (games/hour, mean-based) | 1,005.03 | 72.89 |
| Steady-state throughput (games/hour, median-based) | 1,047.58 | 89.66 |
| Average wall per game in this 5-game run (s) | 11.51 | 54.08 |
| Savings vs 5 × cold mean wall | 57.56 s vs 214.8 s (−73.2%) | 270.39 s vs 357.0 s (−24.3%) |

Observations:

- In the 2p multi-game JVM, games 2–5 took 2.75–4.71 s versus a cold median game execution of 5.84 s (and cold median wall of 41.07 s). Resource reuse and warm JIT/cache remove almost all per-game startup; seed/game-length differences may also contribute because the multi runs use one shared RNG stream.
- The 4p multi-game run was highly variable: one game took 90.4 s (turn 21) while others took 26.9–53.1 s. The 5-game total still beat 5 × cold mean wall by ~24%, but the steady-state row has only 4 samples from one run and a large stdev; treat the 4p reuse percentage as low-confidence pilot evidence.
- The multi-game runs did not produce timeouts (max 90.4 s < 120 s limit) and completed all games. Their outcome labels are not independent samples and are not used for win-rate claims.

### 4.4 Comparison to M0.5.1 baseline

The M0.5.1 baseline reported in PR #3 used one run per configuration on the same machine and fixtures:

| Run | Baseline startup / game / wall | Benchmark startup / game / wall | Outcome comparison |
|---|---|---|---|
| 2p seed 1001 | 28.634 s / 5,958 ms / 34.809 s | 34.782 s / 5,878 ms / 40.835 s | Same winner (Ai(1) Abzan Armor) and turn (8) |
| 4p seed 2001 | 27.810 s / 41,889 ms / 69.902 s | 35.851 s / 43,916 ms / 80.012 s | Same winner (Ai(3) Ahoy Mateys) and turn (23) |

- Game execution for the repeated baseline seeds is close (2p −1.3%; 4p +4.8%) and lies within the benchmark distributions.
- Startup/card loading in this benchmark session is ~6.1 s (+21%) slower for the 2p seed and ~8.0 s (+29%) slower for the 4p seed than the single M0.5.1 sessions. The source code/resources are the same (`develop` docs-only commits after the baseline; clean rebuild), so this is attributed to uncontrolled machine/session state (background activity, OS/file-cache state) rather than a code change; the benchmark did not isolate or reset OS caches. This is why the report emphasizes repeated measurements and variance.
- The new 4p game-time distribution (median 37.4 s, range 18.1–52.5 s) shows why one baseline sample (41.9 s) should not be treated as a throughput estimate.

## 5. Throughput and batch-time projections

### Measured cold sequential throughput

| Configuration | Completed / wall sum | Games per hour | Seconds per game (inverse) |
|---|---:|---:|---:|
| 2p cold (10 fresh JVMs) | 10 / 429.588 s | **83.80** | 42.96 |
| 4p cold (10 fresh JVMs) | 10 / 714.042 s | **50.42** | 71.40 |

### Projected time for 100 / 500 / 1000 games (estimates, not measured)

Method: fresh-JVM columns = `N × cold mean/median wall`. Reused single-JVM columns = `(cold median startup to Simulation mode) + N × steady-state incremental interval` using either the mean or median of the 4 measured steady-state intervals. Savings percent compares against fresh-JVM cold mean wall.

| Config | Games | Fresh JVM, cold mean (h) | Fresh JVM, cold median (h) | Single reused JVM, steady mean (h) | Single reused JVM, steady median (h) | Projected savings vs cold mean |
|---|---:|---:|---:|---:|---:|---:|
| 2p | 100 | 1.193 | 1.141 | 0.109 | 0.105 | 90.9% / 91.2% |
| 2p | 500 | 5.966 | 5.705 | 0.507 | 0.487 | 91.5% / 91.8% |
| 2p | 1000 | 11.933 | 11.410 | 1.005 | 0.964 | 91.6% / 91.9% |
| 4p | 100 | 1.983 | 1.929 | 1.382 | 1.125 | 30.3% / 43.3% |
| 4p | 500 | 9.917 | 9.643 | 6.870 | 5.587 | 30.7% / 43.7% |
| 4p | 1000 | 19.834 | 19.285 | 13.730 | 11.163 | 30.8% / 43.7% |

Caveats for every number in the table above:

- These are **arithmetic projections from pilot measurements**, not executed 100/500/1000-game batches. They assume linear scaling, one sequential process, no failures/timeouts/restarts, steady machine state, and constant game-duration distribution.
- The reused-JVM columns depend on only **4 steady-state intervals per config from one run**; the 4p mean is strongly affected by the 90.4 s game (mean 49.39 s vs median 40.15 s). Show both, prefer cautious planning around the higher estimate.
- Real batch runs add result persistence, logging, process supervision, and (if implemented) worker orchestration overhead not present in either projection.
- Running multiple workers in parallel was not tested; total CPU/active cores and memory per worker need M0.5.3 measurements before assuming wall-time scaling.

## 6. Interpretation: cold start vs steady state and reuse opportunity

1. **Cold per-game cost is dominated by initialization for short games.** Each fresh JVM pays ~34–35 s to reach `Simulation mode`, during which Forge loads 34,491 card files and 865 token files, initializes card definitions/scripts, and uses multiple threads (average ~2.3 active cores, ~0.87–0.89 GB peak working set). For 2p cold runs this is ~80% of mean wall time; for 4p it is ~48%.
2. **Persistent workers/JVM reuse avoid repeating initialization per game.** Measured 5-game single-JVM runs show that after the one startup cost, marginal game intervals are ~3.4–3.6 s (2p, 4 games) and ~40–49 s (4p, 4 games), compared with fresh-JVM per-game wall of ~43 s (2p) and ~71 s (4p). The projected 100–1000 game savings reflect this: large for 2p because startup dominates, meaningful but smaller/less certain for 4p because game execution dominates and varies more by seed.
3. **Memory/lifecycle trade-offs.** Reusing a JVM retains a warm heap and loaded card database for the worker lifetime; observed peak working set was up to ~1.21 GB for the 2p 5-game run and ~0.93 GB for the 4p 5-game run, versus ~0.87–0.89 GB averaged across cold single-game runs. A persistent worker therefore trades memory residency and implementation complexity (job protocol, per-game reseeding, timeout/cancellation, failure isolation, restart policy) for avoided startup/card-load cost per game. Multi-worker memory scaling was not measured.
4. **What this does not establish.** These are sequential single-process results. No persistent worker, batch orchestrator, parallel workers, Flat Monte Carlo comparison, or structured result persistence was implemented. The multi-game runs also share one RNG stream and match object; a real worker must seed per job and prove clean reset/isolation (M0.5.3).
5. **Deployment implication (provisional).** Local-first sequential execution is practical for small batches: a 10-game 4p cold batch projects to ~12 minutes (`10 × 71.4 s`), and 100 4p games to roughly 1.1–2.0 hours sequential depending on whether and which reuse/statistic is assumed. For frequent/large 4p batches, process-isolated persistent workers are worth prototyping because reuse saves ~30–44% of projected wall time and more for 2p. These local measurements do not by themselves justify moving to hosted execution; they argue for a local persistent-worker proof next (M0.5.3), with concurrency and memory scaling measured before choosing deployment architecture.

## 7. Limitations and safeguards

- **Single machine, single session, Balanced power plan:** OS background activity, file-cache state, and thermal/clock variation were not controlled beyond keeping the power plan fixed and running games sequentially. Cold 2p runs were executed before cold 4p runs, then multi-game runs, in fixed order; time drift cannot be excluded. Variance is reported explicitly rather than hidden with averages.
- **Sample size:** 10 cold runs per config is adequate for descriptive distribution/variance, but not a high-confidence tail estimate; 1 multi-game run per config yields only 4 steady-state intervals, and 4p results are especially noisy.
- **Win rates not authoritative:** all 30 games completed with exit 0 and no timeout markers, but the Stage A result-classification fix (PR #6) is unmerged. Outcome strings are retained only as sanity evidence. Deck/seed matchups are not balanced across seats or commanders.
- **Metrics scope:** process CPU times and peak working set are OS-level samples, not hardware performance counters; heap/GC internals were not instrumented (JVM args kept identical to baseline). Peak RSS includes JVM/native/metaspace/code cache, not just Java heap.
- **Resource set:** standard Forge `res` tree was used unchanged; no resource minimization/removal was attempted.
- **Safeguards:** no application code, build configuration, dependencies, AI/rules/cards/decks, or parallel execution changes were made on this branch. No paid services were used. The benchmark harness is documentation/support tooling under `docs/benchmarks/m0.5.2/`; product code remains untouched. Stage A fix remains in separate PR #6 and is not merged here.

## 8. Reproduction artifacts

All files are under `docs/benchmarks/m0.5.2/`:

- `run_benchmark.py` — reproducible sequential harness (timestamps, process metrics, raw CSV/JSON, summary generation; supports resume/summarize).
- `REPORT.md` — this report.
- `raw/raw_runs.json` — full machine-readable metadata, per-run metrics, per-game details, parsed events/timestamps, and JVM control runs.
- `raw/raw_runs.csv` — one row per process run (cold and multi-game).
- `raw/raw_games.csv` — one row per completed game (runner game ms, wall interval, turn, winner, outcome lines).
- `raw/jvm_control.csv` — 10 JVM `-version` startup control timings.
- `raw/summary.json` — machine-readable descriptive statistics, measured throughput, and projections.
- `raw/logs/*.log` — sanitized stdout logs for all 20 cold runs and both multi-game runs (relative paths sanitized; no local profile data).

Raw metadata records `git_commit: fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`, built jar bytes/SHA-256, deck SHA-256 hashes, JVM args, CPU/RAM/platform, power plan, seed lists, and timeout (`120`). The metadata's `git_worktree_status` at run time showed only the untracked `docs/benchmarks/` data/harness; no product source was modified.
