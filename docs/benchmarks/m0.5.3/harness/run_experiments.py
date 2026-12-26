#!/usr/bin/env python3
"""M0.5.3 isolated-worker proof experiment runner (EXPERIMENTAL).

Runs bounded, reproducible experiments against the normal Forge build JAR and
the experimental PersistentWorker harness. It does not modify production code,
does not provide a production job protocol, and is not a production scheduler.

Suites:
  selftest          - worker classifier unit probes (win/draw/timeout/error)
  determinism       - sequential persistent reuse, seed behavior, repeated
                      SimulateMatch.simulate calls, 4p sequential pair
  failures          - malformed/rejected requests, timeout, supervisor hang,
                      worker crash/exit, cancellation isolation, replacement
  fresh-2p/fresh-4p - fresh JVM per game at 1/2/4 concurrent workers
  persistent-2p/4p  - persistent init-once JVM workers at 1/2/4 workers
  all               - all of the above

Raw JSONL results go to <raw-dir>/results.jsonl, raw JVM output/logs to
<raw-dir>/logs/....
"""

import argparse
import json
import math
import os
import statistics
import subprocess
import sys
import tempfile
import threading
import time
import traceback
from pathlib import Path

from gf_harness import (
    CONFIGS, MB, GAME_RESULT_DRAW_RE, GAME_RESULT_TIMEOUT_DRAW_RE,
    GAME_RESULT_WIN_RE, HarnessContext, MeasurementSession, PersistentWorkerProc,
    ProcessSampler, WorkerExited, WorkerProtocolError, JobTimeout,
    parse_game_result, parse_sim_output, run_fresh_cli, sha256_file, utc_now,
)

HERE = Path(__file__).resolve()
DEFAULT_REPO_ROOT = HERE.parents[4]
EXPECTED_BASELINE_NOTE = (
    "M0.5.2 baseline: 2p cold wall mean 42.959s (10 runs); 4p cold wall mean 71.404s (10 runs)."
)

# Fixed persistent-game counts per worker (bounded workload; chosen before measurement).
PERSISTENT_K = {
    ("2p", 1): 5,
    ("2p", 2): 3,
    ("2p", 4): 2,
    ("4p", 1): 2,
    ("4p", 2): 2,
    ("4p", 4): 1,
}


def log(msg):
    print(f"[{utc_now()}] {msg}", flush=True)


def build_request(job_id, config, seed, timeout_seconds=120, quiet=True,
                  fault=None, fault_ms=None, worker_id=None, ai_profiles=None):
    decks = CONFIGS[config]
    req = {
        "job_id": job_id,
        "config": config,
        "format": "Commander",
        "decks": list(decks),
        "deck_dir": None,  # filled by caller
        "seed": int(seed),
        "game_config": {
            "timeout_seconds": int(timeout_seconds),
            "quiet": bool(quiet),
            "ai_profiles": ai_profiles if ai_profiles is not None else [""] * len(decks),
        },
    }
    if fault is not None:
        req["fault"] = fault
    if fault_ms is not None:
        req["fault_ms"] = int(fault_ms)
    return req


def prepare_request(ctx, req):
    req = json.loads(json.dumps(req))
    req["deck_dir"] = str(ctx.deck_dir)
    return req


def slim_sampler(sampler):
    if not sampler:
        return sampler
    s = dict(sampler)
    s.pop("timeline", None)
    return s


def stats(values):
    vals = [v for v in values if isinstance(v, (int, float)) and not isinstance(v, bool)
            and math.isfinite(v)]
    if not vals:
        return None
    out = {
        "n": len(vals),
        "mean": round(statistics.mean(vals), 3),
        "median": round(statistics.median(vals), 3),
        "min": round(min(vals), 3),
        "max": round(max(vals), 3),
    }
    if len(vals) > 1:
        out["stdev"] = round(statistics.stdev(vals), 3)
    else:
        out["stdev"] = None
    return out


def response_outcome(resp):
    if not resp:
        return None
    return {
        "status": resp.get("status"),
        "execution_status": resp.get("execution_status"),
        "game_result": resp.get("game_result"),
        "winner": resp.get("winner"),
        "draw": resp.get("draw"),
        "timeout_draw": resp.get("timeout_draw"),
        "turn": resp.get("turn"),
        "game_ms": resp.get("game_ms"),
    }


def same_outcome(a, b):
    if not a or not b:
        return False
    keys = ("status", "game_result", "winner", "draw", "timeout_draw", "turn")
    return all(a.get(k) == b.get(k) for k in keys)


def log_signature(path):
    """Hash a job log ignoring the wall-clock ms embedded in Game Result."""
    p = Path(path)
    if not p.exists():
        return None
    lines = p.read_text(encoding="utf-8", errors="replace").splitlines()
    # Exclude wall-clock-dependent lines (game ms and whole-game duration in seconds).
    body = [ln.strip() for ln in lines
            if ln.strip() and "Game Result:" not in ln and "Match Duration" not in ln]
    import hashlib
    return hashlib.sha256("\n".join(body).encode("utf-8")).hexdigest().upper(), len(body)


def attempt_request(worker, req, timeout_s):
    t0 = time.perf_counter()
    try:
        resp = worker.request(req, timeout_s=timeout_s)
        return {
            "attempt_result": "response",
            "wall_seconds": round(time.perf_counter() - t0, 3),
            "response": resp,
            "response_outcome": response_outcome(resp),
        }
    except JobTimeout as exc:
        return {
            "attempt_result": "supervisor_timeout",
            "wall_seconds": round(time.perf_counter() - t0, 3),
            "error": str(exc),
            "response": None,
            "response_outcome": None,
        }
    except WorkerExited as exc:
        return {
            "attempt_result": "worker_exited",
            "wall_seconds": round(time.perf_counter() - t0, 3),
            "exit_code": exc.exit_code,
            "error": str(exc),
            "response": None,
            "response_outcome": None,
        }
    except WorkerProtocolError as exc:
        return {
            "attempt_result": "protocol_error",
            "wall_seconds": round(time.perf_counter() - t0, 3),
            "error": str(exc),
            "response": None,
            "response_outcome": None,
        }


# ---------------------------------------------------------------------------
# selftest
# ---------------------------------------------------------------------------

def suite_selftest(ctx):
    log("suite selftest")
    out_file = ctx.raw_dir / "logs" / "selftest.jsonl"
    out_file.parent.mkdir(parents=True, exist_ok=True)
    cmd = [
        str(ctx.java_exe), "-cp", f"{ctx.classes_dir}{os.pathsep}{ctx.jar_path}",
        "forge.goldforge.experimental.PersistentWorker", "--mode", "selftest",
    ]
    proc = subprocess.run(cmd, cwd=str(ctx.repo_root), stdout=subprocess.PIPE,
                          stderr=subprocess.STDOUT, text=True, encoding="utf-8",
                          errors="replace", timeout=60)
    out_file.write_text(proc.stdout, encoding="utf-8", newline="\n")
    cases = []
    for line in proc.stdout.splitlines():
        line = line.strip()
        if not line or not line.startswith("{"):
            continue
        cases.append(json.loads(line))
    by = {c["case"]: c for c in cases}
    checks = {
        "win_completed": by.get("win", {}).get("status") == "completed"
        and by.get("win", {}).get("game_result") == "win"
        and by.get("win", {}).get("winner") == "Ai(1)-Abzan Armor",
        "ordinary_draw_completed_draw": by.get("ordinary_draw", {}).get("status") == "completed"
        and by.get("ordinary_draw", {}).get("game_result") == "draw"
        and by.get("ordinary_draw", {}).get("timeout_draw") is False,
        "timeout_draw_stageA_completed": by.get("timeout_draw_stageA_format", {}).get("status") == "completed"
        and by.get("timeout_draw_stageA_format", {}).get("game_result") == "timeout_draw"
        and by.get("timeout_draw_stageA_format", {}).get("winner") is None,
        "timeout_draw_with_interrupt_trace_completed":
            by.get("timeout_draw_stageA_with_interrupt_trace", {}).get("status") == "completed"
            and by.get("timeout_draw_stageA_with_interrupt_trace", {}).get("game_result") == "timeout_draw"
            and by.get("timeout_draw_stageA_with_interrupt_trace", {}).get("timeout_interrupt_trace") is True,
        "timeout_inconsistent_develop_rejected":
            by.get("timeout_inconsistent_develop_format", {}).get("status") == "error"
            and by.get("timeout_inconsistent_develop_format", {}).get("game_result") is None,
        "missing_result_error": by.get("missing_result", {}).get("status") == "error",
        "failure_marker_overrides_win": by.get("win_with_failure_marker", {}).get("status") == "error",
    }
    record = {
        "experiment": "classifier_selftest",
        "exit_code": proc.returncode,
        "cases": cases,
        "checks": checks,
        "all_checks_passed": all(checks.values()),
        "output_file": ctx.rel(out_file),
    }
    ctx.append_result(record)
    log(f"selftest checks={checks}")
    return [record]


