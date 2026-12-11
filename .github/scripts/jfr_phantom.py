"""Summarise a JFR CPU profile: how much of the sampled CPU time runs PHANTOM code, and where."""
import collections
import json
import subprocess
import sys

path = sys.argv[1]
out = subprocess.run(["jfr", "print", "--json", "--stack-depth", "96", "--events", "jdk.ExecutionSample", path],
                     capture_output=True, text=True, check=True).stdout
events = json.loads(out)["recording"]["events"]


def name(frame):
    m = frame["method"]
    return m["type"]["name"].split(".")[-1] + "." + m["name"]


def full(frame):
    return frame["method"]["type"]["name"]


by_thread = collections.Counter()
phantom_inner = collections.Counter()
phantom_outer = collections.Counter()
top_in_phantom = collections.Counter()
total = 0
with_phantom = 0

for e in events:
    v = e["values"]
    thread = (v.get("sampledThread") or {}).get("javaName") or "?"
    frames = (v.get("stackTrace") or {}).get("frames") or []
    if not frames:
        continue
    total += 1
    by_thread[thread] += 1
    ph = [f for f in frames if full(f).startswith("dev.phantom")]
    if ph:
        with_phantom += 1
        phantom_inner[name(ph[0])] += 1
        phantom_outer[name(ph[-1])] += 1
        top_in_phantom[name(frames[0])] += 1

print(f"samples: {total}, with PHANTOM on the stack: {with_phantom} ({100 * with_phantom / max(total, 1):.1f}%)")
print("threads:", ", ".join(f"{t}={c}" for t, c in by_thread.most_common(6)))
print("--- PHANTOM entry points (outermost PHANTOM frame, inclusive) ---")
for k, c in phantom_outer.most_common(25):
    print(f"{c:6d} {100 * c / max(total, 1):5.1f}%  {k}")
print("--- innermost PHANTOM frame ---")
for k, c in phantom_inner.most_common(25):
    print(f"{c:6d} {100 * c / max(total, 1):5.1f}%  {k}")
print("--- hottest leaf methods under PHANTOM ---")
for k, c in top_in_phantom.most_common(20):
    print(f"{c:6d} {100 * c / max(total, 1):5.1f}%  {k}")
