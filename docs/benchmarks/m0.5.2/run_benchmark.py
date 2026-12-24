#!/usr/bin/env python3
"""Reproducible M0.5.2 headless Commander benchmark runner.

Measures cold fresh-JVM runs (one game per process) and optional multi-game
single-JVM runs using the existing Forge `sim` launcher. No product code is
imported or changed. On Windows, peak working set and CPU times are sampled
from the child process handle through psapi/kernel32; on other platforms those
fields are recorded as null.

Example from the repository root:
  python docs/benchmarks/m0.5.2/run_benchmark.py --mode all --out-dir docs/benchmarks/m0.5.2/raw
"""

import argparse
import csv
import ctypes
import hashlib
import json
import math
import os
import platform
import re
import shutil
import statistics
import subprocess
import sys
import tempfile
import threading
import time
from datetime import datetime, timezone
from pathlib import Path

JVM_ARGS = [
    "-Xmx4096m",
    "-Dio.netty.tryReflectionSetAccessible=true",
    "-Dfile.encoding=UTF-8",
]

DECK_2P = [
    "Abzan Armor [TDC] [2025].dck",
    "Adaptive Enchantment [C18] [2018].dck",
]
DECK_4P = DECK_2P + [
    "Ahoy Mateys [LCC] [2023].dck",
    "Animated Army [BLC] [2024].dck",
]
CONFIGS = {"2p": DECK_2P, "4p": DECK_4P}

GAME_RESULT_MS_RE = re.compile(r"Game Result: Game (\d+) ended in (\d+) ms\.")
GAME_RESULT_WINNER_RE = re.compile(r"Game Result: Game (\d+) ended in \d+ ms\. (.*) has won!")
GAME_RESULT_TOOK_RE = re.compile(r"Game Result: Game (\d+) ended in .*?Took (\d+) ms\.")
TURN_RE = re.compile(r"Game Outcome: Turn (\d+)")


if sys.platform == "win32":
    from ctypes import wintypes

    class PROCESS_MEMORY_COUNTERS(ctypes.Structure):
        _fields_ = [
            ("cb", wintypes.DWORD),
            ("PageFaultCount", wintypes.DWORD),
            ("PeakWorkingSetSize", ctypes.c_size_t),
            ("WorkingSetSize", ctypes.c_size_t),
            ("QuotaPeakPagedPoolUsage", ctypes.c_size_t),
            ("QuotaPagedPoolUsage", ctypes.c_size_t),
            ("QuotaPeakNonPagedPoolUsage", ctypes.c_size_t),
            ("QuotaNonPagedPoolUsage", ctypes.c_size_t),
            ("PagefileUsage", ctypes.c_size_t),
            ("PeakPagefileUsage", ctypes.c_size_t),
        ]

    class FILETIME(ctypes.Structure):
        _fields_ = [
            ("dwLowDateTime", wintypes.DWORD),
            ("dwHighDateTime", wintypes.DWORD),
        ]

    class MEMORYSTATUSEX(ctypes.Structure):
        _fields_ = [
            ("dwLength", wintypes.DWORD),
            ("dwMemoryLoad", wintypes.DWORD),
            ("ullTotalPhys", ctypes.c_ulonglong),
            ("ullAvailPhys", ctypes.c_ulonglong),
            ("ullTotalPageFile", ctypes.c_ulonglong),
            ("ullAvailPageFile", ctypes.c_ulonglong),
            ("ullTotalVirtual", ctypes.c_ulonglong),
            ("ullAvailVirtual", ctypes.c_ulonglong),
            ("ullAvailExtendedVirtual", ctypes.c_ulonglong),
        ]

    _psapi = ctypes.WinDLL("psapi", use_last_error=True)
    _psapi.GetProcessMemoryInfo.argtypes = [
        wintypes.HANDLE,
        ctypes.POINTER(PROCESS_MEMORY_COUNTERS),
        wintypes.DWORD,
    ]
    _psapi.GetProcessMemoryInfo.restype = wintypes.BOOL

    _kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)
    _kernel32.GetProcessTimes.argtypes = [
        wintypes.HANDLE,
        ctypes.POINTER(FILETIME),
        ctypes.POINTER(FILETIME),
        ctypes.POINTER(FILETIME),
        ctypes.POINTER(FILETIME),
    ]
    _kernel32.GetProcessTimes.restype = wintypes.BOOL
    _kernel32.GlobalMemoryStatusEx.argtypes = [ctypes.POINTER(MEMORYSTATUSEX)]
    _kernel32.GlobalMemoryStatusEx.restype = wintypes.BOOL