# ---------------------------------------------------------------------------
# determinism / sequential reuse / RNG probes
# ---------------------------------------------------------------------------

def _start_worker(ctx, worker_id, mode, run_dir, profile_base, session=None):
    w = PersistentWorkerProc(ctx, worker_id, mode, run_dir, profile_base, session=session)
    w.start()
    return w


def _diag_brief(diag):
    if not diag:
        return None
    return {
        "type": diag.get("type"),
        "worker_id": diag.get("worker_id"),
        "mode": diag.get("mode"),
        "job_id": diag.get("job_id"),
        "state": diag.get("state"),
        "threads": diag.get("threads"),
    }


def _safe_shutdown(w):
    if w is None:
        return None
    try:
        return w.shutdown()
    except Exception as exc:
        try:
            w.kill_process()
        except Exception:
            pass
        return {"shutdown_ok": False, "error": f"{type(exc).__name__}: {exc}",
                "exit_code": w.exit_code, "sampler": slim_sampler(getattr(w, "sampler_summary", None))}


def _run_sequential_probe(ctx, name, config, seeds, quiet, request_timeout=180.0):
    run_dir = ctx.raw_dir / "logs" / "determinism" / name
    profile_base = run_dir / "profiles"
    session = MeasurementSession()
    w = _start_worker(ctx, "seq-" + config, "init-once", run_dir, profile_base, session=session)
    try:
        try:
            ready = w.wait_ready(timeout_s=150.0)
            ready_error = None
        except Exception as exc:
            ready = None
            ready_error = f"{type(exc).__name__}: {exc}"
        jobs = []
        diagnostics_after = None
        if ready is not None:
            for idx, seed in enumerate(seeds):
                job_id = f"{name}-{idx}-seed{seed}"
                req = prepare_request(ctx, build_request(
                    job_id, config, seed, timeout_seconds=120, quiet=quiet))
                attempt = attempt_request(w, req, request_timeout)
                entry = {"job_index": idx, "seed": seed, **attempt}
                resp = attempt.get("response")
                if resp:
                    lf = resp.get("log_file")
                    if lf and Path(lf).exists():
                        sig = log_signature(lf)
                        entry["log_body_sha256"] = sig[0] if sig else None
                        entry["log_body_lines"] = sig[1] if sig else None
                        entry["log_file"] = ctx.rel(Path(lf))
                    try:
                        w.sampler.sample_now()
                    except Exception:
                        pass
                    entry["sampler_current_after_response"] = w.current_rss()
                jobs.append(entry)
                log(f"{name} job {idx} seed={seed} -> {attempt.get('response_outcome') or attempt.get('attempt_result')} "
                    f"wall={attempt.get('wall_seconds')}s")
            try:
                diagnostics_after = _diag_brief(w.diagnostics())
            except Exception as exc:
                diagnostics_after = {"diagnostics_error": f"{type(exc).__name__}: {exc}"}
        shutdown = _safe_shutdown(w)
    finally:
        pass
    session_snap = session.snapshot()

    # Group repeated seeds and compare outcome tuples/log bodies.
    outcomes_by_seed = {}
    logs_by_seed = {}
    for j in jobs:
        seed = j["seed"]
        if j.get("response"):
            outcomes_by_seed.setdefault(str(seed), []).append(response_outcome(j["response"]))
            if j.get("log_body_sha256"):
                logs_by_seed.setdefault(str(seed), []).append(j["log_body_sha256"])
    repeat_analysis = {}
    for seed, outs in outcomes_by_seed.items():
        repeat_analysis[seed] = {
            "occurrences": len(outs),
            "outcomes": outs,
            "all_outcomes_identical": all(same_outcome(outs[0], o) for o in outs),
            "log_hashes": logs_by_seed.get(seed, []),
            "all_log_bodies_identical": len(set(logs_by_seed.get(seed, []))) <= 1,
        }
    distinct_seed_outcomes = {
        seed: (outs[0] if outs else None) for seed, outs in outcomes_by_seed.items()
    }
    record = {
        "experiment": "determinism_sequential",
        "name": name,
        "config": config,
        "mode": "init-once",
        "seeds": list(seeds),
        "quiet": quiet,
        "ready": ready,
        "ready_error": ready_error,
        "jobs": jobs,
        "repeat_analysis": repeat_analysis,
        "distinct_seed_outcomes": distinct_seed_outcomes,
        "diagnostics_after": diagnostics_after,
        "shutdown": shutdown,
        "session": session_snap,
    }
    ctx.append_result(record)
    log(f"{name} repeat flags: " + ", ".join(
        f"seed{s}:outcomes_identical={v['all_outcomes_identical']},logs_identical={v['all_log_bodies_identical']}"
        for s, v in repeat_analysis.items()))
    return record


def suite_soak(ctx):
    """Longer bounded sequential persistent 2p run to observe static slot purge/memory trend."""
    log("suite soak")
    seeds = [1001, 1002, 1003] * 12  # 36 games per worker lifetime
    record = _run_sequential_probe(ctx, "soak2p", "2p", seeds, quiet=True)
    jobs = record.get("jobs", [])
    slot_counts = [(j.get("response") or {}).get("state", {}).get("aitimeout_slots") for j in jobs]
    heap_mb = [round(((j.get("response") or {}).get("state", {}).get("heap_used_bytes") or 0) / MB, 1)
               for j in jobs]
    rss_mb = [(j.get("sampler_current_after_response") or {}).get("rss_mb") for j in jobs]
    record["soak_trend"] = {
        "aitimeout_slots": slot_counts,
        "heap_used_mb": heap_mb,
        "rss_at_responses_mb": rss_mb,
        "min_aitimeout_slots_after_first_game": min([s for s in slot_counts if s is not None], default=None),
        "max_aitimeout_slots": max([s for s in slot_counts if s is not None], default=None),
        "final_aitimeout_slots": slot_counts[-1] if slot_counts else None,
        "max_heap_used_mb": max(heap_mb) if heap_mb else None,
        "final_heap_used_mb": heap_mb[-1] if heap_mb else None,
        "max_rss_at_responses_mb": max([v for v in rss_mb if v is not None], default=None),
        "final_rss_at_responses_mb": rss_mb[-1] if rss_mb else None,
    }
    ctx.append_result({"experiment": "soak_summary", "name": "soak2p", "trend": record["soak_trend"]})
    log(f"soak trend: slots min/max/final={record['soak_trend']['min_aitimeout_slots_after_first_game']}/"
        f"{record['soak_trend']['max_aitimeout_slots']}/{record['soak_trend']['final_aitimeout_slots']} "
        f"heap max/final MB={record['soak_trend']['max_heap_used_mb']}/{record['soak_trend']['final_heap_used_mb']} "
        f"rss max/final MB={record['soak_trend']['max_rss_at_responses_mb']}/{record['soak_trend']['final_rss_at_responses_mb']}")
    return [record]


