#!/usr/bin/env python3
"""Generate SpellBalance FACTOR table from /elm bench csv.

score = main + 0.15 * (total - main)
per slot: target = median(score / tier_mult) over damaging spells
factor = target * tier_mult / score, clamped to [0.55, 1.8], rounded to 0.01
spells with score < 12% of slot target keep factor 1; mobility (slot 3) and shield/support archetypes are only\nreduced, never raised; Ultra target is at least 1.4x the Ultimate target.
Usage: balance021.py <bench.csv> <SpellBalance.java> <report.md>
"""
import csv
import statistics
import sys

TIER = {"STARTER": 1.00, "BASIC": 1.05, "COMMON_FUSION": 1.12, "RARE": 1.20, "SUPERIOR": 1.30}
LO, HI = 0.55, 1.8
SMALL = 0.12

rows = list(csv.DictReader(open(sys.argv[1])))
for r in rows:
    r["index"] = int(r["index"])
    r["main"] = float(r["main"])
    r["total"] = float(r["total"])
    r["score"] = r["main"] + 0.15 * (r["total"] - r["main"])
    r["mult"] = TIER.get(r["tier"], 1.0)

targets = {}
for idx in sorted({r["index"] for r in rows}):
    vals = [r["score"] / r["mult"] for r in rows if r["index"] == idx and r["score"] > 1.0]
    targets[idx] = statistics.median(vals) if vals else 0.0

# Ultra Ultimate (85 s cooldown) should clearly out-hit the Ultimate (50 s)
if 4 in targets and 5 in targets:
    targets[5] = max(targets[5], 1.4 * targets[4])
UTILITY = {"MOBILITY_DASH", "SHIELD_COUNTER"}

lines = []
report = ["| id | tier | slot | score | target | factor | new score |", "|---|---|---|---|---|---|---|"]
changed = 0
for r in rows:
    t = targets[r["index"]] * r["mult"]
    if t <= 0 or r["score"] < SMALL * t:
        report.append(f"| {r['id']} | {r['tier']} | {r['index']+1} | {r['score']:.1f} | {t:.1f} | 1.00 (support) | {r['score']:.1f} |")
        continue
    f = max(LO, min(HI, t / r["score"]))
    if r["index"] == 2 or r["archetype"] in UTILITY:
        f = min(f, 1.0)  # utility skills are only toned down, never pushed up to a damage target
    f = round(f, 2)
    report.append(f"| {r['id']} | {r['tier']} | {r['index']+1} | {r['score']:.1f} | {t:.1f} | {f:.2f} | {r['score']*f:.1f} |")
    if abs(f - 1.0) >= 0.01:
        lines.append(f'        f("{r["id"]}", {f:.2f}F);')
        changed += 1

src = open(sys.argv[2]).read()
a = src.index("// BEGIN GENERATED")
b = src.index("// END GENERATED")
head = src[:a] + "// BEGIN GENERATED\n"
indent = "        "
src = head + "\n".join(lines) + ("\n" if lines else "") + indent + src[b:]
open(sys.argv[2], "w").write(src)

with open(sys.argv[3], "w") as out:
    out.write("# ElementalMine 0.21.0 damage balance\n\n")
    out.write("Score = main target damage + 15% of damage to the 4 side dummies, measured with `/elm bench` "
              "(1000 HP pillagers, no mastery, no summons).\n\n")
    out.write("Slot targets (Starter level): " + ", ".join(f"skill {i+1}: {v:.1f}" for i, v in targets.items()) + "\n\n")
    out.write("Tier multipliers: " + ", ".join(f"{k} x{v:.2f}" for k, v in TIER.items()) + "\n\n")
    out.write("\n".join(report) + "\n")
print(f"{len(rows)} spells, {changed} factors written; targets", {k: round(v, 1) for k, v in targets.items()})
