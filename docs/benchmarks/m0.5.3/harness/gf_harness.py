#!/usr/bin/env python3
"""Shared experimental harness utilities for the M0.5.3 isolated-worker proof.

EXPERIMENTAL / NOT PRODUCTION CODE. This module and the Java worker it launches
are benchmark/proof harness code under docs/benchmarks/m0.5.3. Nothing here is
wired into the Forge or Goldforge application.

It provides:
  * isolated profile/environment helpers (per-worker APPDATA, LOCALAPPDATA,
    user.home, TEMP),
  * a Windows process sampler (working set / peak RSS / private bytes / CPU
    time) with per-worker and aggregate timelines,
  * a line-delimited JSON supervisor for the experimental PersistentWorker, and
  * a fresh-JVM CLI runner equivalent to the M0.5.2 cold baseline invocation.

No third-party Python packages are used.
"""

import ctypes
import hashlib
import json
import os
import platform
import queue
import re
import subprocess
import sys
import threading
import time
from datetime import datetime, timezone
from pathlib import Path

MB = 1024 * 1024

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

GAME_RESULT_WIN_RE = re.compile(
    r"Game Result: Game (\d+) ended in (\d+) ms\. (.+) has won!")
GAME_RESULT_DRAW_RE = re.compile(
    r"Game Result: Game (\d+) ended in a Draw! Took (\d+) ms\.")
GAME_RESULT_TIMEOUT_DRAW_RE = re.compile(
    r"Game Result: Game (\d+) ended in a Timeout Draw! Took (\d+) ms\.")
TURN_RE = re.compile(r"Game Outcome: Turn (\d+)")

FAILURE_MARKERS = [
    "Could not load deck",
    "No deck found",
    "Unknown value for",
    "Illegal parameter",
    "Error at argument",
    "Directory not found",
    "No decks/Players found",
    "Failed to initialize",
    "Unknown AI profile",
    "Invalid arguments",
    "Stopping slow match as draw",
]
STACK_LINE_RE = re.compile(
    r"^(?:Exception in thread |Caused by: |\s+at [\w.$]+\(|[\w.$]+(?:Exception|Error)(?::|$))")


def utc_now():
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


def rel(path, root):
    try:
        return str(Path(path).resolve().relative_to(Path(root).resolve())).replace("\\", "/")
    except Exception:
        return str(path)


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest().upper()


def parse_game_result(line):
    """Parse a SimulateMatch Game Result line into a small dict."""
    out = {"raw": line}
    m = GAME_RESULT_WIN_RE.search(line)
    if m:
        out.update(game_index=int(m.group(1)), game_ms=int(m.group(2)),
                   winner=m.group(3).strip(), game_result="win")
        return out
    m = GAME_RESULT_TIMEOUT_DRAW_RE.search(line)
    if m:
        out.update(game_index=int(m.group(1)), game_ms=int(m.group(2)),
                   winner=None, game_result="timeout_draw")
        return out
    m = GAME_RESULT_DRAW_RE.search(line)
    if m:
        out.update(game_index=int(m.group(1)), game_ms=int(m.group(2)),
                   winner=None, game_result="draw")
        return out
    out.update(game_index=None, game_ms=None, winner=None, game_result="unparsed")
    return out


def parse_sim_output(text_or_events, timeout_seconds=None):
    """Parse raw fresh-JVM CLI output (list of (t, line) or a single string)."""
    if isinstance(text_or_events, str):
        events = [(None, line) for line in text_or_events.splitlines()]
    else:
        events = list(text_or_events)
    failures = []
    result_line = None
    match_line = None
    turn = None
    for t, line in events:
        s = line.strip()
        if not s:
            continue
        if "Game Result:" in s:
            result_line = s
        if "Match Result:" in s:
            match_line = s
        tm = TURN_RE.search(s)
        if tm:
            turn = int(tm.group(1))
        if STACK_LINE_RE.search(s):
            failures.append(s)
            continue
        for marker in FAILURE_MARKERS:
            if marker in s:
                failures.append(s)
                break
    game = parse_game_result(result_line) if result_line else None
    first_output = next((t for t, _ in events if t is not None), None)
    sim_t = next((t for t, line in events if t is not None and line.strip() == "Simulation mode"), None)
    banner_t = next((t for t, line in events
                     if t is not None and " vs " in line and " of Commander seed " in line), None)
    return {
        "game": game,
        "match_result_line": match_line,
        "turn": turn,
        "failures": failures[:8],
        "first_output_seconds": round(first_output, 3) if first_output is not None else None,
        "simulation_mode_seconds": round(sim_t, 3) if sim_t is not None else None,
        "banner_seconds": round(banner_t, 3) if banner_t is not None else None,
        "game_count": 1 if result_line else 0,
    }