def suite_determinism(ctx):
    log("suite determinism")
    records = []
    # 1) Sequential persistent 2p with a repeated seed before/after other seeds.
    records.append(_run_sequential_probe(
        ctx, "seq2p", "2p", [1001, 1001, 1002, 1003, 1001, 1001], quiet=False))
    # 2) Repeated production CLI entry point SimulateMatch.simulate in one JVM.
    records.append(_run_sim_call_probe(ctx))
    # 3) Sequential persistent 4p repeat of one seed.
    records.append(_run_sequential_probe(
        ctx, "seq4p", "4p", [2001, 2001], quiet=True))
    return records


def _run_sim_call_probe(ctx):
    """Launch one persistent harness JVM that calls SimulateMatch.simulate repeatedly."""
    name = "repeated-sim-call"
    run_dir = ctx.raw_dir / "logs" / "determinism" / name
    profile_base = run_dir / "profiles"
    session = MeasurementSession()
    w = _start_worker(ctx, "simcall", "sim-call", run_dir, profile_base, session=session)
    try:
        try:
            ready = w.wait_ready(timeout_s=60.0)
            ready_error = None
        except Exception as exc:
            ready = None
            ready_error = f"{type(exc).__name__}: {exc}"
        jobs = []
        if ready is not None:
            for idx, seed in enumerate([1001, 1001, 1002]):
                job_id = f"simcall-{idx}-seed{seed}"
                req = prepare_request(ctx, build_request(
                    job_id, "2p", seed, timeout_seconds=120, quiet=True))
                attempt = attempt_request(w, req, 180.0)
                entry = {"job_index": idx, "seed": seed, **attempt}
                resp = attempt.get("response")
                if resp:
                    try:
                        w.sampler.sample_now()
                    except Exception:
                        pass
                    entry["sampler_current_after_response"] = w.current_rss()
                    lf = resp.get("log_file")
                    if lf and Path(lf).exists():
                        sig = log_signature(lf)
                        entry["log_body_sha256"] = sig[0] if sig else None
                        entry["log_file"] = ctx.rel(Path(lf))
                jobs.append(entry)
                log(f"repeated-sim-call job {idx} seed={seed} -> "
                    f"{attempt.get('response_outcome') or attempt.get('attempt_result')} "
                    f"wall={attempt.get('wall_seconds')}s")
        shutdown = _safe_shutdown(w)
    finally:
        pass
    session_snap = session.snapshot()
    # Identity / heap trajectory extracted for the report.
    def state_of(j):
        resp = j.get("response") or {}
        return resp.get("state") or {}
    states = [state_of(j) for j in jobs]
    identities = {
        "fmodel_reader_identities": [s.get("fmodel_reader_identity") for s in states],
        "magic_db_identities": [s.get("magic_db_identity") for s in states],
        "localizer_identities": [s.get("localizer_identity") for s in states],
        "heap_used_mb": [round(s.get("heap_used_bytes", 0) / MB, 1) if s.get("heap_used_bytes") else None
                         for s in states],
        "game_max_id": [s.get("game_max_id") for s in states],
        "thread_count": [s.get("thread_count") for s in states],
    }
    record = {
        "experiment": "determinism_repeated_sim_call",
        "name": name,
        "config": "2p",
        "mode": "sim-call",
        "note": "Calls production SimulateMatch.simulate(args) repeatedly in one JVM; "
                "each call invokes FModel.initialize(null, null) again.",
        "ready": ready,
        "ready_error": ready_error,
        "jobs": jobs,
        "state_trajectory": identities,
        "distinct_seed_outcomes": {
            str(j["seed"]): response_outcome(j.get("response")) for j in jobs if j.get("response")
        },
        "shutdown": shutdown,
        "session": session_snap,
    }
    ctx.append_result(record)
    log(f"repeated-sim-call identities: {identities}")
    return record


# ---------------------------------------------------------------------------
# failure / cancellation / recovery experiments
# ---------------------------------------------------------------------------

def _start_workers_concurrently(ctx, work_items, profile_base, session=None):
    """work_items: list of (worker_id, mode, run_dir). Returns {id: worker or error}."""
    results = {}

    def launch(worker_id, mode, run_dir):
        try:
            w = PersistentWorkerProc(ctx, worker_id, mode, run_dir, profile_base, session=session)
            w.start()
            results[worker_id] = w
        except Exception as exc:
            results[worker_id] = exc

    threads = []
    for worker_id, mode, run_dir in work_items:
        t = threading.Thread(target=launch, args=(worker_id, mode, run_dir), daemon=True)
        t.start()
        threads.append(t)
    for t in threads:
        t.join()
    return results


def _prepare_ready_workers(ctx, run_dir, worker_ids, session=None, ready_timeout=150.0):
    profile_base = run_dir / "profiles"
    workers = _start_workers_concurrently(
        ctx, [(wid, "init-once", run_dir) for wid in worker_ids], profile_base, session=session)
    info = {}
    for wid in worker_ids:
        w = workers.get(wid)
        if isinstance(w, Exception):
            info[wid] = {"worker": None, "ready": None,
                         "error": f"launch: {type(w).__name__}: {w}"}
            continue
        try:
            ready = w.wait_ready(timeout_s=ready_timeout)
            info[wid] = {"worker": w, "ready": ready, "error": None}
        except Exception as exc:
            info[wid] = {"worker": w, "ready": None,
                         "error": f"{type(exc).__name__}: {exc}"}
            try:
                w.kill_process()
            except Exception:
                pass
    return info


