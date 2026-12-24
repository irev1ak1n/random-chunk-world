"""Compares vanilla and randomized terrain on the same seed: how flat are the chunks, does the surface move."""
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

AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
# plants the "keep" and "remove" modes act on: leaves, grass, flowers and the like
PLANT = re.compile(r"(leaves|short_grass|tall_grass|fern|flower|tulip|poppy|dandelion|orchid|allium|bluet|daisy|"
                   r"cornflower|lily|rose|peony|lilac|vine|bush|sapling|mushroom|kelp|seagrass|azalea|bamboo|"
                   r"sugar_cane|snow$|moss_carpet|dead_bush|sweet_berry|propagule|petals|cactus)")
FLAT = 2


def top(chunk, x, z, ground):
    for y in range(319, -65, -1):
        name = chunk.block(x, y, z)
        if name in AIR:
            continue
        if ground and (PLANT.search(name) or name in ("minecraft:water",)):
            continue
        return y
    return None


def heights(chunks, ground):
    result = {}
    for (cx, cz), chunk in chunks.items():
        if chunk.mark() == "minecraft:air":
            continue
        columns = [top(chunk, x, z, ground) for z in range(16) for x in range(16)]
        if None in columns:
            continue
        result[(cx, cz)] = columns
    return result


def flat_share(heights_by_chunk, limit=FLAT):
    flat = sum(1 for cols in heights_by_chunk.values() if max(cols) - min(cols) <= limit)
    return flat, len(heights_by_chunk)


def run(version, port, seed, label, config, mod, area, quadrants=False):
    server = mcserver.Server(f"terrain-{version}-{label}", version, port=port, mod=mod,
                             properties={"level-seed": seed})
    server.setup(config=json.dumps(config))
    server.start()
    try:
        if quadrants:
            # same chunks, generated in another order, to see how much vanilla differs from itself
            x1, z1, x2, z2 = area
            mx, mz = (x1 + x2) // 2, (z1 + z2) // 2
            for part in ((mx + 1, mz + 1, x2, z2), (x1, z1, mx, mz), (mx + 1, z1, x2, mz), (x1, mz + 1, mx, z2)):
                server.forceload(*part)
        else:
            server.forceload(*area)
        server.command("save-all flush", 240)
        return anvil.read_world(server.dir / "world", "minecraft:overworld")
    finally:
        server.stop()


def main():
    version = sys.argv[1]
    port = int(sys.argv[2])
    seeds = sys.argv[3].split(",")
    area = (-5, -5, 4, 4)
    print(f"terrain comparison on {version}, area {area}")
    for seed in seeds:
        base = {"structures": {"mode": "full"}, "debug": {"logging": False}}
        vanilla = run(version, port, seed, "vanilla", {"enabled": False}, False, area)
        v_surface = heights(vanilla, False)
        v_ground = heights(vanilla, True)
        print(f"\nseed {seed}: {len(v_surface)} vanilla chunks compared")
        if len(sys.argv) > 4 and sys.argv[4] == "control":
            again = heights(run(version, port, seed, "vanilla-again", {"enabled": False}, False, area,
                                quadrants=True), False)
            common = [k for k in again if k in v_surface]
            same = sum(1 for k in common if again[k] == v_surface[k])
            moved = Counter()
            for k in common:
                for a, b in zip(again[k], v_surface[k]):
                    moved[a - b] += 1
            print(f"  control, vanilla against vanilla generated in another order: {len(common)} chunks, "
                  f"surface identical in {same}; column height change {dict(moved.most_common(5))}")
            continue
        for limit in (1, 2, 4, 8):
            fs, n = flat_share(v_surface, limit)
            fg, _ = flat_share(v_ground, limit)
            print(f"  vanilla flat (height range <= {limit}): surface incl. plants {fs}/{n} ({100*fs//n}%), "
                  f"ground without plants {fg}/{n} ({100*fg//n}%)")
        for mode in ("replace", "keep", "remove"):
            config = dict(base, terrain={"vegetation": mode})
            world = run(version, port, seed, mode, config, True, area)
            surface = heights(world, False)
            common = [k for k in surface if k in v_surface]
            same_surface = sum(1 for k in common if surface[k] == v_surface[k])
            same_ground = sum(1 for k in common if k in v_ground and surface[k] == v_ground[k])
            moved = Counter()
            for k in common:
                for a, b in zip(surface[k], v_surface[k]):
                    moved[a - b] += 1
            line = ", ".join(f"{limit}: {100*flat_share({k: surface[k] for k in common}, limit)[0]//len(common)}%"
                             for limit in (1, 2, 4, 8))
            print(f"  {mode:8s}: {len(common)} chunks, surface identical to vanilla surface in {same_surface}, "
                  f"to vanilla ground in {same_ground}; flat share by range limit -> {line}")
            print(f"           column height change vs vanilla surface: {dict(moved.most_common(5))}")


main()