# --------------------------------------------------------------------------
# Windows process sampling
# --------------------------------------------------------------------------

if sys.platform == "win32":
    from ctypes import wintypes

    class PROCESS_MEMORY_COUNTERS_EX(ctypes.Structure):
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
            ("PrivateUsage", ctypes.c_size_t),
        ]

    class FILETIME(ctypes.Structure):
        _fields_ = [("dwLowDateTime", wintypes.DWORD),
                    ("dwHighDateTime", wintypes.DWORD)]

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
        wintypes.HANDLE, ctypes.POINTER(PROCESS_MEMORY_COUNTERS_EX), wintypes.DWORD]
    _psapi.GetProcessMemoryInfo.restype = wintypes.BOOL

    _kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)
    _kernel32.OpenProcess.argtypes = [wintypes.DWORD, wintypes.BOOL, wintypes.DWORD]
    _kernel32.OpenProcess.restype = wintypes.HANDLE
    _kernel32.CloseHandle.argtypes = [wintypes.HANDLE]
    _kernel32.CloseHandle.restype = wintypes.BOOL
    _kernel32.GetProcessTimes.argtypes = [
        wintypes.HANDLE, ctypes.POINTER(FILETIME), ctypes.POINTER(FILETIME),
        ctypes.POINTER(FILETIME), ctypes.POINTER(FILETIME)]
    _kernel32.GetProcessTimes.restype = wintypes.BOOL
    _kernel32.GlobalMemoryStatusEx.argtypes = [ctypes.POINTER(MEMORYSTATUSEX)]
    _kernel32.GlobalMemoryStatusEx.restype = wintypes.BOOL

    PROCESS_QUERY_INFORMATION = 0x0400
    PROCESS_QUERY_LIMITED_INFORMATION = 0x1000
    PROCESS_VM_READ = 0x0010


def total_physical_memory_bytes():
    if sys.platform != "win32":
        return None
    status = MEMORYSTATUSEX()
    status.dwLength = ctypes.sizeof(MEMORYSTATUSEX)
    if _kernel32.GlobalMemoryStatusEx(ctypes.byref(status)):
        return int(status.ullTotalPhys)
    return None


class ProcessProbe:
    """Owns an independent process handle so sampling survives Popen cleanup."""

    def __init__(self, pid):
        self.pid = pid
        self.handle = None
        if sys.platform == "win32":
            access = PROCESS_QUERY_INFORMATION | PROCESS_QUERY_LIMITED_INFORMATION | PROCESS_VM_READ
            self.handle = _kernel32.OpenProcess(access, False, pid)
        self.closed = False
        self._lock = threading.Lock()

    def sample(self):
        """Return dict with WorkingSetSize, PeakWorkingSetSize, PrivateUsage, CPU seconds."""
        if self.handle is None or self.closed:
            return None
        with self._lock:
            if self.closed:
                return None
            counters = PROCESS_MEMORY_COUNTERS_EX()
            counters.cb = ctypes.sizeof(PROCESS_MEMORY_COUNTERS_EX)
            if not _psapi.GetProcessMemoryInfo(self.handle, ctypes.byref(counters), counters.cb):
                return None
            times = [FILETIME() for _ in range(4)]
            if not _kernel32.GetProcessTimes(self.handle, *[ctypes.byref(t) for t in times]):
                return None

            def ft_seconds(ft):
                return ((ft.dwHighDateTime << 32) | ft.dwLowDateTime) / 10_000_000.0

            return {
                "rss_bytes": int(counters.WorkingSetSize),
                "peak_rss_bytes": int(counters.PeakWorkingSetSize),
                "private_bytes": int(counters.PrivateUsage),
                "peak_private_bytes": int(counters.PeakPagefileUsage),
                "cpu_user_seconds": ft_seconds(times[2]),
                "cpu_kernel_seconds": ft_seconds(times[3]),
            }

    def close(self):
        with self._lock:
            if self.handle is not None and not self.closed:
                _kernel32.CloseHandle(self.handle)
            self.closed = True
            self.handle = None