def _scenario_protocol_and_validation(ctx):
    log("failure scenario: protocol_and_validation")
    name = "protocol-validation"
    run_dir = ctx.raw_dir / "logs" / "failures" / name
    info = _prepare_ready_workers(ctx, run_dir, ["w1"])
    w = info["w1"]["worker"]
    attempts = []
    record = {
        "experiment": "failure_protocol_validation",
        "name": name,
        "ready": info["w1"]["ready"],
        "ready_error": info["w1"]["error"],
    }
    if w is None or info["w1"]["ready"] is None:
        record["scenario_error"] = "worker failed to become ready"
        ctx.append_result(record)
        return record
    try:
        # Malformed raw lines.
        for idx, raw_line in enumerate(["this is not json", "[1,2,3]", ""]):
            if raw_line == "":
                continue
            t0 = time.perf_counter()
            try:
                resp = w.send_raw(raw_line, timeout_s=15.0)
                attempts.append({"kind": "malformed_line", "input": raw_line,
                                 "wall_seconds": round(time.perf_counter() - t0, 3),
                                 "response": resp})
            except Exception as exc:
                attempts.append({"kind": "malformed_line", "input": raw_line,
                                 "attempt_result": f"{type(exc).__name__}: {exc}"})
        base = prepare_request(ctx, build_request("valid-0", "2p", 1001))
        # Missing / invalid request fields (worker-side validation).
        bad_requests = [
            ("missing_format", {k: v for k, v in base.items() if k != "format"}),
            ("missing_seed", {k: v for k, v in base.items() if k != "seed"}),
            ("missing_decks", {k: v for k, v in base.items() if k != "decks"}),
            ("empty_decks", {**base, "decks": []}),
            ("zero_timeout", {**base, "job_id": "zero-timeout",
                              "game_config": {**base["game_config"], "timeout_seconds": 0}}),
            ("missing_job_id", {k: v for k, v in base.items() if k != "job_id"}),
        ]
        for label, req in bad_requests:
            req = dict(req)
            req["job_id"] = req.get("job_id", f"bad-{label}")
            if label == "missing_job_id":
                req.pop("job_id", None)
            t0 = time.perf_counter()
            try:
                resp = w.send_raw(json.dumps(req), timeout_s=20.0)
                attempts.append({"kind": "invalid_request", "label": label,
                                 "wall_seconds": round(time.perf_counter() - t0, 3),
                                 "response": resp})
            except Exception as exc:
                attempts.append({"kind": "invalid_request", "label": label,
                                 "attempt_result": f"{type(exc).__name__}: {exc}"})
        # Engine-level failures: invalid deck name, missing deck dir, injected init fault.
        bad_jobs = [
            ("invalid_deck", {**base, "job_id": "invalid-deck",
                              "decks": ["Definitely Not A Real Deck.dck",
                                        "Adaptive Enchantment [C18] [2018].dck"]}),
            ("missing_deck_dir", {**base, "job_id": "missing-dir",
                                  "deck_dir": str(run_dir / "does-not-exist")}),
            ("injected_init_fault", {**base, "job_id": "injected-init-fault",
                                     "fault": "throw_before_game"}),
        ]
        for label, req in bad_jobs:
            req = prepare_request(ctx, req)
            if label == "missing_deck_dir":
                # prepare_request() fills in ctx.deck_dir; override it afterwards so the
                # nonexistent directory actually reaches the worker.
                req["deck_dir"] = str(run_dir / "does-not-exist")
            attempt = attempt_request(w, req, 60.0)
            attempts.append({"kind": "engine_failure", "label": label, **attempt})
        # Healthy follow-up after all rejected/failed jobs.
        follow = attempt_request(w, base, 120.0)
        diagnostics = _diag_brief(w.diagnostics())
        shutdown = _safe_shutdown(w)
    except Exception as exc:
        attempts.append({"kind": "harness_exception",
                         "error": f"{type(exc).__name__}: {exc}",
                         "traceback": traceback.format_exc()[-2000:]})
        follow = None
        diagnostics = None
        shutdown = _safe_shutdown(w)

    all_bad = [a for a in attempts if a.get("kind") in ("malformed_line", "invalid_request", "engine_failure")]
    bad_all_non_success = all(
        (a.get("response") or {}).get("status") == "error"
        and (a.get("response") or {}).get("game_result") is None
        and (a.get("response") or {}).get("winner") is None
        for a in all_bad if a.get("kind") != "harness_exception"
    ) and not any(a.get("kind") == "harness_exception" for a in attempts)
    follow_outcome = (follow or {}).get("response_outcome") if follow else None
    record.update({
        "attempts": attempts,
        "follow_up_valid_job": follow,
        "diagnostics_after": diagnostics,
        "shutdown": shutdown,
        "bad_jobs_all_non_success": bad_all_non_success,
        "follow_up_completed": bool(follow_outcome and follow_outcome.get("status") == "completed"
                                    and follow_outcome.get("game_result") == "win"),
        "worker_healthy_after_failures": bool(follow_outcome and follow_outcome.get("status") == "completed"),
        "worker_alive_after_failures": bool(shutdown and shutdown.get("shutdown_ok")),
    })
    ctx.append_result(record)
    log(f"protocol-validation follow_up={follow_outcome} bad_all_non_success={bad_all_non_success}")
    return record


def _scenario_timeout_behavior(ctx):
    log("failure scenario: timeout_behavior")
    name = "timeout-behavior"
    run_dir = ctx.raw_dir / "logs" / "failures" / name
    info = _prepare_ready_workers(ctx, run_dir, ["w1"])
    w = info["w1"]["worker"]
    record = {
        "experiment": "failure_timeout_behavior",
        "name": name,
        "ready": info["w1"]["ready"],
        "ready_error": info["w1"]["error"],
    }
    if w is None or info["w1"]["ready"] is None:
        record["scenario_error"] = "worker failed to become ready"
        ctx.append_result(record)
        return record
    try:
        timeout_req = prepare_request(ctx, build_request(
            "timeout-1s", "2p", 1001, timeout_seconds=1, quiet=False))
        timeout_attempt = attempt_request(w, timeout_req, 60.0)
        resp = timeout_attempt.get("response")
        if resp and resp.get("log_file") and Path(resp["log_file"]).exists():
            raw_log = Path(resp["log_file"])
            txt = raw_log.read_text(encoding="utf-8", errors="replace")
            record["timeout_job_log_file"] = ctx.rel(raw_log)
            record["timeout_log_tail"] = txt.splitlines()[-25:]
            record["timeout_log_contains_stopping_marker"] = "Stopping slow match as draw" in txt
            record["timeout_log_contains_both_players_won"] = (
                "has won because all opponents have lost" in txt
                and txt.count("has won because all opponents have lost") >= 2)
        try:
            w.sampler.sample_now()
        except Exception:
            pass
        rss_after_timeout = w.current_rss()
        diag_after_timeout = _diag_brief(w.diagnostics())

        # Immediate follow-up and delayed follow-up with the same seed.
        follow1 = attempt_request(w, prepare_request(ctx, build_request(
            "after-timeout-1", "2p", 1001, timeout_seconds=120, quiet=True)), 120.0)
        follow2 = attempt_request(w, prepare_request(ctx, build_request(
            "after-timeout-2", "2p", 1001, timeout_seconds=120, quiet=True)), 120.0)
        after_jobs = [follow1, follow2]
        # Also exercise a different seed in the same worker.
        diag_after = _diag_brief(w.diagnostics())
        shutdown = _safe_shutdown(w)
    except Exception as exc:
        timeout_attempt = timeout_attempt if "timeout_attempt" in locals() else None
        after_jobs = []
        diag_after_timeout = None
        diag_after = None
        rss_after_timeout = None
        record["harness_exception"] = f"{type(exc).__name__}: {exc}"
        record["traceback"] = traceback.format_exc()[-2000:]
        shutdown = _safe_shutdown(w)

    f_out = [j.get("response_outcome") for j in after_jobs if j.get("response")]
    record.update({
        "timeout_seconds": 1,
        "timeout_job_attempt": timeout_attempt,
        "rss_after_timeout": rss_after_timeout,
        "diagnostics_after_timeout": diag_after_timeout,
        "follow_up_jobs": after_jobs,
        "diagnostics_after_followups": diag_after,
        "shutdown": shutdown,
        "timeout_job_classified_as_success": bool(
            timeout_attempt and timeout_attempt.get("response")
            and (timeout_attempt["response"].get("status") == "completed")),
        "follow_ups_completed": all(
            o and o.get("status") == "completed" for o in f_out) if f_out else False,
        "follow_ups_match_each_other": bool(
            len(f_out) == 2 and same_outcome(f_out[0], f_out[1])),
    })
    ctx.append_result(record)
    log(f"timeout-behavior timeout outcome={record['timeout_job_attempt'].get('response_outcome') if record['timeout_job_attempt'] else None} "
        f"followups={f_out}")
    return record


