#!/usr/bin/env python3
"""Recompute the numbers in ../flow-metrics.md from the exported Jira history.

Usage: python3 docs/process/data/flow_metrics.py
Only the standard library is needed. Times are Europe/Istanbul (+03:00).
"""
import csv
from collections import Counter, defaultdict
from datetime import datetime, timedelta
from pathlib import Path
from statistics import mean, median

HERE = Path(__file__).resolve().parent
CARDS = HERE / "jira-cards-2026-12-28.csv"
MOVES = HERE / "jira-status-transitions-2026-12-28.csv"
ON_MAIN = HERE / "work-on-main-2026-12-28.csv"
DAY = 86400


def when(text):
    return datetime.strptime(text, "%Y-%m-%dT%H:%M:%S.%f%z")


def days(delta):
    return delta.total_seconds() / DAY


def read(path):
    with path.open(encoding="utf-8", newline="") as handle:
        return list(csv.DictReader(handle))


cards = {row["key"]: row for row in read(CARDS)}
started, finished = {}, {}
for move in read(MOVES):
    if move["to_status"] == "In Progress":
        started.setdefault(move["key"], when(move["changed_at"]))
    if move["to_status"] == "Done":
        finished[move["key"]] = when(move["changed_at"])

measured = sorted((k for k in started if k in finished), key=lambda k: int(k[4:]))
print("Cycle time, first In Progress to last Done")
cycle = {}
for key in measured:
    cycle[key] = days(finished[key] - started[key])
    print(f"  {key}  {started[key]:%d %b %H:%M} -> {finished[key]:%d %b %H:%M}  {cycle[key]:.2f} days")
values = list(cycle.values())
print(f"  n={len(values)}  median={median(values):.2f}  mean={mean(values):.2f}  "
      f"min={min(values):.2f}  max={max(values):.2f}")
print(f"  Done without In Progress: {sorted(set(finished) - set(started), key=lambda k: int(k[4:]))}")
print(f"  No status change recorded: {len(set(cards) - set(finished))} cards")

print("\nThroughput, recorded moves to Done")
for label, counter in (
    ("per day", Counter(f"{t:%Y-%m-%d}" for t in finished.values())),
    ("per ISO week (Monday)", Counter(
        f"{(t - timedelta(days=t.weekday())):%Y-%m-%d}" for t in finished.values())),
):
    print(f"  {label}: " + ", ".join(f"{k}={v}" for k, v in sorted(counter.items())))

print("\nWIP, cards in In Progress")
events = sorted([(t, 1, k) for k, t in started.items()] + [(t, -1, k) for k, t in finished.items() if k in started])
level, previous, time_at = 0, None, defaultdict(float)
for moment, change, key in events:
    if previous is not None:
        time_at[level] += days(moment - previous)
    level += change
    previous = moment
    print(f"  {moment:%d %b %H:%M:%S}  {key} {'enters' if change > 0 else 'leaves'}  WIP={level}")
window = sum(time_at.values())
average = sum(level * span for level, span in time_at.items()) / window
print(f"  days at each level: { {k: round(v, 2) for k, v in sorted(time_at.items())} }")
print(f"  average WIP over {window:.2f} days = {average:.2f}")

print("\nAge of In Progress cards at the end of each day with work in progress")
day = min(started.values()).replace(hour=23, minute=59, second=59, microsecond=0)
while day < max(finished.values()):
    ages = {k: days(day - started[k]) for k in measured if started[k] <= day < finished[k]}
    if ages:
        print(f"  {day:%d %b}  " + ", ".join(f"{k} {v:.1f}" for k, v in ages.items()))
    day += timedelta(days=1)

print("\nWaiting for the board: time from work on main to Done")
waits, shares = [], []
for row in sorted(read(ON_MAIN), key=lambda r: int(r["key"][4:])):
    key, reached = row["key"], when(row["on_main_at"])
    waiting = days(finished[key] - reached)
    # Work pushed before the card entered In Progress counts as waiting for the whole cycle.
    share = min(waiting, cycle[key]) / cycle[key]
    waits.append(waiting)
    shares.append(min(waiting, cycle[key]))
    print(f"  {key}  on main {reached:%d %b %H:%M}  waited {waiting:.2f} days  "
          f"{share:.0%} of cycle time" + ("  (on main before In Progress)" if reached < started[key] else ""))
print(f"  median wait={median(waits):.2f}  share of all cycle time={sum(shares) / sum(values):.0%}")