class MeasurementSession:
    """Aggregates concurrent workers' sampled memory for peak total RSS and timeline."""

    def __init__(self, timeline_interval=1.0):
        self.t0 = time.perf_counter()
        self.timeline_interval = timeline_interval
        self._lock = threading.Lock()
        self.active = {}
        self.peak_total_rss = 0
        self.peak_total_private = 0
        self.timeline = []
        self._last_timeline = -1e9

    def update(self, name, rss_bytes, private_bytes):
        now = time.perf_counter() - self.t0
        with self._lock:
            self.active[name] = {"rss_bytes": rss_bytes, "private_bytes": private_bytes}
            total_rss = sum(v["rss_bytes"] for v in self.active.values())
            total_private = sum(v["private_bytes"] for v in self.active.values())
            self.peak_total_rss = max(self.peak_total_rss, total_rss)
            self.peak_total_private = max(self.peak_total_private, total_private)
            if now - self._last_timeline >= self.timeline_interval:
                self._last_timeline = now
                self.timeline.append({
                    "t": round(now, 2),
                    "total_rss_mb": round(total_rss / MB, 1),
                    "workers_rss_mb": {k: round(v["rss_bytes"] / MB, 1)
                                       for k, v in sorted(self.active.items())
                                       if v["rss_bytes"] > 0},
                })

    def unregister(self, name):
        with self._lock:
            self.active.pop(name, None)

    def snapshot(self):
        with self._lock:
            return {
                "peak_total_rss_bytes": self.peak_total_rss,
                "peak_total_rss_mb": round(self.peak_total_rss / MB, 1),
                "peak_total_private_bytes": self.peak_total_private,
                "peak_total_private_mb": round(self.peak_total_private / MB, 1),
                "timeline": list(self.timeline),
            }


class ProcessSampler:
    """Background sampler for one JVM process."""

    def __init__(self, pid, name, session=None, interval=0.2, timeline_interval=1.0):
        self.pid = pid
        self.name = name
        self.session = session
        self.interval = interval
        self.timeline_interval = timeline_interval
        self.t0 = time.perf_counter()
        self.probe = ProcessProbe(pid)
        self._stop = threading.Event()
        self._lock = threading.Lock()
        self.peak_rss = 0
        self.peak_private = 0
        self.current_rss = 0
        self.current_private = 0
        self.cpu_user = 0.0
        self.cpu_kernel = 0.0
        self.samples = 0
        self.timeline = []
        self._last_timeline = -1e9
        self._thread = None

    def start(self):
        self._thread = threading.Thread(target=self._loop, name=f"sampler-{self.name}", daemon=True)
        self._thread.start()

    def _sample_once(self):
        s = self.probe.sample()
        if s is None:
            return False
        now = time.perf_counter() - self.t0
        with self._lock:
            self.samples += 1
            self.current_rss = s["rss_bytes"]
            self.current_private = s["private_bytes"]
            self.peak_rss = max(self.peak_rss, s["peak_rss_bytes"])
            self.peak_private = max(self.peak_private, s["peak_private_bytes"])
            self.cpu_user = max(self.cpu_user, s["cpu_user_seconds"])
            self.cpu_kernel = max(self.cpu_kernel, s["cpu_kernel_seconds"])
            if now - self._last_timeline >= self.timeline_interval:
                self._last_timeline = now
                self.timeline.append({
                    "t": round(now, 2),
                    "rss_mb": round(s["rss_bytes"] / MB, 1),
                    "private_mb": round(s["private_bytes"] / MB, 1),
                })
        if self.session is not None:
            self.session.update(self.name, s["rss_bytes"], s["private_bytes"])
        return True

    def _loop(self):
        while not self._stop.is_set():
            self._sample_once()
            self._stop.wait(self.interval)

    def sample_now(self):
        return self._sample_once()

    def current(self):
        with self._lock:
            return {
                "rss_bytes": self.current_rss,
                "rss_mb": round(self.current_rss / MB, 1),
                "private_mb": round(self.current_private / MB, 1),
            }

    def stop(self):
        self._stop.set()
        if self._thread is not None:
            self._thread.join(timeout=2.0)
        # Final sample if the process handle is still valid, then release it.
        self._sample_once()
        self.probe.close()
        if self.session is not None:
            self.session.unregister(self.name)
        with self._lock:
            return {
                "pid": self.pid,
                "peak_rss_bytes": self.peak_rss,
                "peak_rss_mb": round(self.peak_rss / MB, 1),
                "peak_private_bytes": self.peak_private,
                "peak_private_mb": round(self.peak_private / MB, 1),
                "last_sampled_rss_bytes": self.current_rss,
                "last_sampled_rss_mb": round(self.current_rss / MB, 1),
                "cpu_user_seconds": round(self.cpu_user, 3),
                "cpu_kernel_seconds": round(self.cpu_kernel, 3),
                "cpu_total_seconds": round(self.cpu_user + self.cpu_kernel, 3),
                "samples": self.samples,
                "timeline": list(self.timeline),
            }


# --------------------------------------------------------------------------
# Environment isolation and process launching
# --------------------------------------------------------------------------