def _scenario_supervisor_hang(ctx):
    log("failure scenario: supervisor_hang_and_replacement")
    name = "supervisor-hang"
    run_dir = ctx.raw_dir / "logs" / "failures" / name
    info = _prepare_ready_workers(ctx, run_dir, ["w1", "w2"])
    w1, w2 = info["w1"]["worker"], info["w2"]["worker"]
    record = {
        "experiment": "failure_supervisor_hang",
        "name": name,
        "ready": {"w1": info["w1"]["ready"], "w2": info["w2"]["ready"]},
        "ready_errors": {"w1": info["w1"]["error"], "w2": info["w2"]["error"]},
    }
    if not (w1 and w2 and info["w1"]["ready"] and info["w2"]["ready"]):
        record["scenario_error"] = "workers failed to become ready"
        for w in (w1, w2):
            if w:
                _safe_shutdown(w)
        ctx.append_result(record)
        return record
    other_holder = {}

    def run_other():
        other_holder["first"] = attempt_request(w2, prepare_request(ctx, build_request(
            "w2-valid-1", "2p", 1001, timeout_seconds=120, quiet=True)), 120.0)
        other_holder["second"] = attempt_request(w2, prepare_request(ctx, build_request(
            "w2-valid-2", "2p", 1001, timeout_seconds=120, quiet=True)), 120.0)

    t_other = threading.Thread(target=run_other, daemon=True)
    t_other.start()
    time.sleep(0.2)  # overlap the hang attempt with the healthy worker's game
    hang_req = prepare_request(ctx, build_request(
        "hang-sleep", "2p", 1001, timeout_seconds=120, quiet=True,
        fault="sleep_before_game", fault_ms=60000))
    hang_attempt = attempt_request(w1, hang_req, 2.0)
    # Supervisor-side timeout: cancel/kill the hung worker; never mark job as game result.
    w1.kill_process()
    w1_exit = w1.exit_code
    w1_sampler = slim_sampler(getattr(w1, "sampler_summary", None))
    t_other.join(timeout=150.0)
    try:
        w2_after = _diag_brief(w2.diagnostics())
    except Exception as exc:
        w2_after = {"diagnostics_error": f"{type(exc).__name__}: {exc}"}
    w2_shutdown = _safe_shutdown(w2)

    # Replacement worker for the killed slot.
    repl_info = _prepare_ready_workers(ctx, run_dir, ["w1-replacement"])
    wr = repl_info["w1-replacement"]["worker"]
    repl_job = None
    if wr and repl_info["w1-replacement"]["ready"]:
        repl_job = attempt_request(wr, prepare_request(ctx, build_request(
            "w1-replacement-valid", "2p", 1001, timeout_seconds=120, quiet=True)), 120.0)
        repl_shutdown = _safe_shutdown(wr)
    else:
        repl_shutdown = None
        if wr:
            _safe_shutdown(wr)
    other_out = [other_holder.get("first", {}).get("response_outcome"),
                 other_holder.get("second", {}).get("response_outcome")]
    record.update({
        "hang_job_attempt": hang_attempt,
        "hang_job_supervisor_outcome": "supervisor_timeout_worker_killed",
        "killed_worker_exit_code": w1_exit,
        "killed_worker_sampler": w1_sampler,
        "other_worker_jobs": [other_holder.get("first"), other_holder.get("second")],
        "other_worker_diagnostics_after": w2_after,
        "other_worker_shutdown": w2_shutdown,
        "replacement_ready": repl_info["w1-replacement"]["ready"],
        "replacement_ready_error": repl_info["w1-replacement"]["error"],
        "replacement_job": repl_job,
        "replacement_shutdown": repl_shutdown,
        "hang_job_marked_success": False if hang_attempt.get("attempt_result") != "response"
        else hang_attempt["response"].get("status") == "completed",
        "other_worker_unaffected": bool(
            other_out[0] and other_out[0].get("status") == "completed"
            and other_out[1] and other_out[1].get("status") == "completed"
            and same_outcome(other_out[0], other_out[1])),
        "replacement_clean": bool(
            repl_job and (repl_job.get("response_outcome") or {}).get("status") == "completed"),
    })
    ctx.append_result(record)
    log(f"supervisor-hang hang_result={hang_attempt.get('attempt_result')} "
        f"other={other_out} replacement={repl_job.get('response_outcome') if repl_job else None}")
    return record


def _scenario_exit_after_completed_game(ctx):
    log("failure scenario: worker_exits_after_completed_game")
    name = "exit-after-game"
    run_dir = ctx.raw_dir / "logs" / "failures" / name
    info = _prepare_ready_workers(ctx, run_dir, ["w1"])
    w1 = info["w1"]["worker"]
    record = {
        "experiment": "failure_exit_after_completed_game",
        "name": name,
        "ready": info["w1"]["ready"],
        "ready_error": info["w1"]["error"],
    }
    if not (w1 and info["w1"]["ready"]):
        record["scenario_error"] = "worker failed to become ready"
        if w1:
            _safe_shutdown(w1)
        ctx.append_result(record)
        return record
    job_req = prepare_request(ctx, build_request(
        "lose-result", "2p", 1001, timeout_seconds=120, quiet=False,
        fault="exit_after_game_before_response"))
    attempt = attempt_request(w1, job_req, 90.0)
    # Reap / finalize the already-exited process handle and sampler.
    w1.kill_process()
    w1_exit = w1.exit_code
    w1_sampler = slim_sampler(getattr(w1, "sampler_summary", None))
    orphan_log = w1.job_log_dir / "lose-result.log"
    orphan_text = orphan_log.read_text(encoding="utf-8", errors="replace") if orphan_log.exists() else ""
    orphan_result_lines = [ln.strip() for ln in orphan_text.splitlines() if "Game Result:" in ln]

    repl_info = _prepare_ready_workers(ctx, run_dir, ["w1-replacement"])
    wr = repl_info["w1-replacement"]["worker"]
    repl_job = None
    if wr and repl_info["w1-replacement"]["ready"]:
        repl_job = attempt_request(wr, prepare_request(ctx, build_request(
            "replacement-valid", "2p", 1001, timeout_seconds=120, quiet=True)), 120.0)
        repl_shutdown = _safe_shutdown(wr)
    else:
        repl_shutdown = None
        if wr:
            _safe_shutdown(wr)
    record.update({
        "job_attempt": attempt,
        "killed_worker_exit_code": w1_exit,
        "killed_worker_sampler": w1_sampler,
        "orphan_job_log_exists": orphan_log.exists(),
        "orphan_job_log": ctx.rel(orphan_log),
        "orphan_job_log_contains_game_result": bool(orphan_result_lines),
        "orphan_job_log_game_result_lines": orphan_result_lines,
        "supervisor_reported_result": attempt.get("response_outcome"),
        "supervisor_marked_success": False,
        "replacement_ready": repl_info["w1-replacement"]["ready"],
        "replacement_ready_error": repl_info["w1-replacement"]["error"],
        "replacement_job": repl_job,
        "replacement_shutdown": repl_shutdown,
        "replacement_clean": bool(
            repl_job and (repl_job.get("response_outcome") or {}).get("status") == "completed"),
    })
    ctx.append_result(record)
    log(f"exit-after-game attempt={attempt.get('attempt_result')} exit={attempt.get('exit_code')} "
        f"orphan_has_result={bool(orphan_result_lines)} replacement="
        f"{repl_job.get('response_outcome') if repl_job else None}")
    return record


