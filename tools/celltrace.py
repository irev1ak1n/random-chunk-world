"""Looks at single cells that were water in a vanilla world and are something else with the mod.

Usage: python tools/celltrace.py <version> <seed> <port> <chunkX>,<chunkZ>,<x>,<y>,<z> [...]

Generates the chunks around each cell twice (mod off, mod on), freezes ticks where the version allows it, and prints
a small slice of blocks around the cell in both worlds.
"""
import json
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import anvil
import mcserver

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")


def generate(version, port, seed, label, mod, cells):
    server = mcserver.Server(f"celltrace-{version}-{label}", version, port=port, mod=mod,
                             properties={"level-seed": seed})
    server.setup(config=json.dumps({"spawnSafety": {"enabled": False}} if mod else {"enabled": False}))
    server.start()
    try:
        server.freeze()
        for cx, cz, *_ in cells:
            server.forceload(cx - 2, cz - 2, cx + 2, cz + 2)
        server.command("save-all flush", 240)
        return anvil.read_world(server.dir / "world", "minecraft:overworld")
    finally:
        server.stop()


def short(name):
    return name.replace("minecraft:", "")[:12]


def show(world, cx, cz, x, y, z):
    chunk = world.get((cx, cz))
    if chunk is None:
        print("   chunk not saved")
        return
    print(f"   chunk mark {chunk.mark()}")
    for yy in range(y + 2, y - 3, -1):
        rows = []
        for zz in range(max(0, z - 2), min(16, z + 3)):
            rows.append(" ".join(f"{short(chunk.block(xx, yy, zz)):12s}" for xx in range(max(0, x - 1), min(16, x + 2))))
        print(f"   y {yy:4d}: " + " | ".join(rows))


def main():
    version, seed, port = sys.argv[1], sys.argv[2], int(sys.argv[3])
    cells = [tuple(int(v) for v in arg.split(",")) for arg in sys.argv[4:]]
    vanilla = generate(version, port, seed, "vanilla", False, cells)
    modded = generate(version, port, seed, "mod", True, cells)
    for cx, cz, x, y, z in cells:
        print(f"\ncell chunk ({cx}, {cz}) x {x} y {y} z {z}")
        print(" vanilla:")
        show(vanilla, cx, cz, x, y, z)
        print(" mod:")
        show(modded, cx, cz, x, y, z)


main()
