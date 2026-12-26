#!/usr/bin/env python3
"""Aggregate M0.5.3 raw results into summary.json / summary.md.

Reads <raw-dir>/results.jsonl written by run_experiments.py. Only performs
arithmetic on measured harness records; derived fields are labeled "_derived".
"""

import argparse
import json
import math
import statistics
from collections import Counter, defaultdict
from pathlib import Path


def describe(values):
    vals = [float(v) for v in values if isinstance(v, (int, float)) and not isinstance(v, bool)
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
    out["stdev"] = round(statistics.stdev(vals), 3) if len(vals) > 1 else None
    return out


def read_records(path):
    records = []
    for line in Path(path).read_text(encoding="utf-8", errors="replace").splitlines():
        line = line.strip()
        if not line:
            continue
        try:
            records.append(json.loads(line))
        except Exception as exc:
            print(f"warning: skipping unparseable result line: {exc}")
    return records


def outcome_sig(out):
    if not out:
        return None
    return (
        out.get("status"), out.get("execution_status"), out.get("game_result"),
        out.get("winner"), out.get("draw"), out.get("timeout_draw"), out.get("turn"),
    )


def normalized_log(path):
    """Hash job log lines excluding wall-clock dependent lines."""
    p = Path(path)
    if not p.exists():
        return None, None
    import hashlib
    lines = [ln.strip() for ln in p.read_text(encoding="utf-8", errors="replace").splitlines()
             if ln.strip() and "Game Result:" not in ln and "Match Duration" not in ln]
    return hashlib.sha256("\n".join(lines).encode("utf-8")).hexdigest().upper(), len(lines)


def summarize_determinism(records, raw_dir=None):
    seq = [r for r in records if r.get("experiment") == "determinism_sequential"]
    sim = [r for r in records if r.get("experiment") == "determinism_repeated_sim_call"]
    out = {"sequential": [], "repeated_sim_call": None}
    for r in seq:
        jobs = []
        norm_by_seed = defaultdict(list)
        for j in r.get("jobs", []):
            resp = j.get("response") or {}
            lf = j.get("log_file")
            if lf and raw_dir is not None:
                nh, nl = normalized_log(Path(raw_dir) / lf)
            else:
                nh, nl = None, None
            if nh is not None:
                norm_by_seed[j.get("seed")].append(nh)
            jobs.append({
                "job_index": j.get("job_index"),
                "seed": j.get("seed"),
                "attempt_result": j.get("attempt_result"),
                "wall_seconds": j.get("wall_seconds"),
                "outcome": j.get("response_outcome"),
                "game_ms": (j.get("response_outcome") or {}).get("game_ms"),
                "turn": (j.get("response_outcome") or {}).get("turn"),
                "log_file": lf,
                "log_body_sha256": j.get("log_body_sha256"),
                "log_body_lines": j.get("log_body_lines"),
                "normalized_log_body_sha256": nh,
                "normalized_log_body_lines": nl,
                "state": resp.get("state"),
                "state_after": j.get("sampler_current_after_response"),
            })
        normalized_repeat = {
            str(seed): {
                "occurrences": len(hashes),
                "log_hashes": hashes,
                "all_normalized_log_bodies_identical": len(set(hashes)) <= 1,
            } for seed, hashes in norm_by_seed.items()
        }
        out["sequential"].append({
            "name": r.get("name"),
            "config": r.get("config"),
            "ready_seconds": (r.get("ready") or {}).get("init_ms"),
            "init_ms": (r.get("ready") or {}).get("init_ms"),
            "seeds": r.get("seeds"),
            "jobs": jobs,
            "repeat_analysis": r.get("repeat_analysis"),
            "normalized_repeat_analysis": normalized_repeat,
            "distinct_seed_outcomes": r.get("distinct_seed_outcomes"),
            "diagnostics_after": r.get("diagnostics_after"),
            "shutdown": {
                "shutdown_ok": (r.get("shutdown") or {}).get("shutdown_ok"),
                "exit_code": (r.get("shutdown") or {}).get("exit_code"),
                "state_at_shutdown": (r.get("shutdown") or {}).get("state_at_shutdown"),
                "sampler": (r.get("shutdown") or {}).get("sampler"),
            },
            "session_peak_total_rss_mb": (r.get("session") or {}).get("peak_total_rss_mb"),
        })
    for r in sim:
        jobs = []
        for j in r.get("jobs", []):
            resp = j.get("response") or {}
            lf = j.get("log_file")
            nh, nl = normalized_log(Path(raw_dir) / lf) if (lf and raw_dir is not None) else (None, None)
            jobs.append({
                "job_index": j.get("job_index"),
                "seed": j.get("seed"),
                "attempt_result": j.get("attempt_result"),
                "wall_seconds": j.get("wall_seconds"),
                "outcome": j.get("response_outcome"),
                "worker_init_ms": resp.get("worker_init_ms"),
                "request_handling_ms": resp.get("request_handling_ms"),
                "log_file": lf,
                "normalized_log_body_sha256": nh,
                "normalized_log_body_lines": nl,
                "state": resp.get("state"),
                "rss_after": j.get("sampler_current_after_response"),
            })
        out["repeated_sim_call"] = {
            "ready": r.get("ready"),
            "jobs": jobs,
            "state_trajectory": r.get("state_trajectory"),
            "distinct_seed_outcomes": r.get("distinct_seed_outcomes"),
            "shutdown": {
                "shutdown_ok": (r.get("shutdown") or {}).get("shutdown_ok"),
                "exit_code": (r.get("shutdown") or {}).get("exit_code"),
                "sampler": (r.get("shutdown") or {}).get("sampler"),
            },
            "session_peak_total_rss_mb": (r.get("session") or {}).get("peak_total_rss_mb"),
        }
    return out


def summarize_failures(records):
    out = {}
    for r in records:
        exp = r.get("experiment")
        if exp == "failure_protocol_validation":
            attempts = []
            for a in r.get("attempts", []):
                resp = a.get("response") or {}
                attempts.append({
                    "kind": a.get("kind"), "label": a.get("label"), "input": a.get("input"),
                    "attempt_result": a.get("attempt_result", "response" if a.get("response") else None),
                    "response_status": resp.get("status"),
                    "execution_status": resp.get("execution_status"),
                    "game_result": resp.get("game_result"),
                    "winner": resp.get("winner"),
                    "error": resp.get("error") or a.get("error"),
                    "wall_seconds": a.get("wall_seconds"),
                })
            out["protocol_and_validation"] = {
                "ready": bool(r.get("ready")),
                "attempts": attempts,
                "bad_jobs_all_non_success": r.get("bad_jobs_all_non_success"),
                "follow_up_outcome": (r.get("follow_up_valid_job") or {}).get("response_outcome"),
                "follow_up_wall_seconds": (r.get("follow_up_valid_job") or {}).get("wall_seconds"),
                "worker_healthy_after_failures": r.get("worker_healthy_after_failures"),
                "worker_alive_after_failures": r.get("worker_alive_after_failures"),
            }
        elif exp == "failure_timeout_behavior":
            ta = r.get("timeout_job_attempt") or {}
            out["timeout_behavior"] = {
                "ready": bool(r.get("ready")),
                "timeout_attempt_result": ta.get("attempt_result"),
                "timeout_wall_seconds": ta.get("wall_seconds"),
                "timeout_response": ta.get("response"),
                "timeout_response_outcome": ta.get("response_outcome"),
                "timeout_job_classified_as_success": r.get("timeout_job_classified_as_success"),
                "timeout_log_file": r.get("timeout_job_log_file"),
                "timeout_log_contains_stopping_marker": r.get("timeout_log_contains_stopping_marker"),
                "timeout_log_contains_both_players_won": r.get("timeout_log_contains_both_players_won"),
                "timeout_log_tail": r.get("timeout_log_tail"),
                "rss_after_timeout": r.get("rss_after_timeout"),
                "diagnostics_after_timeout": r.get("diagnostics_after_timeout"),
                "follow_ups": [{
                    "attempt_result": j.get("attempt_result"),
                    "wall_seconds": j.get("wall_seconds"),
                    "outcome": j.get("response_outcome"),
                } for j in r.get("follow_up_jobs", [])],
                "diagnostics_after_followups": r.get("diagnostics_after_followups"),
                "follow_ups_completed": r.get("follow_ups_completed"),
                "follow_ups_match_each_other": r.get("follow_ups_match_each_other"),
                "shutdown": {
                    "shutdown_ok": (r.get("shutdown") or {}).get("shutdown_ok"),
                    "exit_code": (r.get("shutdown") or {}).get("exit_code"),
                },
            }
        elif exp == "failure_supervisor_hang":
            out["supervisor_hang"] = {
                "ready": {k: bool(v) for k, v in (r.get("ready") or {}).items()},
                "hang_attempt_result": (r.get("hang_job_attempt") or {}).get("attempt_result"),
                "hang_wall_seconds": (r.get("hang_job_attempt") or {}).get("wall_seconds"),
                "hang_supervisor_outcome": r.get("hang_job_supervisor_outcome"),
                "killed_worker_exit_code": r.get("killed_worker_exit_code"),
                "other_worker_jobs": [{
                    "attempt_result": j.get("attempt_result"),
                    "wall_seconds": j.get("wall_seconds"),
                    "outcome": j.get("response_outcome"),
                } for j in (r.get("other_worker_jobs") or []) if j],
                "other_worker_shutdown": (r.get("other_worker_shutdown") or {}).get("shutdown_ok"),
                "other_worker_unaffected": r.get("other_worker_unaffected"),
                "hang_job_marked_success": r.get("hang_job_marked_success"),
                "replacement_ready": bool(r.get("replacement_ready")),
                "replacement_job_outcome": (r.get("replacement_job") or {}).get("response_outcome"),
                "replacement_clean": r.get("replacement_clean"),
            }
        elif exp == "failure_exit_after_completed_game":
            out["exit_after_completed_game"] = {
                "ready": bool(r.get("ready")),
                "job_attempt_result": (r.get("job_attempt") or {}).get("attempt_result"),
                "job_wall_seconds": (r.get("job_attempt") or {}).get("wall_seconds"),
                "exit_code": (r.get("job_attempt") or {}).get("exit_code"),
                "killed_worker_exit_code": r.get("killed_worker_exit_code"),
                "orphan_job_log_exists": r.get("orphan_job_log_exists"),
                "orphan_job_log_contains_game_result": r.get("orphan_job_log_contains_game_result"),
                "orphan_job_log_game_result_lines": r.get("orphan_job_log_game_result_lines"),
                "supervisor_reported_result": r.get("supervisor_reported_result"),
                "supervisor_marked_success": r.get("supervisor_marked_success"),
                "replacement_ready": bool(r.get("replacement_ready")),
                "replacement_job_outcome": (r.get("replacement_job") or {}).get("response_outcome"),
                "replacement_clean": r.get("replacement_clean"),
            }
        elif exp == "failure_crash_and_cancel_isolation":
            cp = r.get("crash_phase") or {}
            cn = r.get("cancel_phase") or {}
            pr = r.get("post_cancel_replacement") or {}
            out["crash_and_cancel_isolation"] = {
                "crash_phase": {
                    "crash_attempt_result": (cp.get("a_crash_attempt") or {}).get("attempt_result"),
                    "crash_exit_code": (cp.get("a_crash_attempt") or {}).get("exit_code"),
                    "crash_wall_seconds": (cp.get("a_crash_attempt") or {}).get("wall_seconds"),
                    "crash_job_marked_success": cp.get("crash_job_marked_success"),
                    "b_valid_outcome": (cp.get("b_valid_job_during_crash") or {}).get("response_outcome"),
                    "b_wall_seconds": (cp.get("b_valid_job_during_crash") or {}).get("wall_seconds"),
                    "b_completed_during_crash": cp.get("b_completed_during_crash"),
                },
                "cancel_phase": {
                    "a2_replacement_ready": cn.get("a2_replacement_ready"),
                    "a2_ready_seconds": (r.get("cancel_phase") or {}).get("a2_ready_seconds"),
                    "cancelled_job_attempt_result": (cn.get("a2_cancelled_job_attempt") or {}).get("attempt_result"),
                    "cancelled_job_wall_seconds": (cn.get("a2_cancelled_job_attempt") or {}).get("wall_seconds"),
                    "cancelled_job_marked_success": cn.get("cancelled_job_marked_success"),
                    "cancelled_supervisor_outcome": cn.get("cancelled_job_supervisor_outcome"),
                    "a2_exit_code": cn.get("a2_exit_code"),
                    "b_during_cancel_outcome": (cn.get("b_during_cancel_attempt") or {}).get("response_outcome"),
                    "b_during_cancel_attempt_result": (cn.get("b_during_cancel_attempt") or {}).get("attempt_result"),
                    "b_during_cancel_wall_seconds": (cn.get("b_during_cancel_attempt") or {}).get("wall_seconds"),
                    "b_completed_during_cancel": cn.get("b_completed_during_cancel"),
                },
                "post_cancel_replacement": {
                    "a3_ready": pr.get("a3_ready"),
                    "a3_ready_seconds": (pr.get("a3_job") or {}).get("response", {}).get("worker_init_ms"),
                    "a3_attempt_result": (pr.get("a3_job") or {}).get("attempt_result"),
                    "a3_outcome": (pr.get("a3_job") or {}).get("response_outcome"),
                    "a3_completed": pr.get("a3_completed"),
                },
                "b_shutdown_ok": (r.get("b_shutdown") or {}).get("shutdown_ok"),
            }
    return out


def summarize_fresh(records):
    out = {}
    fresh = [r for r in records if r.get("experiment") == "measure_fresh"]
    for cfg in ("2p", "4p"):
        for n in (1, 2, 4):
            group = [r for r in fresh if r.get("config") == cfg and r.get("workers") == n]
            if not group:
                continue
            workers = [w for r in group for w in r.get("workers_detail", [])]
            game_ms = [w.get("game_ms") for w in workers if w.get("game_ms") is not None]
            sim_mode = [w.get("simulation_mode_seconds") for w in workers
                        if w.get("simulation_mode_seconds") is not None]
            wall = [w.get("wall_seconds") for w in workers if w.get("wall_seconds") is not None]
            peak_worker = [((w.get("sampler") or {}).get("peak_rss_mb")) for w in workers
                           if (w.get("sampler") or {}).get("peak_rss_mb") is not None]
            cpu = [((w.get("sampler") or {}).get("cpu_total_seconds")) for w in workers
                   if (w.get("sampler") or {}).get("cpu_total_seconds") is not None]
            group_wall = [r.get("group_wall_seconds") for r in group]
            cpu_total_per_group = []
            cpu_cores_per_group = []
            for r in group:
                ct = sum(((w.get("sampler") or {}).get("cpu_total_seconds") or 0) for w in r.get("workers_detail", []))
                cpu_total_per_group.append(ct)
                if r.get("group_wall_seconds"):
                    cpu_cores_per_group.append(ct / r["group_wall_seconds"])
            out[f"{cfg}-w{n}"] = {
                "config": cfg, "workers": n, "trials": len(group),
                "requested_games": sum(r.get("workers", 0) for r in group),
                "completed_games": sum(r.get("completed_games", 0) for r in group),
                "failed_games": sum(r.get("failed_games", 0) for r in group),
                "timeout_games": sum(r.get("timeout_games", 0) for r in group),
                "group_wall_seconds": describe(group_wall),
                "observed_games_per_hour": describe([r.get("observed_games_per_hour") for r in group]),
                "worker_wall_seconds": describe(wall),
                "simulation_mode_seconds": describe(sim_mode),
                "game_ms": describe(game_ms),
                "peak_total_rss_mb": describe([(r.get("session") or {}).get("peak_total_rss_mb")
                                               for r in group]),
                "peak_worker_rss_mb": describe(peak_worker),
                "cpu_total_seconds_per_group": describe(cpu_total_per_group),
                "cpu_cores_used": describe(cpu_cores_per_group),
                "trials_detail": [{
                    "trial": r.get("trial"), "seed": r.get("seed"),
                    "group_wall_seconds": r.get("group_wall_seconds"),
                    "completed_games": r.get("completed_games"),
                    "observed_games_per_hour": r.get("observed_games_per_hour"),
                    "peak_total_rss_mb": (r.get("session") or {}).get("peak_total_rss_mb"),
                    "workers": [{
                        "worker_id": w.get("worker_id"),
                        "wall_seconds": w.get("wall_seconds"),
                        "simulation_mode_seconds": w.get("simulation_mode_seconds"),
                        "game_ms": w.get("game_ms"),
                        "winner": w.get("winner"),
                        "turn": w.get("turn"),
                        "completed": w.get("completed"),
                        "peak_rss_mb": (w.get("sampler") or {}).get("peak_rss_mb"),
                        "cpu_total_seconds": (w.get("sampler") or {}).get("cpu_total_seconds"),
                    } for w in r.get("workers_detail", [])],
                } for r in sorted(group, key=lambda x: x.get("trial", 0))],
            }
    return out


def summarize_persistent(records):
    out = {}
    pers = [r for r in records if r.get("experiment") == "measure_persistent"]
    for cfg in ("2p", "4p"):
        for n in (1, 2, 4):
            group = [r for r in pers if r.get("config") == cfg and r.get("workers") == n]
            if not group:
                continue
            all_jobs = []
            all_workers = []
            for r in group:
                for wd in r.get("workers_detail", []):
                    all_workers.append(wd)
                    for j in wd.get("jobs", []):
                        all_jobs.append((r, wd, j))
            completed = [(r, wd, j) for r, wd, j in all_jobs
                         if (j.get("response_outcome") or {}).get("status") == "completed"
                         and (j.get("response_outcome") or {}).get("execution_status") == "completed_game"]
            game_ms = [(j.get("response_outcome") or {}).get("game_ms") for r, wd, j in completed]
            req_wall = [j.get("wall_seconds") for r, wd, j in completed]
            ready = [wd.get("ready_seconds") for wd in all_workers if wd.get("ready_seconds") is not None]
            rss_after_init = [wd.get("rss_after_init_mb") for wd in all_workers
                              if wd.get("rss_after_init_mb") is not None]
            rss_after_jobs = []
            heap_after_jobs = []
            for wd in all_workers:
                ok = [j for j in wd.get("jobs", []) if j.get("attempt_result") == "response"]
                if ok:
                    rss_after_jobs.append(ok[-1].get("rss_after_response_mb"))
                    heap_after_jobs.append(ok[-1].get("heap_used_mb_after_response"))
            # Growth per worker first -> last response RSS within a worker lifetime.
            rss_growth = []
            for wd in all_workers:
                ok = [j for j in wd.get("jobs", []) if j.get("attempt_result") == "response"
                      and j.get("rss_after_response_mb") is not None]
                if len(ok) >= 2:
                    rss_growth.append(round(ok[-1]["rss_after_response_mb"] - ok[0]["rss_after_response_mb"], 1))
            cpu_total = [sum(((wd.get("sampler") or {}).get("cpu_total_seconds") or 0)
                             for wd in r.get("workers_detail", [])) for r in group]
            cpu_cores = []
            for r, ct in zip(group, cpu_total):
                if r.get("group_wall_seconds"):
                    cpu_cores.append(ct / r["group_wall_seconds"])
            out[f"{cfg}-w{n}"] = {
                "config": cfg, "workers": n, "trials": len(group),
                "games_per_worker": sorted(set(r.get("games_per_worker") for r in group)),
                "requested_games": sum(r.get("total_requested_games", 0) for r in group),
                "completed_games": len(completed),
                "failed_games": len(all_jobs) - len(completed),
                "timeout_games": sum(1 for r, wd, j in all_jobs
                                     if (j.get("response_outcome") or {}).get("timeout_draw") is True
                                     or (j.get("response_outcome") or {}).get("game_result") == "timeout_draw"),
                "group_wall_seconds": describe([r.get("group_wall_seconds") for r in group]),
                "steady_window_seconds_derived": describe(
                    [r.get("steady_window_seconds_derived") for r in group]),
                "observed_games_per_hour_including_startup": describe(
                    [r.get("observed_games_per_hour_including_startup") for r in group]),
                "steady_state_games_per_hour_derived": describe(
                    [r.get("steady_state_games_per_hour_derived") for r in group]),
                "game_ms": describe(game_ms),
                "request_wall_seconds": describe(req_wall),
                "worker_ready_seconds": describe(ready),
                "rss_after_init_mb": describe(rss_after_init),
                "rss_after_last_job_mb": describe(rss_after_jobs),
                "heap_used_after_last_job_mb": describe(heap_after_jobs),
                "worker_rss_growth_first_to_last_mb": describe(rss_growth),
                "peak_total_rss_mb": describe([(r.get("session") or {}).get("peak_total_rss_mb") for r in group]),
                "cpu_total_seconds_per_group": describe(cpu_total),
                "cpu_cores_used": describe(cpu_cores),
                "trials_detail": [{
                    "trial": r.get("trial"),
                    "games_per_worker": r.get("games_per_worker"),
                    "seeds_per_worker": r.get("seeds_per_worker"),
                    "group_wall_seconds": r.get("group_wall_seconds"),
                    "steady_window_seconds_derived": r.get("steady_window_seconds_derived"),
                    "completed_games": r.get("completed_games"),
                    "observed_games_per_hour_including_startup": r.get("observed_games_per_hour_including_startup"),
                    "steady_state_games_per_hour_derived": r.get("steady_state_games_per_hour_derived"),
                    "peak_total_rss_mb": (r.get("session") or {}).get("peak_total_rss_mb"),
                    "mean_ready_seconds": describe([wd.get("ready_seconds") for wd in r.get("workers_detail", [])]),
                    "workers": [{
                        "worker_id": wd.get("worker_id"),
                        "ready_seconds": wd.get("ready_seconds"),
                        "rss_after_init_mb": wd.get("rss_after_init_mb"),
                        "rss_after_response_mb": [j.get("rss_after_response_mb") for j in wd.get("jobs", [])],
                        "heap_used_mb_after_response": [j.get("heap_used_mb_after_response") for j in wd.get("jobs", [])],
                        "games": [{
                            "job_index": j.get("job_index"), "seed": j.get("seed"),
                            "attempt_result": j.get("attempt_result"),
                            "wall_seconds": j.get("wall_seconds"),
                            "outcome": j.get("response_outcome"),
                            "rss_after_mb": j.get("rss_after_response_mb"),
                        } for j in wd.get("jobs", [])],
                        "shutdown_ok": (wd.get("shutdown") or {}).get("shutdown_ok"),
                        "exit_code": (wd.get("shutdown") or {}).get("exit_code"),
                        "peak_rss_mb": (wd.get("sampler") or {}).get("peak_rss_mb"),
                        "cpu_total_seconds": (wd.get("sampler") or {}).get("cpu_total_seconds"),
                    } for wd in r.get("workers_detail", [])],
                } for r in sorted(group, key=lambda x: x.get("trial", 0))],
            }
    return out


def outcome_consistency(records):
    """Group observed game outcomes by (config, seed) across all suites."""
    groups = defaultdict(list)
    for r in records:
        exp = r.get("experiment")
        if exp == "determinism_sequential":
            for j in r.get("jobs", []):
                if j.get("response"):
                    out = j.get("response_outcome") or {}
                    groups[(r.get("config"), j.get("seed"))].append({
                        "source": f"determinism:{r.get('name')}:job{j.get('job_index')}",
                        "game_result": out.get("game_result"), "winner": out.get("winner"),
                        "turn": out.get("turn"), "status": out.get("status"),
                        "game_ms": out.get("game_ms"),
                    })
        elif exp == "determinism_repeated_sim_call":
            for j in r.get("jobs", []):
                if j.get("response"):
                    out = j.get("response_outcome") or {}
                    groups[("2p", j.get("seed"))].append({
                        "source": f"determinism:simcall:job{j.get('job_index')}",
                        "game_result": out.get("game_result"), "winner": out.get("winner"),
                        "turn": out.get("turn"), "status": out.get("status"),
                        "game_ms": out.get("game_ms"),
                    })
        elif exp == "measure_fresh":
            for w in r.get("workers_detail", []):
                if w.get("completed"):
                    groups[(r.get("config"), r.get("seed"))].append({
                        "source": f"fresh:t{r.get('trial')}:w{r.get('workers')}:{w.get('worker_id')}",
                        "game_result": w.get("game_result"), "winner": w.get("winner"),
                        "turn": w.get("turn"), "status": "completed",
                        "game_ms": w.get("game_ms"),
                    })
        elif exp == "measure_persistent":
            for wd in r.get("workers_detail", []):
                for j in wd.get("jobs", []):
                    resp = j.get("response") or {}
                    if resp:
                        out = j.get("response_outcome") or {}
                        groups[(r.get("config"), j.get("seed"))].append({
                            "source": f"persistent:t{r.get('trial')}:w{r.get('workers')}:{wd.get('worker_id')}:j{j.get('job_index')}",
                            "game_result": out.get("game_result"), "winner": out.get("winner"),
                            "turn": out.get("turn"), "status": out.get("status"),
                            "game_ms": out.get("game_ms"),
                        })
    summary = {}
    for (cfg, seed), obs in sorted(groups.items(), key=lambda kv: (str(kv[0][0]), kv[0][1])):
        sigs = Counter((o["status"], o["game_result"], o["winner"], o["turn"]) for o in obs)
        summary[f"{cfg}-seed{seed}"] = {
            "config": cfg, "seed": seed,
            "observations": len(obs),
            "unique_outcomes": [
                {"status": k[0], "game_result": k[1], "winner": k[2], "turn": k[3], "count": v}
                for k, v in sigs.most_common()
            ],
            "consistent": len(sigs) == 1,
            "game_ms": describe([o["game_ms"] for o in obs if o.get("game_ms") is not None]),
            "sources": [o["source"] for o in obs],
        }
    return summary


def markdown_summary(summary):
    lines = ["# M0.5.3 raw result summary (auto-generated)", ""]
    lines.append("Generated by `harness/analyze.py` from `raw/results.jsonl`. "
                 "Fields marked `_derived` are arithmetic on measured records, not separately measured.")
    lines.append("")
    lines.append("## Fresh JVM per game (1/2/4 workers per trial)")
    lines.append("")
    lines.append("| config-workers | trials | completed/requested | group wall s (mean / median / min / max) | "
                 "games/h mean (min-max) | sim-mode s median | game ms median (mean) | "
                 "peak total RSS MB mean (max) | worker peak RSS MB mean | CPU cores mean |")
    lines.append("|---|---|---|---|---|---|---|---|---|---|")
    for key, v in summary.get("fresh", {}).items():
        gw = v["group_wall_seconds"] or {}
        gph = v["observed_games_per_hour"] or {}
        sm = v["simulation_mode_seconds"] or {}
        gm = v["game_ms"] or {}
        rss = v["peak_total_rss_mb"] or {}
        wrss = v["peak_worker_rss_mb"] or {}
        cores = v["cpu_cores_used"] or {}
        lines.append(
            f"| {key} | {v['trials']} | {v['completed_games']}/{v['requested_games']} | "
            f"{gw.get('mean')} / {gw.get('median')} / {gw.get('min')} / {gw.get('max')} | "
            f"{gph.get('mean')} ({gph.get('min')}-{gph.get('max')}) | {sm.get('median')} | "
            f"{gm.get('median')} ({gm.get('mean')}) | {rss.get('mean')} ({rss.get('max')}) | "
            f"{wrss.get('mean')} | {cores.get('mean')} |")
    lines.append("")
    lines.append("## Persistent init-once JVM workers (bounded K games per worker)")
    lines.append("")
    lines.append("| config-workers | trials | K/worker | completed/requested | group wall s mean | "
                 "steady window s mean (derived) | games/h incl startup mean | steady games/h mean (derived) | "
                 "game ms median (mean) | ready s median | peak total RSS MB mean (max) | RSS after last job MB mean | "
                 "CPU cores mean |")
    lines.append("|---|---|---|---|---|---|---|---|---|---|---|---|---|")
    for key, v in summary.get("persistent", {}).items():
        gw = v["group_wall_seconds"] or {}
        sw = v["steady_window_seconds_derived"] or {}
        gph = v["observed_games_per_hour_including_startup"] or {}
        sgph = v["steady_state_games_per_hour_derived"] or {}
        gm = v["game_ms"] or {}
        ready = v["worker_ready_seconds"] or {}
        rss = v["peak_total_rss_mb"] or {}
        last_rss = v["rss_after_last_job_mb"] or {}
        cores = v["cpu_cores_used"] or {}
        lines.append(
            f"| {key} | {v['trials']} | {v['games_per_worker']} | {v['completed_games']}/{v['requested_games']} | "
            f"{gw.get('mean')} | {sw.get('mean')} | {gph.get('mean')} | {sgph.get('mean')} | "
            f"{gm.get('median')} ({gm.get('mean')}) | {ready.get('median')} | "
            f"{rss.get('mean')} ({rss.get('max')}) | {last_rss.get('mean')} | {cores.get('mean')} |")
    lines.append("")
    lines.append("## Outcome consistency by (config, seed) across all suites")
    lines.append("")
    lines.append("| key | observations | consistent | unique outcomes | game ms median |")
    lines.append("|---|---|---|---|---|")
    for key, v in summary.get("outcome_consistency", {}).items():
        uo = "; ".join(f"{u['game_result']}/{u['winner']}/turn {u['turn']} x{u['count']}"
                       for u in v["unique_outcomes"])
        lines.append(f"| {key} | {v['observations']} | {v['consistent']} | {uo} | "
                     f"{(v.get('game_ms') or {}).get('median')} |")
    lines.append("")
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--raw-dir", type=Path,
                        default=Path(__file__).resolve().parents[1] / "raw")
    args = parser.parse_args()
    raw_dir = args.raw_dir.resolve()
    records = read_records(raw_dir / "results.jsonl")
    summary = {
        "generated_utc": __import__("datetime").datetime.now(__import__("datetime").timezone.utc)
        .isoformat(timespec="seconds"),
        "record_count": len(records),
        "record_types": dict(Counter(r.get("experiment") for r in records)),
        "classifier_selftest": next(({
            "exit_code": r.get("exit_code"), "checks": r.get("checks"),
            "all_checks_passed": r.get("all_checks_passed"),
        } for r in records if r.get("experiment") == "classifier_selftest"), None),
        "determinism": summarize_determinism(records, raw_dir),
        "soak": {
            "summary": next((r.get("trend") for r in records if r.get("experiment") == "soak_summary"), None),
            "record": next(({
                "name": r.get("name"), "seeds": r.get("seeds"),
                "repeat_analysis": r.get("repeat_analysis"),
                "diag_after": r.get("diagnostics_after"),
            } for r in records if r.get("experiment") == "determinism_sequential"
                and r.get("name") == "soak2p"), None),
        },
        "failures": summarize_failures(records),
        "fresh": summarize_fresh(records),
        "persistent": summarize_persistent(records),
        "outcome_consistency": outcome_consistency(records),
    }
    (raw_dir / "summary.json").write_text(
        json.dumps(summary, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    (raw_dir / "summary.md").write_text(markdown_summary(summary), encoding="utf-8", newline="\n")
    print(f"wrote {raw_dir / 'summary.json'} and summary.md ({len(records)} records)")


if __name__ == "__main__":
    main()