def _scenario_crash_and_cancel_isolation(ctx):
    log("failure scenario: crash_and_cancel_isolation")
    name = "crash-cancel-isolation"
    run_dir = ctx.raw_dir / "logs" / "failures" / name
    info = _prepare_ready_workers(ctx, run_dir, ["A", "B"])
    wa, wb = info["A"]["worker"], info["B"]["worker"]
    record = {
        "experiment": "failure_crash_and_cancel_isolation",
        "name": name,
        "ready": {"A": info["A"]["ready"], "B": info["B"]["ready"]},
        "ready_errors": {"A": info["A"]["error"], "B": info["B"]["error"]},
    }
    if not (wa and wb and info["A"]["ready"] and info["B"]["ready"]):
        record["scenario_error"] = "workers failed to become ready"
        for w in (wa, wb):
            if w:
                _safe_shutdown(w)
        ctx.append_result(record)
        return record

    # Phase 1: worker A exits during game (halt 23); worker B completes valid game.
    holder = {}

    def a_crash():
        holder["a_crash"] = attempt_request(wa, prepare_request(ctx, build_request(
            "a-crash-during-game", "2p", 1001, timeout_seconds=120, quiet=True,
            fault="exit_during_game_after_ms", fault_ms=1200)), 90.0)

    def b_game1():
        holder["b_game1"] = attempt_request(wb, prepare_request(ctx, build_request(
            "b-valid-during-crash", "2p", 1001, timeout_seconds=120, quiet=True)), 120.0)

    t_a = threading.Thread(target=a_crash, daemon=True)
    t_b = threading.Thread(target=b_game1, daemon=True)
    t_a.start()
    time.sleep(0.2)
    t_b.start()
    t_a.join(timeout=120.0)
    t_b.join(timeout=150.0)
    wa.kill_process()
    a_crash_exit = wa.exit_code
    a_crash_sampler = slim_sampler(getattr(wa, "sampler_summary", None))
    try:
        b_diag_after_crash = _diag_brief(wb.diagnostics())
    except Exception as exc:
        b_diag_after_crash = {"diagnostics_error": f"{type(exc).__name__}: {exc}"}

    # Phase 2: replacement A2 starts, then A2 runs a 4p game and is cancelled at 2s.
    a2_info = _prepare_ready_workers(ctx, run_dir, ["A-replacement-1"])
    wa2 = a2_info["A-replacement-1"]["worker"]
    phase2 = {}
    if wa2 and a2_info["A-replacement-1"]["ready"]:
        started = threading.Event()

        def a2_long():
            started.set()
            phase2["a2_cancelled_job"] = attempt_request(wa2, prepare_request(ctx, build_request(
                "a2-long-4p-cancelled", "4p", 2001, timeout_seconds=120, quiet=True)), 120.0)

        def b_game2():
            # small delay so A2 is actually executing its game when cancelled
            time.sleep(0.5)
            phase2["b_during_cancel"] = attempt_request(wb, prepare_request(ctx, build_request(
                "b-valid-during-cancel", "2p", 1002, timeout_seconds=120, quiet=True)), 120.0)

        t_a2 = threading.Thread(target=a2_long, daemon=True)
        t_b2 = threading.Thread(target=b_game2, daemon=True)
        t_a2.start()
        started.wait(timeout=5.0)
        t_b2.start()
        time.sleep(2.0)
        wa2.kill_process()
        a2_cancel_exit = wa2.exit_code
        t_a2.join(timeout=30.0)
        t_b2.join(timeout=150.0)
        phase2["a2_cancelled_job_attempt"] = phase2.get("a2_cancelled_job")
        phase2["cancelled_job_supervisor_outcome"] = "cancelled_by_supervisor_worker_killed"
        phase2["a2_exit_code"] = a2_cancel_exit
        phase2["a2_sampler"] = slim_sampler(getattr(wa2, "sampler_summary", None))
        phase2["b_during_cancel_attempt"] = phase2.get("b_during_cancel")
        phase2["a2_ready_seconds"] = wa2.ready_seconds
        try:
            phase2["b_diag_after_cancel"] = _diag_brief(wb.diagnostics())
        except Exception as exc:
            phase2["b_diag_after_cancel"] = {"diagnostics_error": f"{type(exc).__name__}: {exc}"}
    else:
        phase2["error"] = a2_info["A-replacement-1"]["error"] or "not ready"
        if wa2:
            _safe_shutdown(wa2)
    wb_shutdown = _safe_shutdown(wb)

    # Phase 3: fresh replacement A3 after the cancellation; runs a clean valid game.
    a3_info = _prepare_ready_workers(ctx, run_dir, ["A-replacement-2"])
    wa3 = a3_info["A-replacement-2"]["worker"]
    a3_job = None
    if wa3 and a3_info["A-replacement-2"]["ready"]:
        a3_job = attempt_request(wa3, prepare_request(ctx, build_request(
            "a3-replacement-valid", "2p", 1001, timeout_seconds=120, quiet=True)), 120.0)
        a3_shutdown = _safe_shutdown(wa3)
    else:
        a3_shutdown = None
        if wa3:
            _safe_shutdown(wa3)

    a_crash_out = (holder.get("a_crash") or {}).get("response_outcome")
    b1_out = (holder.get("b_game1") or {}).get("response_outcome")
    b2_out = ((phase2.get("b_during_cancel") or {}).get("response_outcome"))
    a3_out = (a3_job or {}).get("response_outcome")
    record.update({
        "crash_phase": {
            "a_crash_attempt": holder.get("a_crash"),
            "a_crash_exit_code": a_crash_exit,
            "a_crash_sampler": a_crash_sampler,
            "b_valid_job_during_crash": holder.get("b_game1"),
            "b_diagnostics_after_crash": b_diag_after_crash,
            "crash_job_marked_success": bool(a_crash_out and a_crash_out.get("status") == "completed"),
            "b_completed_during_crash": bool(b1_out and b1_out.get("status") == "completed"),
        },
        "cancel_phase": {
            "a2_replacement_ready": a2_info["A-replacement-1"]["ready"],
            "a2_replacement_ready_error": a2_info["A-replacement-1"]["error"],
            **phase2,
            "cancelled_job_marked_success": bool(
                ((phase2.get("a2_cancelled_job_attempt") or {}).get("response_outcome") or {})
                .get("status") == "completed"),
            "b_completed_during_cancel": bool(b2_out and b2_out.get("status") == "completed"),
        },
        "post_cancel_replacement": {
            "a3_ready": a3_info["A-replacement-2"]["ready"],
            "a3_ready_error": a3_info["A-replacement-2"]["error"],
            "a3_job": a3_job,
            "a3_shutdown": a3_shutdown,
            "a3_completed": bool(a3_out and a3_out.get("status") == "completed"),
        },
        "b_shutdown": wb_shutdown,
    })
    ctx.append_result(record)
    log(f"crash-cancel crash_result={(holder.get('a_crash') or {}).get('attempt_result')} "
        f"b1={b1_out} a2_ready={a2_info['A-replacement-1']['ready']} "
        f"b2_cancel={b2_out} a3={a3_out}")
    return record


FAILURE_SCENARIOS = {
    "protocol-validation": _scenario_protocol_and_validation,
    "timeout-behavior": _scenario_timeout_behavior,
    "supervisor-hang": _scenario_supervisor_hang,
    "exit-after-game": _scenario_exit_after_completed_game,
    "crash-cancel-isolation": _scenario_crash_and_cancel_isolation,
}


def suite_failures(ctx, only=None):
    log("suite failures" + (f" only={only}" if only else ""))
    records = []
    for name, fn in FAILURE_SCENARIOS.items():
        if only and name != only:
            continue
        try:
            records.append(fn(ctx))
        except Exception as exc:
            rec = {
                "experiment": f"failure_{name.replace('-', '_')}_scenario_error",
                "scenario": name,
                "scenario_error": f"{type(exc).__name__}: {exc}",
                "traceback": traceback.format_exc()[-3000:],
            }
            ctx.append_result(rec)
            records.append(rec)
            log(f"{name} raised: {exc}")
    return records


# ---------------------------------------------------------------------------
# fresh-JVM and persistent measurements
# ---------------------------------------------------------------------------

