"""Compares the End towers with and without the mod: every tower block must be identical.

Usage: python tools/towers.py <version> <seed>[,<seed>...]
Tower blocks are the obsidian, bedrock and iron bars found between 20 and 60 blocks from the End's centre.
"""
import json
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import mcserver
from verify import load, read

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")

TOWER = {"minecraft:obsidian", "minecraft:bedrock", "minecraft:iron_bars"}


def generate(version, seed, label, config, port):
    server = mcserver.Server(f"towers-{version}-{label}", version, port=port, properties={"level-seed": seed})
    server.setup(config=json.dumps(config))
    server.start()
    try:
        load(server, "minecraft:the_end", -4, -4, 4, 4)
        chunks = read(server, "minecraft:the_end")
        return chunks
    finally:
        server.stop()


def tower_blocks(chunks):
    found = {}
    for chunk in chunks.values():
        for (x, y, z), name in chunk.blocks():
            if name in TOWER and 20 <= (x * x + z * z) ** 0.5 <= 60:
                found[(x, y, z)] = name
    return found


def main():
    version = sys.argv[1]
    port = 25720 if version == "1.21.11" else 25730
    ok = True
    for seed in sys.argv[2].split(","):
        vanilla = tower_blocks(generate(version, seed, "vanilla", {"enabled": False}, port))
        modded_chunks = generate(version, seed, "mod", {}, port)
        mismatches = []
        for (x, y, z), name in vanilla.items():
            actual = modded_chunks[(x >> 4, z >> 4)].block(x, y, z)
            if actual != name:
                mismatches.append(((x, y, z), name, actual))
        # A chunk whose own material is obsidian legitimately holds obsidian, so only other chunks can have extras.
        obsidian_chunks = {pos for pos, c in modded_chunks.items() if c.mark() in TOWER}
        extra = [p for p, n in tower_blocks(modded_chunks).items()
                 if p not in vanilla and (p[0] >> 4, p[2] >> 4) not in obsidian_chunks]
        columns = {(x, z) for x, y, z in vanilla if vanilla[(x, y, z)] == "minecraft:obsidian"}
        print(f"[{version}] seed {seed}: {len(vanilla)} tower blocks in {len(columns)} obsidian columns, "
              f"{len(mismatches)} differ from vanilla, {len(extra)} extra tower blocks with the mod "
              f"({len(obsidian_chunks)} obsidian chunks in the area skipped: {sorted(obsidian_chunks)})")
        for item in mismatches[:5]:
            print("   ", item)
        ok &= not mismatches and not extra
    print(f"[{version}] towers identical to vanilla: {ok}")


main()