def make_profile(base_dir, name):
    """Create per-worker isolated profile directories and environment."""
    p = Path(base_dir) / name
    if p.exists():
        raise FileExistsError(f"profile already exists: {p}")
    dirs = {
        "root": p,
        "appdata": p / "appdata",
        "localappdata": p / "localappdata",
        "home": p / "home",
        "temp": p / "temp",
        "jobs": p / "jobs",
    }
    for d in dirs.values():
        d.mkdir(parents=True, exist_ok=True)
    env = os.environ.copy()
    env["APPDATA"] = str(dirs["appdata"])
    env["LOCALAPPDATA"] = str(dirs["localappdata"])
    env["HOME"] = str(dirs["home"])
    env["USERPROFILE"] = str(dirs["home"])
    env["TEMP"] = str(dirs["temp"])
    env["TMP"] = str(dirs["temp"])
    return dirs, env


class WorkDir:
    """Per-run output directory with metadata and append-only protocol/progress files."""

    def __init__(self, raw_dir, relative_name):
        self.path = Path(raw_dir) / "logs" / relative_name
        self.path.mkdir(parents=True, exist_ok=True)
        self.raw_dir = Path(raw_dir)

    def sub(self, name):
        d = self.path / name
        d.mkdir(parents=True, exist_ok=True)
        return d


class WorkerFailure(Exception):
    pass


class WorkerExited(WorkerFailure):
    def __init__(self, worker_id, exit_code, detail=""):
        super().__init__(f"{worker_id} exited (code={exit_code}): {detail}")
        self.worker_id = worker_id
        self.exit_code = exit_code
        self.detail = detail


class JobTimeout(WorkerFailure):
    def __init__(self, worker_id, job_id, timeout_s):
        super().__init__(f"{worker_id} job {job_id} exceeded supervisor timeout {timeout_s}s")
        self.worker_id = worker_id
        self.job_id = job_id
        self.timeout_s = timeout_s


class WorkerProtocolError(WorkerFailure):
    pass