def suite_fresh(ctx, config, trials):
    log(f"suite fresh-{config} trials={trials}")
    records = []
    base_seed = 1001 if config == "2p" else 2001
    for trial in range(1, trials + 1):
        seed = base_seed + (trial - 1)
        for n_workers in (1, 2, 4):
            run_name = f"fresh-{config}-t{trial}-seed{seed}-w{n_workers}"
            log(f"starting {run_name}")
            run_dir = ctx.raw_dir / "logs" / "measure" / run_name
            profile_base = run_dir / "profiles"
            session = MeasurementSession()
            session.t0 = time.perf_counter()
            worker_records = {}
            threads = []

            def worker_thread(idx):
                wid = f"w{idx + 1}"
                try:
                    rec = run_fresh_cli(ctx, run_dir, profile_base, config, seed, worker_id=wid,
                                        timeout_seconds=120, session=session)
                except Exception as exc:
                    rec = {
                        "experiment": "fresh_cli", "config": config, "seed": seed,
                        "worker_id": wid, "worker_error": f"{type(exc).__name__}: {exc}",
                        "traceback": traceback.format_exc()[-2000:], "completed": False,
                    }
                worker_records[wid] = rec

            for idx in range(n_workers):
                t = threading.Thread(target=worker_thread, args=(idx,), daemon=True)
                threads.append(t)
            for t in threads:
                t.start()
            for t in threads:
                t.join()
            group_wall = time.perf_counter() - session.t0
            workers_detail = []
            for wid in sorted(worker_records):
                r = dict(worker_records[wid])
                if isinstance(r.get("sampler"), dict):
                    r["sampler"] = slim_sampler(r["sampler"])
                workers_detail.append(r)
            games = [r.get("game_result_line") for r in workers_detail if r.get("game_result_line")]
            completed = sum(1 for r in workers_detail if r.get("completed"))
            timeouts = sum(1 for r in workers_detail if r.get("timeout"))
            failed = n_workers - completed
            record = {
                "experiment": "measure_fresh",
                "config": config,
                "workers": n_workers,
                "trial": trial,
                "seed": seed,
                "group_wall_seconds": round(group_wall, 3),
                "completed_games": completed,
                "failed_games": failed,
                "timeout_games": timeouts,
                "observed_games_per_hour": round(completed / group_wall * 3600.0, 3) if group_wall > 0 else None,
                "session": session.snapshot(),
                "workers_detail": workers_detail,
            }
            ctx.append_result(record)
            records.append(record)
            log(f"done {run_name}: wall={record['group_wall_seconds']}s completed={completed}/{n_workers} "
                f"games_per_hour={record['observed_games_per_hour']} "
                f"peak_total_rss_mb={record['session']['peak_total_rss_mb']}")
    return records


def persistent_seed_sequence(config, trial, k):
    base = (1001 if config == "2p" else 2001) + (trial - 1)
    if config == "2p":
        return [base + (j % 2) for j in range(k)]
    return [base + j for j in range(k)]


def suite_persistent(ctx, config, trials):
    log(f"suite persistent-{config} trials={trials}")
    records = []
    for trial in range(1, trials + 1):
        for n_workers in (1, 2, 4):
            k = PERSISTENT_K[(config, n_workers)]
            seeds = persistent_seed_sequence(config, trial, k)
            run_name = f"persistent-{config}-t{trial}-w{n_workers}-k{k}"
            log(f"starting {run_name} seeds_per_worker={seeds}")
            run_dir = ctx.raw_dir / "logs" / "measure" / run_name
            profile_base = run_dir / "profiles"
            session = MeasurementSession()
            session.t0 = time.perf_counter()
            barrier = threading.Barrier(n_workers)
            worker_results = {}
            barrier_times = []
            lock = threading.Lock()

            def worker_thread(idx):
                wid = f"w{idx + 1}"
                w = None
                result = {
                    "worker_id": wid,
                    "launched": False,
                    "ready_seconds": None,
                    "ready": None,
                    "ready_error": None,
                    "jobs": [],
                    "shutdown": None,
                }
                try:
                    w = PersistentWorkerProc(ctx, wid, "init-once", run_dir, profile_base, session=session)
                    w.start()
                    result["launched"] = True
                    try:
                        ready = w.wait_ready(timeout_s=180.0)
                        result["ready"] = ready
                        result["ready_seconds"] = w.ready_seconds
                    except Exception as exc:
                        result["ready_error"] = f"{type(exc).__name__}: {exc}"
                        w.kill_process()
                        result["sampler"] = slim_sampler(getattr(w, "sampler_summary", None))
                        try:
                            barrier.abort()
                        except Exception:
                            pass
                        worker_results[wid] = result
                        return
                    # Synchronize game start across workers after all are initialized.
                    try:
                        barrier.wait(timeout=180.0)
                    except threading.BrokenBarrierError as exc:
                        result["barrier_error"] = f"BrokenBarrierError: {exc}"
                        result["shutdown"] = _safe_shutdown(w)
                        result["sampler"] = slim_sampler(getattr(w, "sampler_summary", None))
                        worker_results[wid] = result
                        return
                    t_barrier = time.perf_counter()
                    try:
                        w.sampler.sample_now()
                    except Exception:
                        pass
                    result["rss_after_init_mb"] = w.current_rss().get("rss_mb")
                    result["t_barrier_rel"] = round(t_barrier - session.t0, 4)
                    with lock:
                        barrier_times.append(t_barrier)
                    for j, seed in enumerate(seeds):
                        job_id = f"{wid}-t{trial}-j{j}-seed{seed}"
                        req = prepare_request(ctx, build_request(
                            job_id, config, seed, timeout_seconds=120, quiet=True))
                        attempt = attempt_request(w, req, 180.0)
                        entry = {"worker_id": wid, "job_index": j, "seed": seed,
                                 "t_start_rel": round(time.perf_counter() - session.t0, 3),
                                 **attempt}
                        resp = attempt.get("response")
                        if resp:
                            try:
                                w.sampler.sample_now()
                            except Exception:
                                pass
                            entry["sampler_current_after_response"] = w.current_rss()
                            entry["rss_after_response_mb"] = entry["sampler_current_after_response"].get("rss_mb")
                            entry["heap_used_mb_after_response"] = round(
                                (resp.get("state") or {}).get("heap_used_bytes", 0) / MB, 1)
                        entry["t_end_rel"] = round(time.perf_counter() - session.t0, 3)
                        result["jobs"].append(entry)
                        log(f"{run_name} {wid} job{j} seed={seed} -> "
                            f"{attempt.get('response_outcome') or attempt.get('attempt_result')} "
                            f"wall={attempt.get('wall_seconds')}s")
                        if attempt.get("attempt_result") in ("worker_exited", "supervisor_timeout",
                                                             "protocol_error"):
                            break
                    try:
                        result["diagnostics"] = _diag_brief(w.diagnostics())
                    except Exception as exc:
                        result["diagnostics_error"] = f"{type(exc).__name__}: {exc}"
                    result["shutdown"] = _safe_shutdown(w)
                    result["sampler"] = slim_sampler(getattr(w, "sampler_summary", None))
                except Exception as exc:
                    result["worker_error"] = f"{type(exc).__name__}: {exc}"
                    result["traceback"] = traceback.format_exc()[-2000:]
                    if w is not None:
                        result["shutdown"] = _safe_shutdown(w)
                finally:
                    worker_results[wid] = result

            threads = []
            for idx in range(n_workers):
                t = threading.Thread(target=worker_thread, args=(idx,), daemon=True)
                threads.append(t)
            for t in threads:
                t.start()
            for t in threads:
                t.join()
            group_wall = time.perf_counter() - session.t0
            workers_detail = [worker_results[wid] for wid in sorted(worker_results, key=lambda s: int(s[1:]))]
            all_jobs = []
            for wd in workers_detail:
                for j in wd.get("jobs", []):
                    jj = dict(j)
                    jj["worker_id"] = wd["worker_id"]
                    all_jobs.append(jj)
            completed_jobs = [j for j in all_jobs if j.get("attempt_result") == "response"
                              and (j.get("response_outcome") or {}).get("status") == "completed"
                              and (j.get("response_outcome") or {}).get("execution_status") == "completed_game"]
            failed_jobs = len(all_jobs) - len(completed_jobs)
            timeouts = sum(1 for j in all_jobs
                           if (j.get("response_outcome") or {}).get("timeout_draw") is True
                           or (j.get("response_outcome") or {}).get("game_result") == "timeout_draw")
            steady_start = max(barrier_times) if barrier_times else None
            response_ends = [j["t_end_rel"] for j in all_jobs if j.get("attempt_result") == "response"]
            steady_window = None
            if steady_start is not None and len(response_ends) == len(all_jobs) and response_ends:
                steady_window = max(response_ends) - (steady_start - session.t0)
            game_ms = [(j.get("response_outcome") or {}).get("game_ms") for j in completed_jobs]
            request_walls = [j.get("wall_seconds") for j in completed_jobs]
            sequential_same_seed_pairs = []
            by_worker_seq = {}
            for wd in workers_detail:
                for j in wd.get("jobs", []):
                    if j.get("attempt_result") == "response":
                        by_worker_seq.setdefault(wd["worker_id"], []).append(
                            (j["seed"], response_outcome(j["response"]), j.get("response_outcome")))
            record = {
                "experiment": "measure_persistent",
                "config": config,
                "workers": n_workers,
                "trial": trial,
                "games_per_worker": k,
                "total_requested_games": n_workers * k,
                "seeds_per_worker": seeds,
                "group_wall_seconds": round(group_wall, 3),
                "steady_window_seconds_derived": round(steady_window, 3) if steady_window is not None else None,
                "completed_games": len(completed_jobs),
                "failed_games": failed_jobs,
                "timeout_games": timeouts,
                "observed_games_per_hour_including_startup": round(
                    len(completed_jobs) / group_wall * 3600.0, 3) if group_wall > 0 else None,
                "steady_state_games_per_hour_derived": (
                    round(len(completed_jobs) / steady_window * 3600.0, 3)
                    if steady_window and steady_window > 0 else None),
                "game_ms_stats": stats(game_ms),
                "request_wall_stats": stats(request_walls),
                "session": session.snapshot(),
                "workers_detail": workers_detail,
            }
            ctx.append_result(record)
            records.append(record)
            log(f"done {run_name}: wall={record['group_wall_seconds']}s "
                f"completed={len(completed_jobs)}/{n_workers * k} "
                f"games_per_hour_incl_startup={record['observed_games_per_hour_including_startup']} "
                f"steady_gph={record['steady_state_games_per_hour_derived']} "
                f"peak_total_rss_mb={record['session']['peak_total_rss_mb']}")
    return records


