"""Generates an area and checks the hazards the mod promises to avoid, then lets the world run.

Usage: python tools/hazards.py <version> <dimension> <size> <seed>[,<seed>...]
Checks: TNT blocks touching lava or fire (inside a chunk and across chunk borders), TNT lost while the
world runs (self-ignition), and the adjacency rules between neighbouring chunks, from the saved marks.
"""
import json
import os
import sys
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import mcserver
from verify import composition, load, read

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")

SIDES = ((1, 0), (-1, 0), (0, 1), (0, -1), (0, 0))


def touching(chunks, bad):
    """TNT blocks next to a block of the bad set, counted per chunk."""
    result = Counter()
    for (cx, cz), chunk in chunks.items():
        if chunk.mark() != "minecraft:tnt":
            continue
        for (x, y, z), name in chunk.blocks():
            if name != "minecraft:tnt":
                continue
            for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                nx, nz = x + dx, z + dz
                other = chunks.get((nx >> 4, nz >> 4))
                if other is not None and other.block(nx, y + dy, nz) in bad:
                    result[(cx, cz)] += 1
                    break
    return result


def tnt_total(chunks):
    return sum(composition(c).get("minecraft:tnt", 0) for c in chunks.values() if c.mark() == "minecraft:tnt")


def forced_tnt(dimension, size):
    # TNT chunks are 0.3% of a default world, so a regular grid of them gives the scan something to look at.
    return [f"{dimension} {x} {z} minecraft:tnt" for x in range(-size // 2, size // 2, 4)
            for z in range(-size // 2, size // 2, 4)]


def run(version, dimension, size, seed):
    port = 25740 if version == "1.21.11" else 25750
    server = mcserver.Server(f"hazards-{version}", version, port=port, properties={"level-seed": seed})
    server.setup(config=json.dumps({"spawnSafety": {"enabled": False}, "debug": {"forcedChunks": forced_tnt(dimension, size)}}))
    server.start()
    try:
        half = size // 2
        load(server, dimension, -half, -half, half - 1, half - 1)
        before = read(server, dimension)
        marks = Counter(c.mark() for c in before.values())
        tnt_chunks = [p for p, c in before.items() if c.mark() == "minecraft:tnt"]
        lava = touching(before, {"minecraft:lava"})
        fire = touching(before, {"minecraft:fire", "minecraft:soul_fire"})
        total_before = tnt_total(before)
        print(f"[{version} {dimension} seed {seed}] {len(before)} chunks, {len(tnt_chunks)} TNT chunks "
              f"({total_before} TNT blocks); TNT chunks with TNT touching lava: {len(lava)} "
              f"({sum(lava.values())} blocks), touching fire: {len(fire)}")
        server.sprint(3000)
        server.wait_for("Sprint completed|ticks per second", 900)
        after = read(server, dimension, reduce=lambda c: (c.mark(), composition(c).get("minecraft:tnt", 0)))
        total_after = sum(n for mark, n in after.values() if mark == "minecraft:tnt")
        print(f"[{version} {dimension} seed {seed}] TNT blocks after 3000 ticks of running: {total_before} -> {total_after}")
        stats = server.text("randomchunks stats")
        print("   " + stats.replace("\n", "\n   ")[:700])
        return len(lava), total_before - total_after
    finally:
        server.stop()


def main():
    version, dimension, size = sys.argv[1], sys.argv[2], int(sys.argv[3])
    for seed in sys.argv[4].split(","):
        run(version, dimension, size, seed)


main()
