"""Lists the exact blocks of one structure that differ between vanilla and the mod, to find out why counts differ.

Usage: python tools/structdiff.py <version> <seed> <structure> <dimension> <block regex> [radius]
For every position where vanilla has a block matching the regex and the mod has something else, prints what the mod
has there, what the chunk is made of, and what is behind the block.
"""
import json
import os
import re
import sys
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import anvil
import mcserver

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")


def locate(server, dimension, structure):
    out = server.text(f"execute in {dimension} run locate structure {structure}", 600)
    m = re.search(r"\[(-?\d+), (?:~|-?\d+), (-?\d+)\]", out)
    return (int(m[1]) >> 4, int(m[2]) >> 4) if m else None


def scan(version, seed, label, config, mod, dimension, structure, where, radius, only_full=True):
    port = mcserver.port_for(version, 25780, 25790)
    server = mcserver.Server(f"structdiff-{version}-{label}", version, port=port, mod=mod, properties={"level-seed": seed})
    server.setup(config=json.dumps(config))
    server.start()
    try:
        if where is None:
            where = locate(server, dimension, structure)
        server.forceload(where[0] - radius, where[1] - radius, where[0] + radius, where[1] + radius, dimension=dimension)
        server.command("save-all flush", 300)
        world = anvil.read_world(server.dir / "world", dimension, only_full=only_full)
        return where, world
    finally:
        server.stop()


def at(world, x, y, z):
    chunk = world.get((x >> 4, z >> 4))
    return chunk.block(x, y, z) if chunk else "unloaded"


def main():
    version, seed, structure, dimension, pattern = sys.argv[1:6]
    radius = int(sys.argv[6]) if len(sys.argv) > 6 else 2
    regex = re.compile(pattern)
    where, mod_world = scan(version, seed, "mod", json.loads(os.environ.get("RCW_CONFIG", "{}")), True, dimension, structure, None, radius)
    _, vanilla_world = scan(version, seed, "vanilla", {"enabled": False}, False, dimension, structure, where, radius, only_full=False)
    print(f"{structure} at chunk {where}")
    missing = []
    total = 0
    for (cx, cz), chunk in vanilla_world.items():
        if abs(cx - where[0]) > radius or abs(cz - where[1]) > radius or chunk.status != "minecraft:full":
            continue
        other = mod_world.get((cx, cz))
        material = "?"
        if other:
            counts = Counter(n for _, n in other.blocks() if n not in ("minecraft:air", "minecraft:cave_air"))
            material = counts.most_common(1)[0][0] if counts else "empty"
        for (x, y, z), name in chunk.blocks():
            if not regex.search(name):
                continue
            total += 1
            now = other.block(x, y, z) if other else None
            if now != name:
                behind = [at(mod_world, x + dx, y, z + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))]
                missing.append((cx, cz, x, y, z, name, now, material, behind))
    pieces = []
    for chunk in vanilla_world.values():
        for name, start in (chunk.nbt.get("structures", {}).get("starts", {}) or {}).items():
            for child in start.get("Children", []) if isinstance(start, dict) else []:
                if "BB" in child:
                    pieces.append((child.get("id"), list(child["BB"])))

    def inside(x, y, z):
        return [(i, bb) for i, bb in pieces if bb[0] <= x <= bb[3] and bb[1] <= y <= bb[4] and bb[2] <= z <= bb[5]]

    print(f"{len(pieces)} piece boxes read from the vanilla world")

    def nearest(x, y, z):
        def gap(bb):
            return max(bb[0] - x, 0, x - bb[3]) + max(bb[1] - y, 0, y - bb[4]) + max(bb[2] - z, 0, z - bb[5])
        return sorted(((gap(bb), i, bb) for i, bb in pieces))[:2]

    print(f"vanilla has {total} matching blocks, {len(missing)} are different in the mod")
    for cx, cz, x, y, z, name, now, material, behind in missing:
        print(f"  chunk {cx},{cz} ({material}) at {x},{y},{z}: {name} -> {now}; sides +x -x +z -z {[b and b.replace('minecraft:', '') for b in behind]}; vanilla sides {[at(vanilla_world, x + dx, y, z + dz).replace('minecraft:', '') for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))]}; below mod {at(mod_world, x, y - 1, z)} vanilla {at(vanilla_world, x, y - 1, z)}; pieces {inside(x, y, z) or nearest(x, y, z)}")


main()