# ---------------------------------------------------------------------------
# CLI
# ---------------------------------------------------------------------------

def resolve_java(java_arg, javac_arg):
    if java_arg:
        java_exe = Path(java_arg)
    else:
        candidates = [
            Path(r"C:\Program Files\BellSoft\LibericaJDK-17\bin\java.exe"),
            Path(os.environ.get("JAVA_HOME", "")) / "bin" / "java.exe",
        ]
        java_exe = next((p for p in candidates if p.exists()), None)
        if java_exe is None:
            import shutil
            found = shutil.which("java")
            if found:
                java_exe = Path(found)
    if javac_arg:
        javac_exe = Path(javac_arg)
    else:
        javac_exe = java_exe.parent / "javac.exe" if java_exe else None
        if javac_exe is not None and not javac_exe.exists():
            import shutil
            found = shutil.which("javac")
            if found:
                javac_exe = Path(found)
    if java_exe is None or not java_exe.exists():
        raise FileNotFoundError(f"java executable not found: {java_exe}")
    if javac_exe is None or not javac_exe.exists():
        raise FileNotFoundError(f"javac executable not found: {javac_exe}")
    return java_exe, javac_exe


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo-root", type=Path, default=DEFAULT_REPO_ROOT)
    parser.add_argument("--raw-dir", type=Path, default=None)
    parser.add_argument("--jar", type=Path, default=None)
    parser.add_argument("--java", default=None)
    parser.add_argument("--javac", default=None)
    parser.add_argument("--classes-dir", type=Path, default=None)
    parser.add_argument("--suite", required=True, choices=[
        "selftest", "determinism", "soak", "failures",
        "fresh-2p", "fresh-4p", "persistent-2p", "persistent-4p",
        "measurement", "all",
    ])
    parser.add_argument("--trials-fresh-2p", type=int, default=3)
    parser.add_argument("--trials-fresh-4p", type=int, default=2)
    parser.add_argument("--trials-persist-2p", type=int, default=2)
    parser.add_argument("--trials-persist-4p", type=int, default=2)
    parser.add_argument("--skip-compile", action="store_true")
    parser.add_argument("--only-scenario", choices=list(FAILURE_SCENARIOS), default=None,
                        help="Run only this failure scenario (with --suite failures).")
    args = parser.parse_args(argv)

    repo_root = args.repo_root.resolve()
    raw_dir = (args.raw_dir or (repo_root / "docs" / "benchmarks" / "m0.5.3" / "raw")).resolve()
    jar_path = (args.jar or (repo_root / "forge-gui-desktop" / "target" /
                             "forge-gui-desktop-2.0.17-SNAPSHOT-jar-with-dependencies.jar")).resolve()
    if not jar_path.exists():
        raise FileNotFoundError(f"build jar not found: {jar_path}")
    java_exe, javac_exe = resolve_java(args.java, args.javac)
    classes_dir = (args.classes_dir or (Path(tempfile.gettempdir()) / "gf-m053-worker-classes")).resolve()
    ctx = HarnessContext(repo_root, raw_dir, java_exe, javac_exe, jar_path, classes_dir)
    compile_info = {"skipped": True} if args.skip_compile else ctx.ensure_worker_compiled()
    meta = ctx.metadata({
        "last_invocation_argv": [str(x) for x in (argv if argv is not None else sys.argv[1:])],
        "harness_worker_compile": compile_info,
        "classes_dir": str(classes_dir),
        "suite": args.suite,
        "only_scenario": args.only_scenario,
        "persistent_games_per_worker": {f"{c}-w{w}": k for (c, w), k in PERSISTENT_K.items()},
        "baseline_note": EXPECTED_BASELINE_NOTE,
        "classifier_note": "PersistentWorker.classify is experimental harness code; sees only engine "
                           "stdout captured per job. Develop build lacks PR #6/#8 exit-code/result plumbing.",
    })
    meta_path = raw_dir / "metadata.json"
    if meta_path.exists():
        try:
            old = json.loads(meta_path.read_text(encoding="utf-8"))
            invocations = old.get("invocations", [])
            invocations.append({"utc": utc_now(), "suite": args.suite,
                                "argv": meta["last_invocation_argv"]})
            meta["invocations"] = invocations[-30:]
            meta["schema"] = old.get("schema", meta["schema"])
        except Exception:
            meta["invocations"] = [{"utc": utc_now(), "suite": args.suite,
                                    "argv": meta["last_invocation_argv"]}]
    else:
        meta["invocations"] = [{"utc": utc_now(), "suite": args.suite,
                                "argv": meta["last_invocation_argv"]}]
    meta_path.write_text(json.dumps(meta, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")

    suite = args.suite
    if suite == "selftest":
        suite_selftest(ctx)
    elif suite == "determinism":
        suite_determinism(ctx)
    elif suite == "soak":
        suite_soak(ctx)
    elif suite == "failures":
        suite_failures(ctx, only=args.only_scenario)
    elif suite == "fresh-2p":
        suite_fresh(ctx, "2p", args.trials_fresh_2p)
    elif suite == "fresh-4p":
        suite_fresh(ctx, "4p", args.trials_fresh_4p)
    elif suite == "persistent-2p":
        suite_persistent(ctx, "2p", args.trials_persist_2p)
    elif suite == "persistent-4p":
        suite_persistent(ctx, "4p", args.trials_persist_4p)
    elif suite == "measurement":
        suite_fresh(ctx, "2p", args.trials_fresh_2p)
        suite_fresh(ctx, "4p", args.trials_fresh_4p)
        suite_persistent(ctx, "2p", args.trials_persist_2p)
        suite_persistent(ctx, "4p", args.trials_persist_4p)
    elif suite == "all":
        suite_selftest(ctx)
        suite_determinism(ctx)
        suite_soak(ctx)
        suite_failures(ctx)
        suite_fresh(ctx, "2p", args.trials_fresh_2p)
        suite_fresh(ctx, "4p", args.trials_fresh_4p)
        suite_persistent(ctx, "2p", args.trials_persist_2p)
        suite_persistent(ctx, "4p", args.trials_persist_4p)

    # Post-process: redact local absolute paths from raw logs/protocol files.
    try:
        ctx.sanitize_tree()
    except Exception as exc:
        log(f"sanitize_tree error: {exc}")
    log(f"suite {suite} complete; results={ctx.results_path}")


if __name__ == "__main__":
    main()
