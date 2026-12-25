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


def scan(version, seed, label, config, mod, dimension, structure, where, radius):
    port = mcserver.port_for(version, 25780, 25790)
    server = mcserver.Server(f"structdiff-{version}-{label}", version, port=port, mod=mod, properties={"level-seed": seed})
    server.setup(config=json.dumps(config))
    server.start()
    try:
        if where is None:
            where = locate(server, dimension, structure)
        server.forceload(where[0] - radius, where[1] - radius, where[0] + radius, where[1] + radius, dimension=dimension)
        server.command("save-all flush", 300)
        world = anvil.read_world(server.dir / "world", dimension)
        return where, world
    finally:
        server.stop()


def main():
    version, seed, structure, dimension, pattern = sys.argv[1:6]
    radius = int(sys.argv[6]) if len(sys.argv) > 6 else 2
    regex = re.compile(pattern)
    where, mod_world = scan(version, seed, "mod", {}, True, dimension, structure, None, radius)
    _, vanilla_world = scan(version, seed, "vanilla", {"enabled": False}, False, dimension, structure, where, radius)
    print(f"{structure} at chunk {where}")
    missing = []
    total = 0
    for (cx, cz), chunk in vanilla_world.items():
        if abs(cx - where[0]) > radius or abs(cz - where[1]) > radius:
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
                behind = [other.block(x + dx, y, z + dz) if other else None for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))]
                missing.append((cx, cz, x, y, z, name, now, material, behind))
    print(f"vanilla has {total} matching blocks, {len(missing)} are different in the mod")
    for cx, cz, x, y, z, name, now, material, behind in missing:
        print(f"  chunk {cx},{cz} ({material}) at {x},{y},{z}: {name} -> {now}; sides {[b and b.replace('minecraft:', '') for b in behind]}")


main()
