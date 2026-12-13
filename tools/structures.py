"""Counts the functional blocks of real structures with and without the mod, on the same seed.

For every structure the nearest one to the spawn is located, a few chunks around it are generated, and the
saved world is scanned. In functional mode every class of block below should be as frequent as in vanilla.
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

TARGETS = [
    ("village", "minecraft:overworld", "#minecraft:village"),
    ("stronghold", "minecraft:overworld", "minecraft:stronghold"),
    ("ancient_city", "minecraft:overworld", "minecraft:ancient_city"),
    ("trial_chambers", "minecraft:overworld", "minecraft:trial_chambers"),
    ("mineshaft", "minecraft:overworld", "#minecraft:mineshaft"),
    ("fortress", "minecraft:the_nether", "minecraft:fortress"),
    ("bastion", "minecraft:the_nether", "minecraft:bastion_remnant"),
    ("end_city", "minecraft:the_end", "minecraft:end_city"),
]

CLASSES = {
    "bed": r"_bed$", "door": r"_door$", "bell": r"^minecraft:bell$",
    "workstation": r"(composter|barrel|blast_furnace|smoker|lectern|loom|cartography_table|fletching_table|"
                   r"smithing_table|grindstone|stonecutter|brewing_stand|cauldron|lodestone)$",
    "farmland": r"farmland$", "crop": r"(wheat|carrots|potatoes|beetroots|melon_stem|pumpkin_stem)$",
    "light": r"^minecraft:(soul_)?lantern$|torch$|campfire$|end_rod$", "rail": r"rail$", "ladder": r"ladder$",
    "spawner": r"(spawner|vault)$", "sculk": r"(sculk_shrieker|sculk_sensor|sculk_catalyst|reinforced_deepslate)$",
    "portal_frame": r"end_portal_frame$", "nether_wart": r"nether_wart$", "chest": r"(chest|barrel)$",
    "stairs": r"_stairs$", "slabs": r"_slab$", "fence": r"(_fence|_fence_gate|iron_bars)$",
    "ordinary full blocks": r"(planks|cobblestone|stone_bricks|_log$|purpur_block|prismarine_bricks|nether_bricks)$",
}
COMPILED = {k: re.compile(v) for k, v in CLASSES.items()}


def locate(server, dimension, structure):
    out = server.text(f"execute in {dimension} run locate structure {structure}", 300)
    match = re.search(r"\[(-?\d+), (?:~|-?\d+), (-?\d+)\]", out)
    return (int(match.group(1)) >> 4, int(match.group(2)) >> 4) if match else None


NAMES = {}


def count(chunks, area):
    x1, z1, x2, z2 = area
    counts = Counter()
    names_all = Counter()
    for (cx, cz), chunk in chunks.items():
        if x1 <= cx <= x2 and z1 <= cz <= z2:
            names = Counter(name for _, name in chunk.blocks())
            names_all.update(names)
            for name, n in names.items():
                for label, pattern in COMPILED.items():
                    if pattern.search(name):
                        counts[label] += n
    NAMES[id(counts)] = names_all
    counts["__names__"] = names_all
    return counts


def run(version, port, seed, label, config, mod, found):
    server = mcserver.Server(f"structures-{version}-{label}", version, port=port, mod=mod,
                             properties={"level-seed": seed})
    server.setup(config=json.dumps(config))
    server.start()
    results = {}
    try:
        if found is None:
            found = {}
            for name, dimension, structure in TARGETS:
                where = locate(server, dimension, structure)
                found[name] = (dimension, where)
                print(f"  located {name}: chunk {where}")
        for name, (dimension, where) in found.items():
            if where is None:
                continue
            area = (where[0] - 2, where[1] - 2, where[0] + 2, where[1] + 2)
            server.forceload(*area, dimension=dimension)
        server.command("save-all flush", 300)
        worlds = {dimension: anvil.read_world(server.dir / "world", dimension)
                  for dimension in {d for d, w in found.values() if w}}
        for name, (dimension, where) in found.items():
            if where is not None:
                results[name] = count(worlds[dimension], (where[0] - 2, where[1] - 2, where[0] + 2, where[1] + 2))
    finally:
        server.stop()
    return found, results


def main():
    version = sys.argv[1]
    port = int(sys.argv[2])
    seed = sys.argv[3]
    mode = sys.argv[4] if len(sys.argv) > 4 else "functional"
    print(f"structures on {version}, seed {seed}, mode {mode}")
    found, modded = run(version, port, seed, "mod", {"structures": {"mode": mode}}, True, None)
    _, vanilla = run(version, port, seed, "vanilla", {"enabled": False}, False, found)
    for name in modded:
        print(f"\n{name} at chunk {found[name][1]} ({found[name][0]})")
        for label in CLASSES:
            v, m = vanilla[name].get(label, 0), modded[name].get(label, 0)
            if v or m:
                print(f"  {label:22} vanilla {v:6}   with mod {m:6}")
        vn, mn = vanilla[name]["__names__"], modded[name]["__names__"]
        lost = sorted(((vn[k] - mn[k], k) for k in vn if vn[k] > mn[k]), reverse=True)[:8]
        gained = sorted(((mn[k] - vn[k], k) for k in mn if mn[k] > vn[k]), reverse=True)[:4]
        print("  blocks fewer with the mod:", [(k.replace("minecraft:", ""), d) for d, k in lost])
        print("  blocks more with the mod: ", [(k.replace("minecraft:", ""), d) for d, k in gained])


main()
