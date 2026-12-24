"""Natural water and lava in randomized worlds, compared with vanilla worlds of the same seed.

Usage: python tools/liquids.py <version> <seed>[,<seed>...] [window]

Three servers per seed and dimension: vanilla (mod off), the mod with default settings, and the mod with a grid of
forced void, water and lava chunks. Every world is read twice: right after generation (what the algorithm did) and
after 1200 ticks of running (what normal fluid physics did afterwards). The two are reported apart.
"""
import json
import os
import sys
from collections import Counter
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
import anvil
import mcserver

anvil.SPLIT_FLOWING = True
from verify import load, read

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")

# "water" and "lava" below are source blocks only; flowing ones are separate names and only report as a block.
PLAIN = {"common", "building", "decorative", "valuable", "functional"}
IDS = {}
LOST = []


NAMES = {}


# These blocks always hold water, so for a liquid check they are water cells.
HOLDS_WATER = {"minecraft:seagrass", "minecraft:tall_seagrass", "minecraft:kelp", "minecraft:kelp_plant",
               "minecraft:bubble_column"}


def code(name):
    if name in HOLDS_WATER:
        return IDS["minecraft:water"]
    if name not in IDS:
        IDS[name] = len(IDS)
        NAMES[IDS[name]] = name
    return IDS[name]


code("minecraft:air")
WATER = code("minecraft:water")
LAVA = code("minecraft:lava")
WATER_FLOWING = code("minecraft:water_flowing")
LAVA_FLOWING = code("minecraft:lava_flowing")
# A source that is flowing in one world and still liquid is only a timing difference, not a loss.
LIQUID = {WATER: (WATER, WATER_FLOWING), LAVA: (LAVA, LAVA_FLOWING)}
BEDROCK = code("minecraft:bedrock")


def catalog(version):
    path = Path(__file__).parent.parent / "core" / "src" / "test" / "resources" / f"catalog-{version}.txt"
    eligible, excluded = {}, set()
    for line in path.read_text(encoding="utf-8").splitlines():
        parts = line.split(" ")
        if len(parts) == 2:
            eligible[parts[0]] = parts[1]
        elif len(parts) > 2:
            excluded.add(parts[0])
    return eligible, excluded


def summarize(chunk):
    """Block codes of one chunk as an array indexed [y - min_y][z][x], plus its mark."""
    low = min(chunk.sections)
    high = max(chunk.sections)
    array = np.zeros(((high - low + 1) * 16, 16, 16), dtype=np.uint16)
    for section_y, names in chunk.sections.items():
        ids = np.fromiter((code(n) for n in names), dtype=np.uint16, count=len(names))
        array[(section_y - low) * 16:(section_y - low + 1) * 16] = ids.reshape(16, 16, 16)
    return chunk.mark(), low * 16, array


def aligned(a, b):
    """Both arrays cut to the same vertical range, as (a, b, lowest y)."""
    low = max(a[1], b[1])
    high = min(a[1] + a[2].shape[0], b[1] + b[2].shape[0])
    return a[2][low - a[1]:high - a[1]], b[2][low - b[1]:high - b[1]], low


def _low(a, b):
    return max(a[1], b[1])


def window_chunks(size):
    return [(x, z) for x in range(-size, size) for z in range(-size, size)]


def start(name, version, config, seed, port, mod=True):
    server = mcserver.Server(name, version, port=port, mod=mod, properties={"level-seed": seed})
    server.setup(config=json.dumps(config))
    server.start()
    return server


def snapshot(server, dim, size):
    load(server, dim, -size, -size, size - 1, size - 1)
    return read(server, dim, reduce=summarize)


def settle(server, ticks=1200):
    server.unfreeze()
    server.sprint(ticks)