def utc_now():
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


def sanitize_text(text, replacement_pairs):
    for old, new in replacement_pairs:
        if old:
            text = text.replace(old, new)
    return text


def sanitize_argv(argv, replacement_pairs):
    return [sanitize_text(part, replacement_pairs) for part in argv]


def sha256_file(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest().upper()


def parse_seed_list(spec):
    seeds = []
    for part in spec.split(","):
        part = part.strip()
        if not part:
            continue
        if "-" in part:
            start, end = part.split("-", 1)
            seeds.extend(range(int(start), int(end) + 1))
        else:
            seeds.append(int(part))
    return seeds


def run_command(args, cwd=None):
    completed = subprocess.run(
        args, cwd=cwd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        text=True, encoding="utf-8", errors="replace", check=False,
    )
    return completed.returncode, completed.stdout.strip()


def sample_process(proc):
    """Return (peak_working_set_bytes, kernel_seconds, user_seconds) or None."""
    if sys.platform != "win32":
        return None
    handle = proc._handle
    counters = PROCESS_MEMORY_COUNTERS()
    counters.cb = ctypes.sizeof(PROCESS_MEMORY_COUNTERS)
    if not _psapi.GetProcessMemoryInfo(handle, ctypes.byref(counters), counters.cb):
        return None
    times = [FILETIME() for _ in range(4)]
    if not _kernel32.GetProcessTimes(handle, *[ctypes.byref(t) for t in times]):
        return None

    def filetime_seconds(ft):
        ticks = (ft.dwHighDateTime << 32) | ft.dwLowDateTime
        return ticks / 10_000_000.0

    return (
        int(counters.PeakWorkingSetSize),
        filetime_seconds(times[2]),
        filetime_seconds(times[3]),
    )


def machine_metadata(jar_path, precons_dir, repo_root):
    jar_abs = jar_path.resolve()
    meta = {
        "schema": "goldforge-m052-benchmark-v1",
        "generated_utc": utc_now(),
        "platform": platform.platform(),
        "python": platform.python_version(),
        "java_args": list(JVM_ARGS),
        "jar_path_repo_relative": str(jar_abs.relative_to(repo_root)) if jar_abs.is_relative_to(repo_root) else jar_abs.name,
        "jar_bytes": jar_abs.stat().st_size if jar_abs.exists() else None,
        "jar_sha256": sha256_file(jar_abs) if jar_abs.exists() else None,
    }
    code, out = run_command(["git", "rev-parse", "HEAD"], cwd=repo_root)
    meta["git_commit"] = out if code == 0 else None
    code, out = run_command(["git", "status", "--porcelain"], cwd=repo_root)
    meta["git_worktree_status"] = out if code == 0 else None
    if sys.platform == "win32":
        status = MEMORYSTATUSEX()
        status.dwLength = ctypes.sizeof(MEMORYSTATUSEX)
        if _kernel32.GlobalMemoryStatusEx(ctypes.byref(status)):
            meta["total_physical_memory_bytes"] = int(status.ullTotalPhys)
        meta["logical_processors"] = os.cpu_count()
        code, out = run_command(["powercfg", "/getactivescheme"])
        meta["power_plan"] = out if code == 0 else None
        code, out = run_command([
            "powershell", "-NoProfile", "-Command",
            "Get-CimInstance Win32_Processor | Select-Object -First 1 "
            "Name,NumberOfCores,NumberOfLogicalProcessors,MaxClockSpeed | ConvertTo-Json -Compress",
        ])
        meta["cpu"] = out if code == 0 else None
    deck_hashes = {}
    for config, decks in CONFIGS.items():
        deck_hashes[config] = []
        for deck in decks:
            path = precons_dir / deck
            deck_hashes[config].append({
                "file": deck,
                "bytes": path.stat().st_size if path.exists() else None,
                "sha256": sha256_file(path) if path.exists() else None,
            })
    meta["decks"] = deck_hashes
    return meta


def run_simulator(java_exe, jar_path, precons_dir, cwd, config, seed, n_games,
                  timeout_seconds, run_id, log_path, replacement_pairs):
    decks = CONFIGS[config]
    command = [str(java_exe)] + list(JVM_ARGS) + [
        "-jar", str(jar_path), "sim", "-f", "Commander",
        "-d", *decks, "-D", str(precons_dir),
        "-s", str(seed), "-c", str(timeout_seconds), "-n", str(n_games), "-q",
    ]
    profile = Path(tempfile.mkdtemp(prefix="gf-m052-profile-"))
    appdata = profile / "appdata"
    localappdata = profile / "localappdata"
    appdata.mkdir()
    localappdata.mkdir()
    env = os.environ.copy()
    env["APPDATA"] = str(appdata)
    env["LOCALAPPDATA"] = str(localappdata)

    events = []
    start = time.perf_counter()
    started_utc = utc_now()
    with open(log_path, "w", encoding="utf-8", newline="\n") as log_handle:
        proc = subprocess.Popen(
            command,
            cwd=str(cwd),
            env=env,
            stdin=subprocess.DEVNULL,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            encoding="utf-8",
            errors="replace",
            bufsize=1,
        )

        def reader():
            assert proc.stdout is not None
            for line in proc.stdout:
                t = time.perf_counter() - start
                text = sanitize_text(line.rstrip("\r\n"), replacement_pairs)
                events.append((t, text))
                log_handle.write(text + "\n")
                log_handle.flush()

        thread = threading.Thread(target=reader, name="sim-stdout", daemon=True)
        thread.start()

        peak_rss = 0
        cpu_kernel = 0.0
        cpu_user = 0.0
        while True:
            sample = sample_process(proc)
            if sample is not None:
                rss, kernel, user = sample
                peak_rss = max(peak_rss, rss)
                cpu_kernel = max(cpu_kernel, kernel)
                cpu_user = max(cpu_user, user)
            if proc.poll() is not None:
                sample = sample_process(proc)
                if sample is not None:
                    rss, kernel, user = sample
                    peak_rss = max(peak_rss, rss)
                    cpu_kernel = max(cpu_kernel, kernel)
                    cpu_user = max(cpu_user, user)
                break
            time.sleep(0.1)

        exit_code = proc.wait()
        total_wall = time.perf_counter() - start
        thread.join(timeout=10)

    shutil.rmtree(profile, ignore_errors=True)

    def first_time(predicate):
        for t, line in events:
            if predicate(line):
                return t
        return None

    sim_mode_idx = next((i for i, (_, line) in enumerate(events) if line.strip() == "Simulation mode"), None)
    sim_mode_t = events[sim_mode_idx][0] if sim_mode_idx is not None else None
    banner_idx = None
    banner_t = None
    if sim_mode_idx is not None:
        for i in range(sim_mode_idx + 1, len(events)):
            if " vs " in events[i][1] and " of Commander seed " in events[i][1]:
                banner_idx = i
                banner_t = events[i][0]
                break
    first_output_t = next((t for t, line in events if line.strip()), None)
    read_cards_times = [t for t, line in events if line.startswith("Read cards:")]
    read_cards_main_t = read_cards_times[0] if len(read_cards_times) > 0 else None
    read_cards_tokens_t = read_cards_times[1] if len(read_cards_times) > 1 else None

    result_indices = [i for i, (_, line) in enumerate(events) if "Game Result:" in line]
    games = []
    prev_boundary_t = banner_t if banner_t is not None else sim_mode_t
    prev_result_idx = banner_idx if banner_idx is not None else sim_mode_idx
    for game_number, idx in enumerate(result_indices, start=1):
        result_t, result_line = events[idx]
        segment = events[(prev_result_idx + 1 if prev_result_idx is not None else 0):idx + 1]
        m_ms = GAME_RESULT_MS_RE.search(result_line)
        m_took = GAME_RESULT_TOOK_RE.search(result_line)
        m_win = GAME_RESULT_WINNER_RE.search(result_line)
        runner_game_ms = None
        if m_ms:
            runner_game_ms = int(m_ms.group(2))
        elif m_took:
            runner_game_ms = int(m_took.group(2))
        turn = None
        outcome_lines = []
        match_result = None
        timeout = False
        for _, line in segment:
            turn_match = TURN_RE.search(line)
            if turn_match:
                turn = int(turn_match.group(1))
            if line.startswith("Game Outcome:"):
                outcome_lines.append(line)
            if "Match Result:" in line:
                match_result = line
            if "Stopping slow match" in line:
                timeout = True
        games.append({
            "game_index": game_number,
            "result_seconds": round(result_t, 3),
            "wall_interval_seconds": round(result_t - prev_boundary_t, 3) if prev_boundary_t is not None else None,
            "runner_game_ms": runner_game_ms,
            "winner": m_win.group(2) if m_win else None,
            "turn": turn,
            "timeout": timeout,
            "game_result_line": result_line,
            "match_result_line": match_result,
            "outcome_lines": outcome_lines,
        })
        prev_boundary_t = result_t
        prev_result_idx = idx

    last_result_t = events[result_indices[-1]][0] if result_indices else None
    startup_to_sim = sim_mode_t
    forge_init = (sim_mode_t - first_output_t) if sim_mode_t is not None and first_output_t is not None else None
    deck_setup = (banner_t - sim_mode_t) if banner_t is not None and sim_mode_t is not None else None
    shutdown = (total_wall - last_result_t) if last_result_t is not None else None
    cpu_total = cpu_kernel + cpu_user if sys.platform == "win32" else None
    record = {
        "run_id": run_id,
        "mode": "cold" if n_games == 1 else "multi",
        "config": config,
        "players": len(decks),
        "seed": seed,
        "n_games": n_games,
        "started_utc": started_utc,
        "command": sanitize_argv(command, replacement_pairs),
        "exit_code": exit_code,
        "total_wall_seconds": round(total_wall, 3),
        "first_output_seconds": round(first_output_t, 3) if first_output_t is not None else None,
        "read_cards_main_seconds": round(read_cards_main_t, 3) if read_cards_main_t is not None else None,
        "read_cards_tokens_seconds": round(read_cards_tokens_t, 3) if read_cards_tokens_t is not None else None,
        "simulation_mode_seconds": round(startup_to_sim, 3) if startup_to_sim is not None else None,
        "banner_seconds": round(banner_t, 3) if banner_t is not None else None,
        "forge_init_card_load_seconds": round(forge_init, 3) if forge_init is not None else None,
        "deck_setup_seconds": round(deck_setup, 3) if deck_setup is not None else None,
        "simulation_phase_seconds": round(last_result_t - sim_mode_t, 3) if last_result_t is not None and sim_mode_t is not None else None,
        "shutdown_seconds": round(shutdown, 3) if shutdown is not None else None,
        "peak_working_set_bytes": peak_rss if peak_rss else None,
        "peak_working_set_mb": round(peak_rss / (1024 * 1024), 1) if peak_rss else None,
        "cpu_user_seconds": round(cpu_user, 3) if sys.platform == "win32" else None,
        "cpu_kernel_seconds": round(cpu_kernel, 3) if sys.platform == "win32" else None,
        "cpu_total_seconds": round(cpu_total, 3) if cpu_total is not None else None,
        "cpu_percent_one_core": round(cpu_total / total_wall * 100.0, 1) if cpu_total is not None and total_wall > 0 else None,
        "games": games,
        "completed_games": sum(1 for g in games if not g["timeout"] and g["runner_game_ms"] is not None) if exit_code == 0 else 0,
        "timeout_games": sum(1 for g in games if g["timeout"]),
        "raw_log_file": str(log_path),
        "events": [{"t": round(t, 3), "line": line} for t, line in events],
    }
    return record


def run_jvm_control(java_exe, count, replacement_pairs):
    records = []
    for index in range(1, count + 1):
        command = [str(java_exe)] + list(JVM_ARGS) + ["-version"]
        start = time.perf_counter()
        completed = subprocess.run(
            command, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
            text=True, encoding="utf-8", errors="replace", check=False,
        )
        wall = time.perf_counter() - start
        records.append({
            "control_index": index,
            "command": sanitize_argv(command, replacement_pairs),
            "exit_code": completed.returncode,
            "wall_seconds": round(wall, 4),
            "output": completed.stdout.strip(),
        })
    return records


def describe(values):
    clean = [float(v) for v in values if v is not None]
    if not clean:
        return {"n": 0}
    ordered = sorted(clean)
    p90_index = max(0, min(len(ordered) - 1, math.ceil(0.9 * len(ordered)) - 1))
    result = {
        "n": len(clean),
        "min": round(ordered[0], 4),
        "max": round(ordered[-1], 4),
        "mean": round(statistics.fmean(clean), 4),
        "median": round(statistics.median(clean), 4),
        "stdev_sample": round(statistics.stdev(clean), 4) if len(clean) > 1 else None,
        "p90": round(ordered[p90_index], 4),
    }
    return result


def summarize(metadata, runs, jvm_control):
    cold = [r for r in runs if r["mode"] == "cold"]
    multi = [r for r in runs if r["mode"] == "multi"]
    summary = {
        "schema": "goldforge-m052-summary-v1",
        "generated_utc": utc_now(),
        "metadata": metadata,
        "jvm_startup_control_seconds": describe([r["wall_seconds"] for r in jvm_control]),
        "cold": {},
        "multi_game_single_jvm": {},
    }
    for config in CONFIGS:
        group = [r for r in cold if r["config"] == config]
        completed = [
            r for r in group
            if r["exit_code"] == 0 and r["completed_games"] == 1 and r["timeout_games"] == 0
        ]
        total_measured_wall = sum(r["total_wall_seconds"] for r in group)
        total_completed = sum(r["completed_games"] for r in group)
        entry = {
            "runs": len(group),
            "completed_games": total_completed,
            "timeouts": sum(r["timeout_games"] for r in group),
            "nonzero_or_failed": sum(1 for r in group if r["exit_code"] != 0 or r["completed_games"] != r["n_games"]),
            "wall_seconds_sum": round(total_measured_wall, 3),
            "sequential_throughput_games_per_hour": round(total_completed / total_measured_wall * 3600.0, 2) if total_measured_wall > 0 else None,
            "metrics": {},
            "seeds": [r["seed"] for r in group],
            "winners": [g["winner"] for r in completed for g in r["games"]],
            "turns": [g["turn"] for r in completed for g in r["games"]],
        }
        metric_sources = {
            "total_wall_seconds": lambda r: r["total_wall_seconds"],
            "first_output_seconds": lambda r: r["first_output_seconds"],
            "simulation_mode_seconds": lambda r: r["simulation_mode_seconds"],
            "forge_init_card_load_seconds": lambda r: r["forge_init_card_load_seconds"],
            "deck_setup_seconds": lambda r: r["deck_setup_seconds"],
            "simulation_phase_seconds": lambda r: r["simulation_phase_seconds"],
            "shutdown_seconds": lambda r: r["shutdown_seconds"],
            "peak_working_set_mb": lambda r: r["peak_working_set_mb"],
            "cpu_user_seconds": lambda r: r["cpu_user_seconds"],
            "cpu_kernel_seconds": lambda r: r["cpu_kernel_seconds"],
            "cpu_total_seconds": lambda r: r["cpu_total_seconds"],
            "cpu_percent_one_core": lambda r: r["cpu_percent_one_core"],
            "active_cores_average": lambda r: (r["cpu_total_seconds"] / r["total_wall_seconds"]) if r["cpu_total_seconds"] is not None and r["total_wall_seconds"] else None,
            "game_execution_ms": lambda r: r["games"][0]["runner_game_ms"] if r["games"] else None,
            "game_wall_interval_seconds": lambda r: r["games"][0]["wall_interval_seconds"] if r["games"] else None,
        }
        for name, getter in metric_sources.items():
            entry["metrics"][name] = describe([getter(r) for r in completed])
        summary["cold"][config] = entry

        mgroup = [r for r in multi if r["config"] == config]
        mgames = [g for r in mgroup for g in r["games"]]
        steady_games = [g for r in mgroup for g in r["games"] if g["game_index"] >= 2]
        all_intervals = [g["wall_interval_seconds"] for g in mgames]
        steady_intervals = [g["wall_interval_seconds"] for g in steady_games]
        steady_runner = [g["runner_game_ms"] for g in steady_games]
        steady_intervals_stats = describe(steady_intervals)
        mentry = {
            "runs": len(mgroup),
            "games_per_run": [r["n_games"] for r in mgroup],
            "seeds": [r["seed"] for r in mgroup],
            "completed_games": sum(r["completed_games"] for r in mgroup),
            "timeouts": sum(r["timeout_games"] for r in mgroup),
            "total_wall_seconds": describe([r["total_wall_seconds"] for r in mgroup]),
            "simulation_mode_seconds": describe([r["simulation_mode_seconds"] for r in mgroup]),
            "forge_init_card_load_seconds": describe([r["forge_init_card_load_seconds"] for r in mgroup]),
            "peak_working_set_mb": describe([r["peak_working_set_mb"] for r in mgroup]),
            "cpu_total_seconds": describe([r["cpu_total_seconds"] for r in mgroup]),
            "cpu_percent_one_core": describe([r["cpu_percent_one_core"] for r in mgroup]),
            "all_game_wall_intervals_seconds": describe(all_intervals),
            "steady_state_game_wall_intervals_seconds": steady_intervals_stats,
            "steady_state_throughput_games_per_hour_mean": round(3600.0 / steady_intervals_stats["mean"], 2) if steady_intervals_stats.get("mean") else None,
            "steady_state_throughput_games_per_hour_median": round(3600.0 / steady_intervals_stats["median"], 2) if steady_intervals_stats.get("median") else None,
            "all_runner_game_ms": describe([g["runner_game_ms"] for g in mgames]),
            "steady_state_runner_game_ms": describe(steady_runner),
            "games": [
                {
                    "config": r["config"], "seed": r["seed"], "game_index": g["game_index"],
                    "winner": g["winner"], "turn": g["turn"], "runner_game_ms": g["runner_game_ms"],
                    "wall_interval_seconds": g["wall_interval_seconds"], "timeout": g["timeout"],
                }
                for r in mgroup for g in r["games"]
            ],
        }
        summary["multi_game_single_jvm"][config] = mentry

    projections = {}
    for config in CONFIGS:
        cold_entry = summary["cold"][config]
        multi_entry = summary["multi_game_single_jvm"][config]
        cold_wall_mean = cold_entry["metrics"]["total_wall_seconds"].get("mean")
        cold_wall_median = cold_entry["metrics"]["total_wall_seconds"].get("median")
        startup_median = cold_entry["metrics"]["simulation_mode_seconds"].get("median")
        steady_mean = multi_entry["steady_state_game_wall_intervals_seconds"].get("mean")
        steady_median = multi_entry["steady_state_game_wall_intervals_seconds"].get("median")
        cold_est = {}
        steady_est = {}
        for n in (100, 500, 1000):
            cold_mean_hours = None
            cold_median_hours = None
            if cold_wall_mean is not None:
                cold_mean_hours = n * cold_wall_mean / 3600.0
                cold_median_hours = n * cold_wall_median / 3600.0 if cold_wall_median is not None else None
                cold_est[str(n)] = {
                    "hours_using_cold_mean_wall": round(cold_mean_hours, 3),
                    "hours_using_cold_median_wall": round(cold_median_hours, 3) if cold_median_hours is not None else None,
                }
            if startup_median is not None and steady_mean is not None:
                steady_mean_hours = (startup_median + n * steady_mean) / 3600.0
                steady_median_hours = (startup_median + n * steady_median) / 3600.0 if steady_median is not None else None
                entry = {
                    "hours_using_steady_mean": round(steady_mean_hours, 3),
                    "hours_using_steady_median": round(steady_median_hours, 3) if steady_median_hours is not None else None,
                    "cold_startup_median_seconds": startup_median,
                    "steady_mean_seconds": steady_mean,
                    "steady_median_seconds": steady_median,
                }
                if cold_mean_hours is not None:
                    entry["savings_hours_vs_cold_mean_using_steady_mean"] = round(cold_mean_hours - steady_mean_hours, 3)
                    entry["savings_percent_vs_cold_mean_using_steady_mean"] = round((cold_mean_hours - steady_mean_hours) / cold_mean_hours * 100.0, 1) if cold_mean_hours > 0 else None
                if cold_mean_hours is not None and steady_median_hours is not None:
                    entry["savings_hours_vs_cold_mean_using_steady_median"] = round(cold_mean_hours - steady_median_hours, 3)
                    entry["savings_percent_vs_cold_mean_using_steady_median"] = round((cold_mean_hours - steady_median_hours) / cold_mean_hours * 100.0, 1) if cold_mean_hours > 0 else None
                steady_est[str(n)] = entry
        projections[config] = {"fresh_jvm_per_game": cold_est, "single_jvm_reused": steady_est}
    summary["projections"] = projections
    return summary


def write_outputs(out_dir, metadata, runs, jvm_control, summary):
    out_dir.mkdir(parents=True, exist_ok=True)
    document = {
        "metadata": metadata,
        "runs": runs,
        "jvm_control": jvm_control,
    }
    (out_dir / "raw_runs.json").write_text(json.dumps(document, indent=2), encoding="utf-8")
    (out_dir / "summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")

    process_fields = [
        "run_id", "mode", "config", "players", "seed", "n_games", "exit_code",
        "total_wall_seconds", "first_output_seconds", "read_cards_main_seconds",
        "read_cards_tokens_seconds", "simulation_mode_seconds", "banner_seconds",
        "forge_init_card_load_seconds", "deck_setup_seconds", "simulation_phase_seconds",
        "shutdown_seconds", "peak_working_set_mb", "cpu_user_seconds", "cpu_kernel_seconds",
        "cpu_total_seconds", "cpu_percent_one_core", "completed_games", "timeout_games",
        "raw_log_file",
    ]
    with open(out_dir / "raw_runs.csv", "w", encoding="utf-8", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=process_fields, lineterminator="\n")
        writer.writeheader()
        for run in runs:
            writer.writerow({field: run.get(field) for field in process_fields})

    game_fields = [
        "run_id", "mode", "config", "players", "seed", "n_games", "game_index",
        "winner", "turn", "runner_game_ms", "wall_interval_seconds", "result_seconds",
        "timeout", "match_result_line", "outcome_lines", "raw_log_file",
    ]
    with open(out_dir / "raw_games.csv", "w", encoding="utf-8", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=game_fields, lineterminator="\n")
        writer.writeheader()
        for run in runs:
            for game in run["games"]:
                writer.writerow({
                    "run_id": run["run_id"],
                    "mode": run["mode"],
                    "config": run["config"],
                    "players": run["players"],
                    "seed": run["seed"],
                    "n_games": run["n_games"],
                    "game_index": game["game_index"],
                    "winner": game["winner"],
                    "turn": game["turn"],
                    "runner_game_ms": game["runner_game_ms"],
                    "wall_interval_seconds": game["wall_interval_seconds"],
                    "result_seconds": game["result_seconds"],
                    "timeout": game["timeout"],
                    "match_result_line": game["match_result_line"],
                    "outcome_lines": " | ".join(game["outcome_lines"]),
                    "raw_log_file": run["raw_log_file"],
                })

    with open(out_dir / "jvm_control.csv", "w", encoding="utf-8", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=["control_index", "exit_code", "wall_seconds"], lineterminator="\n")
        writer.writeheader()
        for item in jvm_control:
            writer.writerow({key: item[key] for key in ("control_index", "exit_code", "wall_seconds")})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mode", choices=["cold", "multi", "control", "all", "summarize"], default="all")
    parser.add_argument("--repo-root", type=Path, default=Path(__file__).resolve().parents[3])
    parser.add_argument("--jar", type=Path, default=None)
    parser.add_argument("--precons-dir", type=Path, default=None)
    parser.add_argument("--java", default=None)
    parser.add_argument("--out-dir", type=Path, default=Path(__file__).resolve().parent / "raw")
    parser.add_argument("--cold-seeds-2p", default="1001-1010")
    parser.add_argument("--cold-seeds-4p", default="2001-2010")
    parser.add_argument("--multi-games", type=int, default=5)
    parser.add_argument("--multi-seed-2p", type=int, default=9001)
    parser.add_argument("--multi-seed-4p", type=int, default=9002)
    parser.add_argument("--timeout-seconds", type=int, default=120)
    parser.add_argument("--control-runs", type=int, default=10)
    args = parser.parse_args()

    repo_root = args.repo_root.resolve()
    jar_path = (args.jar or (repo_root / "forge-gui-desktop" / "target" / "forge-gui-desktop-2.0.17-SNAPSHOT-jar-with-dependencies.jar")).resolve()
    precons_dir = (args.precons_dir or (repo_root / "forge-gui" / "res" / "quest" / "commanderprecons")).resolve()
    cwd = repo_root / "forge-gui"
    java_exe = Path(args.java) if args.java else Path(os.environ.get("JAVA_HOME", "")) / "bin" / ("java.exe" if sys.platform == "win32" else "java")
    if not java_exe.exists():
        java_exe = Path("java")
    out_dir = args.out_dir.resolve()
    logs_dir = out_dir / "logs"
    logs_dir.mkdir(parents=True, exist_ok=True)

    metadata = machine_metadata(jar_path, precons_dir, repo_root)
    metadata["timeout_seconds"] = args.timeout_seconds
    metadata["cwd_repo_relative"] = str(cwd.relative_to(repo_root))
    metadata["cold_seeds_2p"] = parse_seed_list(args.cold_seeds_2p)
    metadata["cold_seeds_4p"] = parse_seed_list(args.cold_seeds_4p)
    metadata["multi_games_per_run"] = args.multi_games
    metadata["multi_seeds"] = {"2p": args.multi_seed_2p, "4p": args.multi_seed_4p}
    code, out = run_command([str(java_exe), "-version"])
    metadata["java_version_output"] = out
    replacement_pairs = [
        (str(repo_root), "<repo>"),
        (str(java_exe), "<java>"),
        (str(Path.home()), "<home>"),
    ]

    runs = []
    jvm_control = []
    existing = out_dir / "raw_runs.json"
    if existing.exists():
        loaded = json.loads(existing.read_text(encoding="utf-8"))
        runs = loaded.get("runs", [])
        jvm_control = loaded.get("jvm_control", [])
        metadata = loaded.get("metadata", metadata)
        print(f"Resuming with {len(runs)} existing runs and {len(jvm_control)} control runs")

    def save():
        summary = summarize(metadata, runs, jvm_control)
        write_outputs(out_dir, metadata, runs, jvm_control, summary)
        return summary

    if args.mode in ("control", "all"):
        jvm_control = run_jvm_control(java_exe, args.control_runs, replacement_pairs)
        save()

    if args.mode in ("cold", "all"):
        expected = []
        for config, seed_spec in (("2p", args.cold_seeds_2p), ("4p", args.cold_seeds_4p)):
            for seed in parse_seed_list(seed_spec):
                expected.append((config, seed))
        done_ids = {r["run_id"] for r in runs}
        for config, seed in expected:
            run_id = f"cold-{config}-seed{seed}"
            if run_id in done_ids:
                continue
            print(f"Starting {run_id} ...", flush=True)
            log_path = logs_dir / f"{run_id}.log"
            record = run_simulator(
                java_exe, jar_path, precons_dir, cwd, config, seed, 1,
                args.timeout_seconds, run_id, log_path, replacement_pairs,
            )
            record["raw_log_file"] = f"logs/{run_id}.log"
            runs.append(record)
            save()
            print(
                f"Finished {run_id}: exit={record['exit_code']} wall={record['total_wall_seconds']}s "
                f"startup={record['simulation_mode_seconds']}s game_ms={record['games'][0]['runner_game_ms'] if record['games'] else None} "
                f"winner={record['games'][0]['winner'] if record['games'] else None}",
                flush=True,
            )

    if args.mode in ("multi", "all"):
        done_ids = {r["run_id"] for r in runs}
        for config, seed in (("2p", args.multi_seed_2p), ("4p", args.multi_seed_4p)):
            run_id = f"multi-{config}-seed{seed}-n{args.multi_games}"
            if run_id in done_ids:
                continue
            print(f"Starting {run_id} ...", flush=True)
            log_path = logs_dir / f"{run_id}.log"
            record = run_simulator(
                java_exe, jar_path, precons_dir, cwd, config, seed, args.multi_games,
                args.timeout_seconds, run_id, log_path, replacement_pairs,
            )
            record["raw_log_file"] = f"logs/{run_id}.log"
            runs.append(record)
            save()
            print(
                f"Finished {run_id}: exit={record['exit_code']} wall={record['total_wall_seconds']}s "
                f"games={[g['wall_interval_seconds'] for g in record['games']]} "
                f"ms={[g['runner_game_ms'] for g in record['games']]}",
                flush=True,
            )

    summary = save()
    print(json.dumps(summary["cold"], indent=2))
    print(json.dumps(summary["multi_game_single_jvm"], indent=2))
    print(json.dumps(summary["projections"], indent=2))


if __name__ == "__main__":
    main()