class PersistentWorkerProc:
    """Experimental supervisor-side handle for PersistentWorker.

    stdin/stdout carry newline-delimited JSON only; engine output goes to
    per-worker/per-job files inside the isolated work directory.
    """

    def __init__(self, ctx, worker_id, mode, run_dir, profile_base, session=None,
                 job_log_subdir="jobs"):
        self.ctx = ctx
        self.worker_id = worker_id
        self.mode = mode
        self.run_dir = Path(run_dir)
        self.job_log_dir = self.run_dir / job_log_subdir / worker_id
        self.job_log_dir.mkdir(parents=True, exist_ok=True)
        self.engine_log = self.run_dir / f"{worker_id}_engine.log"
        self.stderr_log = self.run_dir / f"{worker_id}_stderr.log"
        self.protocol_log = self.run_dir / f"{worker_id}_protocol.jsonl"
        self.dirs, self._env = make_profile(profile_base, worker_id)
        self.pid = None
        self.proc = None
        self.sampler = None
        self.session = session
        self.noise = []
        self.ready = None
        self.launch_perf = None
        self.ready_perf = None
        self.exit_code = None
        self._q = queue.Queue()
        self._protocol_lock = threading.Lock()
        self._stderr_fh = None
        self._protocol_fh = open(self.protocol_log, "w", encoding="utf-8", newline="\n")
        self._reader_thread = None
        self._stderr_thread = None

    def start(self):
        java_args = list(self.ctx.jvm_args) + [f"-Duser.home={self.dirs['home']}"]
        cmd = [
            str(self.ctx.java_exe), *java_args,
            "-cp", f"{self.ctx.classes_dir}{os.pathsep}{self.ctx.jar_path}",
            "forge.goldforge.experimental.PersistentWorker",
            "--mode", self.mode,
            "--worker-id", self.worker_id,
            "--log-dir", str(self.job_log_dir),
            "--engine-log", str(self.engine_log),
        ]
        self.cmd = cmd
        self._protocol_fh.write(json.dumps({
            "event": "launch", "utc": utc_now(), "worker_id": self.worker_id,
            "mode": self.mode, "pid": None,
            "command": self.ctx.sanitize_command(cmd),
        }) + "\n")
        self._protocol_fh.flush()
        self._stderr_fh = open(self.stderr_log, "w", encoding="utf-8", newline="\n")
        self.launch_perf = time.perf_counter()
        self.proc = subprocess.Popen(
            cmd, cwd=str(self.ctx.cwd), env=self._env,
            stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
            text=True, encoding="utf-8", errors="replace", bufsize=1,
        )
        self.pid = self.proc.pid
        self.sampler = ProcessSampler(self.pid, self.worker_id, self.session)
        self.sampler.start()
        self._reader_thread = threading.Thread(
            target=self._read_stdout, name=f"stdout-{self.worker_id}", daemon=True)
        self._reader_thread.start()
        self._stderr_thread = threading.Thread(
            target=self._read_stderr, name=f"stderr-{self.worker_id}", daemon=True)
        self._stderr_thread.start()
        return self

    @property
    def dirs_env(self):
        return self._env

    def _read_stdout(self):
        try:
            for line in self.proc.stdout:
                self._q.put(("line", time.perf_counter(), line.rstrip("\r\n")))
        except Exception as exc:  # pragma: no cover - defensive
            self._q.put(("noise", time.perf_counter(), f"stdout reader error: {exc}"))
        finally:
            self._q.put(("eof", time.perf_counter(), None))

    def _read_stderr(self):
        try:
            for line in self.proc.stderr:
                if self._stderr_fh is not None:
                    self._stderr_fh.write(line)
                    self._stderr_fh.flush()
        except Exception:
            pass

    def _log_protocol(self, direction, obj):
        with self._protocol_lock:
            self._protocol_fh.write(json.dumps({
                "utc": utc_now(), "direction": direction, "message": obj,
            }) + "\n")
            self._protocol_fh.flush()

    def wait_ready(self, timeout_s=120.0):
        deadline = time.perf_counter() + timeout_s
        while True:
            remaining = deadline - time.perf_counter()
            if remaining <= 0:
                raise JobTimeout(self.worker_id, "__ready__", timeout_s)
            try:
                kind, t, payload = self._q.get(timeout=remaining)
            except queue.Empty:
                raise JobTimeout(self.worker_id, "__ready__", timeout_s)
            if kind == "noise":
                self.noise.append(payload)
                continue
            if kind == "eof":
                code = self.proc.poll()
                if code is None:
                    try:
                        code = self.proc.wait(timeout=1.0)
                    except subprocess.TimeoutExpired:
                        code = None
                raise WorkerExited(self.worker_id, code, "EOF before ready")
            try:
                msg = json.loads(payload)
            except Exception:
                self.noise.append(payload)
                continue
            self._log_protocol("in", msg)
            if msg.get("type") == "ready":
                self.ready = msg
                self.ready_perf = time.perf_counter()
                self.ready_seconds = round(self.ready_perf - self.launch_perf, 3)
                return msg
            self.noise.append(payload)

    def _write_line(self, raw_line):
        if self.proc.poll() is not None:
            raise WorkerExited(self.worker_id, self.proc.returncode, "process already exited before send")
        try:
            self.proc.stdin.write(raw_line + "\n")
            self.proc.stdin.flush()
        except (BrokenPipeError, OSError) as exc:
            code = self._wait_exit_quick()
            raise WorkerExited(self.worker_id, code, f"write failed: {exc}")

    def send_raw(self, raw_line, timeout_s=30.0, expect=None):
        """Send a raw line and wait for the next response object (used for bad input)."""
        self._log_protocol("out_raw", raw_line)
        self._write_line(raw_line)
        return self._await_response(None, timeout_s, expect=expect)

    def request(self, req, timeout_s=150.0):
        job_id = req.get("job_id")
        self._log_protocol("out", req)
        self._write_line(json.dumps(req, ensure_ascii=False))
        return self._await_response(job_id, timeout_s)

    def send_action(self, action, timeout_s=20.0):
        msg = {"action": action}
        self._log_protocol("out", msg)
        self._write_line(json.dumps(msg))
        return self._await_message(timeout_s, types=("diagnostics", "shutdown"))

    def _wait_exit_quick(self):
        try:
            return self.proc.wait(timeout=1.0)
        except subprocess.TimeoutExpired:
            return None

    def _await_message(self, timeout_s, types=None):
        deadline = time.perf_counter() + timeout_s
        while True:
            remaining = deadline - time.perf_counter()
            if remaining <= 0:
                raise JobTimeout(self.worker_id, "__message__", timeout_s)
            try:
                kind, t, payload = self._q.get(timeout=remaining)
            except queue.Empty:
                raise JobTimeout(self.worker_id, "__message__", timeout_s)
            if kind == "noise":
                self.noise.append(payload)
                continue
            if kind == "eof":
                code = self._wait_exit_quick()
                raise WorkerExited(self.worker_id, code, "EOF while awaiting message")
            try:
                msg = json.loads(payload)
            except Exception:
                self.noise.append(payload)
                continue
            self._log_protocol("in", msg)
            if types is None or msg.get("type") in types:
                return msg
            # Unexpected protocol message: record and error rather than silently reuse.
            raise WorkerProtocolError(
                f"{self.worker_id}: unexpected message type {msg.get('type')!r}: {payload[:300]}")

    def _await_response(self, job_id, timeout_s, expect=None):
        deadline = time.perf_counter() + timeout_s
        while True:
            remaining = deadline - time.perf_counter()
            if remaining <= 0:
                raise JobTimeout(self.worker_id, job_id or "__raw__", timeout_s)
            try:
                kind, t, payload = self._q.get(timeout=remaining)
            except queue.Empty:
                raise JobTimeout(self.worker_id, job_id or "__raw__", timeout_s)
            if kind == "noise":
                self.noise.append(payload)
                continue
            if kind == "eof":
                code = self._wait_exit_quick()
                raise WorkerExited(self.worker_id, code,
                                   f"EOF while awaiting response for job {job_id}")
            try:
                msg = json.loads(payload)
            except Exception:
                self.noise.append(payload)
                continue
            self._log_protocol("in", msg)
            if msg.get("type") != "response":
                raise WorkerProtocolError(
                    f"{self.worker_id}: unexpected message while awaiting response: {payload[:300]}")
            if job_id is not None and msg.get("job_id") != job_id:
                raise WorkerProtocolError(
                    f"{self.worker_id}: stale/mismatched response job_id={msg.get('job_id')!r} "
                    f"expected {job_id!r}")
            return msg

    def diagnostics(self, timeout_s=15.0):
        return self.send_action("diagnostics", timeout_s=timeout_s)

    def current_rss(self):
        return self.sampler.current() if self.sampler is not None else {}

    def shutdown(self, timeout_s=20.0):
        result = {"shutdown_ok": False, "exit_code": None, "error": None}
        if self.proc is None:
            return result
        try:
            if self.proc.poll() is None:
                msg = {"action": "shutdown"}
                self._log_protocol("out", msg)
                self._write_line(json.dumps(msg))
                bye = self._await_message(timeout_s, types=("shutdown",))
                result["shutdown_ok"] = bye.get("type") == "shutdown"
                if bye.get("state") is not None:
                    result["state_at_shutdown"] = bye.get("state")
            else:
                result["error"] = "process already exited"
        except Exception as exc:
            result["error"] = f"{type(exc).__name__}: {exc}"
        try:
            self.exit_code = self.proc.wait(timeout=10.0)
        except subprocess.TimeoutExpired:
            result["error"] = (result["error"] or "") + " process did not exit after shutdown; killed"
            self.kill_process()
        self._finish()
        result["exit_code"] = self.exit_code
        result["sampler"] = self.sampler_summary
        return result

    def kill_process(self, grace=0.0):
        """Terminate the process immediately (experimental supervisor cancellation)."""
        if self.proc is None:
            return
        if self.proc.poll() is None:
            try:
                if grace > 0:
                    time.sleep(grace)
                self.proc.terminate()
                try:
                    self.proc.wait(timeout=3.0)
                except subprocess.TimeoutExpired:
                    self.proc.kill()
                    self.proc.wait(timeout=5.0)
            except Exception:
                try:
                    self.proc.kill()
                except Exception:
                    pass
        self.exit_code = self.proc.poll()
        self._finish()

    def _finish(self):
        """Stop sampling and close pipes; safe to call once (idempotent)."""
        if getattr(self, "_finished", False):
            return
        self._finished = True
        # Drain reader briefly so protocol logs flush; don't block indefinitely.
        if self._reader_thread is not None:
            self._reader_thread.join(timeout=2.0)
        if self._stderr_thread is not None:
            self._stderr_thread.join(timeout=2.0)
        if self.sampler is not None:
            self.sampler_summary = self.sampler.stop()
        for stream in (self.proc.stdin, self.proc.stdout, self.proc.stderr):
            try:
                if stream is not None:
                    stream.close()
            except Exception:
                pass
        if self._stderr_fh is not None:
            try:
                self._stderr_fh.close()
            except Exception:
                pass
        if self._protocol_fh is not None:
            try:
                self._protocol_fh.write(json.dumps({
                    "utc": utc_now(), "event": "finish", "exit_code": self.exit_code,
                    "noise": self.noise[:10],
                }) + "\n")
                self._protocol_fh.close()
            except Exception:
                pass

    def kill_cancelled(self):
        """Cancel a worker (kill process) and return its sampler summary."""
        self.kill_process()
        return getattr(self, "sampler_summary", None)

    def base_record(self):
        return {
            "worker_id": self.worker_id,
            "mode": self.mode,
            "pid": self.pid,
            "ready_seconds": getattr(self, "ready_seconds", None),
            "noise_count": len(self.noise),
            "noise_sample": self.noise[:5],
            "engine_log": self.ctx.rel(self.engine_log),
            "stderr_log": self.ctx.rel(self.stderr_log),
            "protocol_log": self.ctx.rel(self.protocol_log),
            "job_log_dir": self.ctx.rel(self.job_log_dir),
        }