def compare(vanilla, mod, eligible):
    """Counts how natural liquids and their floors differ between a vanilla chunk and a randomized ordinary one."""
    totals = Counter()
    kind = "plain"
    for pos, v in vanilla.items():
        m = mod.get(pos)
        if m is None or eligible.get(m[0]) not in PLAIN:
            continue
        mark = m[0]
        va, ma, low = aligned(v, m)
        for name, cid in (("water", WATER), ("lava", LAVA)):
            vmask = va == cid
            mmask = ma == cid
            totals[f"{kind} {name} cells in vanilla"] += int(vmask.sum())
            kept = np.isin(ma, LIQUID[cid])
            totals[f"{kind} {name} source cells that are no liquid at all with the mod"] += int((vmask & ~kept).sum())
            lost = vmask & ~kept
            if lost.any() and len(LOST) < 12:
                # where the first lost cells are, and what is above and below them in vanilla
                ys, zs, xs = np.nonzero(lost)
                for y, z, x in list(zip(ys, zs, xs))[:2]:
                    above = NAMES[int(va[y + 1, z, x])] if y + 1 < va.shape[0] else "-"
                    below = NAMES[int(va[y - 1, z, x])] if y > 0 else "-"
                    LOST.append(f"{name} lost in chunk {pos} ({mark}) at x {x} y {int(y) + low} z {z}: "
                                f"vanilla above {above}, below {below}; mod has {NAMES[int(ma[y, z, x])]}; "
                                f"{int(lost.sum())} lost in this chunk")
            totals[f"{kind} {name} cells missing with the mod"] += int((vmask & ~mmask).sum())
            totals[f"{kind} {name} cells added by the mod"] += int((~vmask & mmask).sum())
            for found, count in zip(*np.unique(ma[vmask & ~kept], return_counts=True)):
                totals[f"   {name} cell became {NAMES[int(found)]}"] += int(count)
            for found, count in zip(*np.unique(va[~vmask & mmask], return_counts=True)):
                totals[f"   {name} cell appeared where vanilla had {NAMES[int(found)]}"] += int(count)
            if mark in IDS:
                totals[f"{kind} {name} cells turned into the chunk material"] += int((vmask & (ma == IDS[mark])).sum())
        if mark in IDS:
            # the block under the lowest water or lava cell of every column is the floor
            for cid, name in ((WATER, "water"), (LAVA, "lava")):
                vmask = va == cid
                columns = np.argwhere(vmask.any(axis=0))
                for z, x in columns:
                    ys = np.nonzero(vmask[:, z, x])[0]
                    floor = ys[0] - 1
                    under = NAMES.get(int(va[floor, z, x]), "") if floor >= 0 else ""
                    if floor < 0 or va[floor, z, x] in (0, WATER, LAVA, BEDROCK) or any(
                            word in under for word in ("flowing", "grass", "kelp", "coral", "bubble", "air", "vine")):
                        continue
                    totals[f"{name} floors"] += 1
                    totals[f"{name} floors that became the chunk material"] += int(ma[floor, z, x] == IDS[mark])
                    totals[f"{name} floors identical to vanilla"] += int(ma[floor, z, x] == va[floor, z, x])
    return totals


def solids(chunk_summary):
    array = chunk_summary[2]
    return int(((array != 0) & (array != WATER) & (array != LAVA) & (array != BEDROCK)).sum())


def special_chunks(gen_v, gen_f, kinds_forced, title, strict):
    special = Counter()
    for pos, kind in kinds_forced.items():
        v, f = gen_v.get(pos), gen_f.get(pos)
        if v is None or f is None:
            continue
        va, fa, _ = aligned(v, f)
        for name, cid in (("water", WATER), ("lava", LAVA)):
            if kind == name:
                continue
            special[f"{kind} chunks: natural {name} cells in vanilla"] += int((va == cid).sum())
            gone = (va == cid) & ~np.isin(fa, LIQUID[cid])
            special[f"{kind} chunks: natural {name} cells erased (no liquid left)"] += int(gone.sum())
            for found, count in zip(*np.unique(fa[gone], return_counts=True)):
                special[f"   {kind} chunks: {name} cell became {NAMES[int(found)]}"] += int(count)
            if gone.any() and special[f"   {kind} chunks: {name} samples"] < 3:
                special[f"   {kind} chunks: {name} samples"] += 1
                y, z, x = np.argwhere(gone)[0]
                print(f"      sample: {kind} chunk {pos}, {name} at x {x} y {y + _low(v, f)} z {z}, now {NAMES[int(fa[y, z, x])]}")
                lo, hi = max(0, y - 2), min(va.shape[0], y + 3)
                print("         column vanilla:", [NAMES[int(i)].replace("minecraft:", "") for i in va[lo:hi, z, x]])
                print("         column mod    :", [NAMES[int(i)].replace("minecraft:", "") for i in fa[lo:hi, z, x]])
                print("         sides vanilla :", [NAMES[int(va[y, z + dz, x + dx])].replace("minecraft:", "")
                                                  for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                                                  if 0 <= z + dz < 16 and 0 <= x + dx < 16])
                print("         sides mod     :", [NAMES[int(fa[y, z + dz, x + dx])].replace("minecraft:", "")
                                                  for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                                                  if 0 <= z + dz < 16 and 0 <= x + dx < 16])
        if kind == "void":
            special["void chunks: solid blocks left (vanilla -> mod)"] += solids(f)
            special["void chunks: solid blocks in vanilla"] += solids(v)
    print(f"   -- special chunks right after generation: {title}")
    for key in sorted(special):
        print(f"      {key}: {special[key]}")
    if not strict:
        return True
    return all(special[f"{kind} chunks: natural {name} cells erased (no liquid left)"] == 0
               for kind in ("void", "water", "lava") for name in ("water", "lava"))


