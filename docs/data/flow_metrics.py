#!/usr/bin/env python3
"""Calculates the numbers in ../flow-metrics.md. Usage: python3 docs/data/flow_metrics.py"""
import csv
from datetime import datetime
from pathlib import Path
from statistics import median

HERE = Path(__file__).resolve().parent
CREATED = {**{k: "2026-12-09 15:14" for k in range(4, 33)}, **{k: "2026-12-28 23:56" for k in range(33, 53)}}
LIMITS_ON = "2026-12-30 14:15"


def when(text):
    return datetime.strptime(text, "%Y-%m-%d %H:%M")


def days(start, end):
    return (when(end) - when(start)).total_seconds() / 86400


def read(name):
    with (HERE / name).open(encoding="utf-8", newline="") as handle:
        return list(csv.DictReader(handle))


# sorted() is stable, so changes in the same minute keep the order of the file
moves = sorted(read("jira-status-changes.csv"), key=lambda m: m["changed_at"])
started, done = {}, {}
for m in moves:
    key = int(m["key"][4:])
    if m["to_status"] == "In Progress":
        started.setdefault(key, m["changed_at"])
    if m["to_status"] == "Done":
        done[key] = m["changed_at"]

print("CYCLE TIME, first In Progress to Done (days)")
for name, keys in (("KAN-4 to KAN-32", range(4, 33)), ("KAN-33 to KAN-52", range(33, 53))):
    cycle = {k: days(started[k], done[k]) for k in keys if k in started and k in done}
    print(f"  {name}: n={len(cycle)} median={median(cycle.values()):.2f}", {k: round(v, 2) for k, v in cycle.items()})
    print("    Done without In Progress:", [k for k in keys if k in done and k not in started])
lead = {k: days(CREATED[k], done[k]) for k in range(33, 53) if k in done}
print(f"LEAD TIME, created to Done, KAN-33 to KAN-52: n={len(lead)} median={median(lead.values()):.2f}")

print("THROUGHPUT per day:", {d: sum(v.startswith(d) for v in done.values()) for d in sorted({v[:10] for v in done.values()})})

for column in ("In Progress", "In Review"):
    level, highest, before, after = 0, {}, 0, 0
    for m in moves:
        level += (m["to_status"] == column) - (m["from_status"] == column)
        day = m["changed_at"][:10]
        highest[day] = max(highest.get(day, 0), level)
        if m["changed_at"] < LIMITS_ON:
            before = max(before, level)
        else:
            after = max(after, level)
    print(f"WIP {column}: highest before the limits={before}, after={after}, now={level}", highest)

now = max(m["changed_at"] for m in moves)
status = {int(m["key"][4:]): m["to_status"] for m in moves}
print("AGE of open started cards at", now, {k: round(days(started[k], now), 1) for k, s in status.items() if s in ("In Progress", "In Review")})

print("WAIT from work on main to Done")
waits = {int(r["key"][4:]): days(r["on_main_at"], done[int(r["key"][4:])]) for r in read("work-on-main.csv")}
for name, keys in (("KAN-20 to KAN-28", [k for k in waits if k < 33]), ("closed before the limits", [k for k in waits if k > 32 and done[k] < LIMITS_ON]),
                   ("closed after the limits", [k for k in waits if k > 32 and done[k] >= LIMITS_ON])):
    print(f"  {name}: median={median(waits[k] for k in keys) * 24:.1f} h", {k: round(waits[k] * 24, 1) for k in keys})

reviews = {r["pull_request"]: days(r["ready_at"], r["approved_at"]) * 1440 for r in read("pull-request-reviews.csv") if r["approved_at"]}
print(f"REVIEW, ready to approved (minutes): n={len(reviews)} median={median(reviews.values()):.0f}", {k: round(v) for k, v in reviews.items()})
