"""Checks that /randomchunks locate names the material the chunk really gets.

Usage: python tools/locate.py <version> <seed> [preset]
For several categories and starting points it runs locate, loads the chunk it names, and compares the saved mark.
"""
import json
import os
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import mcserver
from verify import load, read

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")

QUERIES = ["tnt", "water", "lava", "void", "infested", "valuable", "diamond_block", "hazardous"]
ORIGINS = [(0, 0), (1500, -900), (-3000, 2200), (700, 4100)]


def main():
    version, seed = sys.argv[1], sys.argv[2]
    preset = sys.argv[3] if len(sys.argv) > 3 else "classic"
    port = 25780 if version == "1.21.11" else 25790
    server = mcserver.Server(f"locate-{version}", version, port=port, properties={"level-seed": seed})
    server.setup(config=json.dumps({"preset": preset, "spawnSafety": {"enabled": False}}))
    server.start()
    try:
        found = []
        for what in QUERIES:
            for ox, oz in ORIGINS:
                out = server.text(f"execute in minecraft:overworld positioned {ox} 64 {oz} run randomchunks locate {what}", 300)
                m = re.search(r"(minecraft:\S+) at chunk (-?\d+), (-?\d+).*?, (confirmed|predicted)", out)
                if not m:
                    print(f"[{version}] locate {what} from {ox},{oz}: {out.strip()[:140]}")
                    continue
                found.append((what, m[1], int(m[2]), int(m[3]), m[4]))
        for _, _, x, z, _ in found:
            load(server, "minecraft:overworld", x, z, x, z)
        world = read(server, "minecraft:overworld", reduce=lambda c: c.mark())
        wrong = 0
        for what, material, x, z, how in found:
            mark = world[(x, z)]
            ok = mark == material
            wrong += not ok
            if not ok:
                print(f"   MISMATCH {what}: located {material} ({how}) at {x},{z}, saved {mark}")
        by_how = {h: sum(1 for f in found if f[4] == h) for h in ("confirmed", "predicted")}
        print(f"[{version}] seed {seed} {preset}: {len(found)} locates ({by_how}), {wrong} named the wrong material")
    finally:
        server.stop()


main()