def physics_check(version, port):
    """A water source spreads, lava meeting water turns to obsidian, water meeting flowing lava makes stone."""
    server = start(f"liquids-{version}-physics", version, {"spawnSafety": {"enabled": False}}, "1", port)
    ok = True
    try:
        server.command("forceload add 0 0 200 200")
        server.command("fill 100 200 100 110 200 110 minecraft:stone")
        server.command("setblock 101 201 101 minecraft:water")
        server.command("setblock 108 201 101 minecraft:lava")
        server.command("setblock 101 201 108 minecraft:lava")
        server.command("setblock 102 201 108 minecraft:water")
        server.sprint(400)
        print("   floor and source:", server.text("execute if block 101 200 101 minecraft:stone"),
              "|", server.text("execute if block 101 201 101 minecraft:water"))
        # vanilla water flows only towards the nearest drop, so any of the four neighbours counts
        spread = any("passed" in server.text(f"execute if block {pos} minecraft:water").lower()
                     for pos in ("102 201 101", "100 201 101", "101 201 102", "101 201 100"))
        print("   water source spreads sideways:", spread)
        ok &= spread
        obsidian = server.text("execute if block 101 201 108 minecraft:obsidian")
        cobble = server.text("execute if block 101 201 108 minecraft:cobblestone")
        print("   lava source touched by water became:",
              "obsidian" if "passed" in obsidian.lower() else "cobblestone" if "passed" in cobble.lower() else "unchanged")
        ok &= "passed" in obsidian.lower() or "passed" in cobble.lower()
    finally:
        server.stop()
    return ok


def main():
    version = sys.argv[1]
    seeds = sys.argv[2].split(",")
    size = int(sys.argv[3]) if len(sys.argv) > 3 else 8
    eligible, excluded = catalog(version)
    port = mcserver.port_for(version, 25740, 25750)
    ok = True
    for seed in seeds:
        for dim in ("minecraft:overworld", "minecraft:the_nether"):
            kinds_forced = {}
            forced = []
            for i, (x, z) in enumerate(window_chunks(size)):
                if (x + size) % 3 == 0 and (z + size) % 3 == 0:
                    kind = ("void", "water", "lava")[((x + size) // 3 + (z + size) // 3) % 3]
                    forced.append(f"{dim} {x} {z} " + {"void": "minecraft:air", "water": "minecraft:water",
                                                       "lava": "minecraft:lava"}[kind])
                    kinds_forced[(x, z)] = kind
            runs = {}
            # Ticks are frozen while the chunks generate, so vanilla and the mod are read before any fluid moved.
            for label, mod, config in (("vanilla", False, {}),
                                       ("mod natural", True, {"spawnSafety": {"enabled": False}}),
                                       ("mod+forced", True, {"spawnSafety": {"enabled": False},
                                                             "debug": {"forcedChunks": forced}})):
                server = start(f"liquids-{version}", version, config, seed, port, mod=mod)
                try:
                    frozen = server.freeze()
                    generated = snapshot(server, dim, size)
                    settle(server)
                    server.text("randomchunks stats") if mod else None
                    after = read(server, dim, reduce=summarize)
                    runs[label] = (generated, after)
                finally:
                    server.stop()
            print(f"[{version} {dim} seed {seed}] {len(runs['vanilla'][0])} chunks per world")
            marks = [m[0] for m in runs["mod natural"][0].values()] + [m[0] for m in runs["mod+forced"][0].values()]
            bad = [m for m in marks if m and m not in eligible and m not in
                   ("minecraft:water", "minecraft:lava", "minecraft:air", "minecraft:tnt")]
            unstable = [m for m in marks if m in excluded]
            print(f"   {len(marks)} chunk materials seen, outside the pool: {len(bad)}, unstable ones: {len(unstable)}")
            ok &= not bad and not unstable
            for phase, index, world in (("right after generation, ticks frozen (the algorithm alone)", 0, "mod natural"),
                                        ("after 1200 ticks of physics, default fluids", 1, "mod natural")):
                LOST.clear()
                plain = compare(runs["vanilla"][index], runs[world][index], eligible)
                print(f"   -- ordinary chunks, {phase}")
                for key in sorted(plain):
                    print(f"      {key}: {plain[key]}")
                for line in LOST:
                    print("      example:", line)
                if index == 0 and not frozen:
                    print("      (ticks could not be frozen on this version, so these numbers include early fluid physics "
                          "and are not checked)")
                if index == 0 and frozen:
                    for name in ("water", "lava"):
                        ok &= plain[f"plain {name} cells missing with the mod"] == 0
                        ok &= plain[f"plain {name} cells turned into the chunk material"] == 0
                    floors = plain["water floors"]
                    ok &= floors == 0 or plain["water floors that became the chunk material"] / floors > 0.97
            for label, index, title, strict in (("mod+forced", 0, "ticks frozen (the algorithm alone)", frozen),
                                               ("mod+forced", 1, "after 1200 ticks (physics included)", False)):
                ok &= special_chunks(runs["vanilla"][index], runs[label][index], kinds_forced, title, strict)
    print("   -- normal fluid physics in a randomized world")
    ok &= physics_check(version, port + 5)
    print(f"[{version}] natural liquid checks: {ok}")


if __name__ == "__main__":
    main()
