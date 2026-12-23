"""Control for liquids.py: does a world with the mod switched off differ from vanilla as much as a randomized one?

Usage: python tools/liquids_control.py <version> <seed> [window]
"""
import sys

import numpy as np

import liquids as L

version, seed = sys.argv[1], sys.argv[2]
size = int(sys.argv[3]) if len(sys.argv) > 3 else 6
dim = sys.argv[4] if len(sys.argv) > 4 else "minecraft:overworld"
runs = {}
for label, mod, config in (("vanilla", False, {}),
                           ("mod off", True, {"enabled": False}),
                           ("mod off again", True, {"enabled": False}),
                           ("mod contained", True, {"spawnSafety": {"enabled": False}, "fluids": {"mode": "contained"}}),
                           ("mod natural", True, {"spawnSafety": {"enabled": False}})):
    server = L.start(f"liquids-{version}", version, config, seed, 25890, mod=mod)
    try:
        runs[label] = L.snapshot(server, dim, size)
    finally:
        server.stop()
base = runs["vanilla"]
for label in list(runs)[1:]:
    lost = Counter = {}
    totals = {"water": [0, 0], "lava": [0, 0]}
    for pos, v in base.items():
        m = runs[label].get(pos)
        if m is None:
            continue
        va, ma, _ = L.aligned(v, m)
        for name, cid in (("water", L.WATER), ("lava", L.LAVA)):
            src = va == cid
            totals[name][0] += int(src.sum())
            totals[name][1] += int((src & ~np.isin(ma, L.LIQUID[cid])).sum())
    print(f"{label:14s} water sources lost {totals['water'][1]} of {totals['water'][0]}, "
          f"lava sources lost {totals['lava'][1]} of {totals['lava'][0]}")