class HarnessContext:
    def __init__(self, repo_root, raw_dir, java_exe, javac_exe, jar_path, classes_dir):
        self.repo_root = Path(repo_root).resolve()
        self.raw_dir = Path(raw_dir).resolve()
        self.java_exe = Path(java_exe)
        self.javac_exe = Path(javac_exe)
        self.jar_path = Path(jar_path).resolve()
        self.classes_dir = Path(classes_dir).resolve()
        self.jvm_args = list(JVM_ARGS)
        self.cwd = self.repo_root / "forge-gui"
        self.deck_dir = self.repo_root / "forge-gui/res/quest/commanderprecons"
        self.results_path = self.raw_dir / "results.jsonl"
        self.raw_dir.mkdir(parents=True, exist_ok=True)
        self.results_path.touch(exist_ok=True)
        self._result_lock = threading.Lock()
        bases = [
            (str(self.raw_dir), "<M053_RAW>"),
            (str(self.repo_root), "<REPO>"),
            (str(Path.home()), "<USER_HOME>"),
        ]
        variants = []
        for old, new in bases:
            if not old:
                continue
            seen = set()
            for cand in (old, old.replace("\\", "/"), old.replace("/", "\\"),
                         old.replace("\\", "\\\\")):
                if cand not in seen:
                    seen.add(cand)
                    variants.append((cand, new))
        # Longest first so nested paths are replaced before parent paths.
        variants.sort(key=lambda kv: len(kv[0]), reverse=True)
        self._replacements = variants

    def redact_text(self, text):
        for old, new in self._replacements:
            if old in text:
                text = text.replace(old, new)
        return text

    def redact_obj(self, obj):
        if isinstance(obj, str):
            return self.redact_text(obj)
        if isinstance(obj, list):
            return [self.redact_obj(v) for v in obj]
        if isinstance(obj, tuple):
            return [self.redact_obj(v) for v in obj]
        if isinstance(obj, dict):
            return {self.redact_text(str(k)): self.redact_obj(v) for k, v in obj.items()}
        return obj

    def sanitize_tree(self):
        """Redact local absolute paths from committed text artifacts in raw_dir."""
        suffixes = {".log", ".jsonl", ".json", ".txt", ".md"}
        for p in self.raw_dir.rglob("*"):
            if not p.is_file() or p.suffix.lower() not in suffixes:
                continue
            try:
                if p.stat().st_size > 64 * 1024 * 1024:
                    continue
                text = p.read_text(encoding="utf-8", errors="replace")
                cleaned = self.redact_text(text)
                if cleaned != text:
                    p.write_text(cleaned, encoding="utf-8", newline="\n")
            except Exception:
                continue

    def rel(self, path):
        return rel(path, self.raw_dir)

    def sanitize_command(self, cmd):
        return [str(c) for c in cmd]

    def ensure_worker_compiled(self):
        src = self.raw_dir.parent / "worker" / "PersistentWorker.java"
        if not src.exists():
            raise FileNotFoundError(f"missing worker source: {src}")
        self.classes_dir.mkdir(parents=True, exist_ok=True)
        cmd = [str(self.javac_exe), "-encoding", "UTF-8", "-cp", str(self.jar_path),
               "-d", str(self.classes_dir), str(src)]
        proc = subprocess.run(cmd, cwd=str(self.repo_root), stdout=subprocess.PIPE,
                              stderr=subprocess.STDOUT, text=True, encoding="utf-8",
                              errors="replace", timeout=120)
        if proc.returncode != 0:
            raise RuntimeError(f"javac failed ({proc.returncode}):\n{proc.stdout}")
        return {"command": self.sanitize_command(cmd), "exit_code": proc.returncode}

    def append_result(self, record):
        record = self.redact_obj(dict(record))
        record.setdefault("recorded_utc", utc_now())
        with self._result_lock:
            with open(self.results_path, "a", encoding="utf-8", newline="\n") as f:
                f.write(json.dumps(record, ensure_ascii=False) + "\n")
        return record

    def metadata(self, extra=None):
        jar = self.jar_path
        meta = {
            "schema": "goldforge-m053-worker-proof-v1",
            "generated_utc": utc_now(),
            "experimental": True,
            "production_code_changes": False,
            "platform": platform.platform(),
            "python": platform.python_version(),
            "java_exe": str(self.java_exe),
            "jar_path": str(jar),
            "jar_bytes": jar.stat().st_size if jar.exists() else None,
            "jar_sha256": sha256_file(jar) if jar.exists() else None,
            "jvm_args": list(self.jvm_args),
            "cwd_repo_relative": rel(self.cwd, self.repo_root),
            "deck_dir_repo_relative": rel(self.deck_dir, self.repo_root),
            "total_physical_memory_bytes": total_physical_memory_bytes(),
            "logical_processors": os.cpu_count(),
            "decks": {
                cfg: [{
                    "file": d,
                    "bytes": (self.deck_dir / d).stat().st_size if (self.deck_dir / d).exists() else None,
                    "sha256": sha256_file(self.deck_dir / d) if (self.deck_dir / d).exists() else None,
                } for d in decks]
                for cfg, decks in CONFIGS.items()
            },
        }
        for key, argv in (("git_head", ["git", "rev-parse", "HEAD"]),
                          ("git_branch", ["git", "rev-parse", "--abbrev-ref", "HEAD"]),
                          ("git_status", ["git", "status", "--porcelain"])):
            try:
                p = subprocess.run(argv, cwd=str(self.repo_root), stdout=subprocess.PIPE,
                                   stderr=subprocess.STDOUT, text=True, encoding="utf-8",
                                   errors="replace", timeout=15)
                meta[key] = p.stdout.strip() if p.returncode == 0 else None
            except Exception as exc:
                meta[key] = f"error: {exc}"
        if extra:
            meta.update(extra)
        return meta


