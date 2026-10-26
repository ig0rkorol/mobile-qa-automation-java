#!/usr/bin/env python3
"""Pass/fail decision for a run, read from target/allure-results.

Fails (exit 1) on:
  - any failed/broken scenario that is NOT tagged @known-bug  -> new problem
  - any crash/ANR found by the crash guard, even in a @known-bug scenario
  - any @known-bug scenario that passed                       -> bug seems fixed, remove the tag
  - no results at all                                          -> the run itself broke
Known bugs that still fail are expected and listed, but do not fail the run.
"""
import glob
import json
import os
import sys

results_dir = sys.argv[1] if len(sys.argv) > 1 else "target/allure-results"
results = []
for path in glob.glob(os.path.join(results_dir, "*-result.json")):
    with open(path, encoding="utf-8") as f:
        results.append(json.load(f))

if not results:
    print(f"GATE FAIL: no test results in {results_dir} — the run did not execute.")
    sys.exit(1)


def is_known_bug(r):
    return any(l.get("name") == "tag" and "known-bug" in (l.get("value") or "") for l in r.get("labels", []))


def message(r):
    d = r.get("statusDetails") or {}
    return (d.get("message") or "") + "\n" + (d.get("trace") or "")


known_present, crashes, unexpected, fixed = [], [], [], []
for r in results:
    bad = r["status"] in ("failed", "broken")
    if bad and "App health check failed" in message(r):
        crashes.append(r["name"])
    elif bad and not is_known_bug(r):
        unexpected.append(r["name"])
    elif bad:
        known_present.append(r["name"])
    elif r["status"] == "passed" and is_known_bug(r):
        fixed.append(r["name"])

counts = {s: sum(1 for r in results if r["status"] == s) for s in ("passed", "failed", "broken", "skipped")}
lines = [f"Scenarios: {len(results)} — " + ", ".join(f"{k} {v}" for k, v in counts.items()),
         f"Known bugs still present (expected): {len(known_present)}"]
lines += [f"  - {n}" for n in sorted(known_present)]
for title, items in (("App crash / ANR", crashes), ("New failures", unexpected),
                     ("Known bugs that now PASS — verify and remove @known-bug", fixed)):
    if items:
        lines.append(f"{title}: {len(items)}")
        lines += [f"  - {n}" for n in sorted(items)]

verdict_ok = not (crashes or unexpected or fixed)
lines.append("GATE PASS" if verdict_ok else "GATE FAIL")
print("\n".join(lines))

summary = os.environ.get("GITHUB_STEP_SUMMARY")
if summary:
    with open(summary, "a", encoding="utf-8") as f:
        f.write("### Result gate\n```\n" + "\n".join(lines) + "\n```\n")

sys.exit(0 if verdict_ok else 1)