# --------------------------------------------------------------------------
# Fresh JVM CLI runner (one game per process)
# --------------------------------------------------------------------------

def run_fresh_cli(ctx, run_dir, profile_base, config, seed, worker_id="w1",
                  timeout_seconds=120, session=None, extra_jvm_args=None):
    """Launch a fresh JVM with the production `sim` CLI for one game.

    Returns a dict with timing, parsed outcome, raw log path, and process
    resource summary. Never raises for a failed game; launch errors are captured.
    """
    run_dir = Path(run_dir)
    run_dir.mkdir(parents=True, exist_ok=True)
    dirs, env = make_profile(profile_base, worker_id)
    decks = CONFIGS[config]
    raw_log = run_dir / f"{worker_id}_cli.log"
    jvm_args = list(ctx.jvm_args) + [f"-Duser.home={dirs['home']}"]
    if extra_jvm_args:
        jvm_args.extend(extra_jvm_args)
    cmd = [
        str(ctx.java_exe), *jvm_args,
        "-jar", str(ctx.jar_path), "sim",
        "-f", "Commander",
        "-d", *decks,
        "-D", str(ctx.deck_dir),
        "-s", str(seed),
        "-c", str(timeout_seconds),
        "-n", "1",
        "-q",
    ]
    t0 = time.perf_counter()
    events = []
    proc = subprocess.Popen(
        cmd, cwd=str(ctx.cwd), env=env, stdin=subprocess.DEVNULL,
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        text=True, encoding="utf-8", errors="replace", bufsize=1,
    )
    sampler = ProcessSampler(proc.pid, worker_id, session)
    sampler.start()
    try:
        with open(raw_log, "w", encoding="utf-8", newline="\n") as fh:
            for line in proc.stdout:
                t = time.perf_counter() - t0
                cleaned = line.rstrip("\r\n")
                events.append((t, cleaned))
                fh.write(cleaned + "\n")
        wall = time.perf_counter() - t0
        exit_code = proc.wait(timeout=30)
    except Exception as exc:
        try:
            proc.kill()
        except Exception:
            pass
        exit_code = proc.wait(timeout=10)
        wall = time.perf_counter() - t0
        events.append((wall, f"__HARNESS_ERROR__: {exc}"))
        with open(raw_log, "a", encoding="utf-8", newline="\n") as fh:
            fh.write(f"__HARNESS_ERROR__: {exc}\n")
    sampler_summary = sampler.stop()
    parsed = parse_sim_output(events)
    game = parsed["game"]
    clean_failures = list(parsed["failures"])
    completed = bool(game and game.get("game_result") in ("win", "draw")
                     and not clean_failures and parsed["game_count"] == 1)
    record = {
        "experiment": "fresh_cli",
        "config": config,
        "seed": seed,
        "worker_id": worker_id,
        "decks": decks,
        "timeout_seconds": timeout_seconds,
        "pid": proc.pid,
        "wall_seconds": round(wall, 3),
        "exit_code": exit_code,
        "completed": completed,
        "timeout": any("Stopping slow match" in s for _, s in events),
        "game_result": game.get("game_result") if game else None,
        "winner": game.get("winner") if game else None,
        "game_ms": game.get("game_ms") if game else None,
        "turn": parsed["turn"],
        "game_result_line": game.get("raw") if game else None,
        "match_result_line": parsed["match_result_line"],
        "parse_failures": clean_failures,
        "first_output_seconds": parsed["first_output_seconds"],
        "simulation_mode_seconds": parsed["simulation_mode_seconds"],
        "banner_seconds": parsed["banner_seconds"],
        "raw_log": ctx.rel(raw_log),
        "command": ctx.sanitize_command(cmd),
        "sampler": sampler_summary,
    }
    return record
