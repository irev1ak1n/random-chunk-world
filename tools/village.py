"""Compares how a generated village behaves with and without the mod: beds, workstations, sleep, farming, breeding.

Usage: python tools/village.py <version> <seed>
Villagers claiming a bed or a workstation had to path to it, so the counts also show navigation.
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

QUICK = os.environ.get("VILLAGE_QUICK") == "1"
CROPS = {"minecraft:wheat": 7, "minecraft:carrots": 7, "minecraft:potatoes": 7, "minecraft:beetroots": 3}
V = "@e[type=minecraft:villager"
JOBS = {"minecraft:" + n for n in ("loom", "fletching_table", "smithing_table", "cartography_table", "blast_furnace",
                                    "smoker", "composter", "lectern", "stonecutter", "grindstone", "brewing_stand",
                                    "cauldron", "barrel", "bell")} | {"minecraft:white_bed", "minecraft:red_bed"}


def count(server, selector):
    out = server.text(f"execute if entity {selector}")
    m = re.search(r"(?i)count: (\d+)", out)
    return int(m[1]) if m else (1 if "Test passed" in out else 0)


def memory(key):
    return f'{V},nbt={{Brain:{{memories:{{"minecraft:{key}":{{}}}}}}}}]'


def snapshot(server, label):
    data = {
        "villagers": count(server, f"{V}]"),
        "babies": count(server, f"{V},nbt={{Age:-1}}]") if False else 0,
        "with bed (home)": count(server, memory("home")),
        "with workstation": count(server, memory("job_site")),
        "has slept": count(server, memory("last_slept")),
        "with trades": count(server, f"{V},nbt={{Offers:{{Recipes:[{{}}]}}}}]"),
        "farmers": count(server, f'{V},nbt={{VillagerData:{{profession:"minecraft:farmer"}}}}]'),
    }
    print(f"   {label}: " + ", ".join(f"{k} {v}" for k, v in data.items() if k != "babies"))
    return data


def claims(server):
    """Job-site and bed positions villagers have claimed, read one villager at a time with a temporary tag."""
    server.text("tag @e[type=minecraft:villager] add rcwcheck")
    jobs, homes = [], []
    for _ in range(20):
        job = server.text('data get entity @e[tag=rcwcheck,limit=1] Brain.memories."minecraft:job_site".value.pos')
        home = server.text('data get entity @e[tag=rcwcheck,limit=1] Brain.memories."minecraft:home".value.pos')
        found = re.findall(r"\[I; (-?\d+), (-?\d+), (-?\d+)\]", job)
        if "No entity" in job or "Found no elements" in job and "tag" in job and not found and "entity" in job.lower() and "no entity" in job.lower():
            break
        jobs.append(tuple(map(int, found[0])) if found else None)
        homes.append(tuple(map(int, re.findall(r"\[I; (-?\d+), (-?\d+), (-?\d+)\]", home)[0])) if re.findall(r"\[I; (-?\d+), (-?\d+), (-?\d+)\]", home) else None)
        server.text("tag @e[tag=rcwcheck,limit=1] remove rcwcheck")
        if not server.text("execute if entity @e[tag=rcwcheck]").startswith("Test passed"):
            break
    print(f"   claimed job sites {sorted(set(j for j in jobs if j))}; claimed beds {sorted(set(h for h in homes if h))}")


def mature(server, crops):
    n = 0
    for (x, y, z), name in crops:
        out = server.text(f"execute in minecraft:overworld if block {x} {y} {z} {name}[age={CROPS[name]}]")
        n += "Test passed" in out
    return n


def deaths(server):
    """Villager deaths from the server log, with the chunk each one was in."""
    found = []
    for line in (server.dir / "logs" / "latest.log").read_text(errors="replace").splitlines():
        m = re.search(r"Villager.*x=(-?[\d.]+), y=(-?[\d.]+), z=(-?[\d.]+)\].*died, message: '(.*)'", line)
        if m:
            x, y, z = float(m[1]), float(m[2]), float(m[3])
            found.append((int(x) >> 4, int(z) >> 4, round(y, 1), m[4]))
    return found


def chunk_materials(world, cx, cz, radius):
    """The most common full block of each chunk around the village, as a grid."""
    from collections import Counter
    grid = {}
    for (x, z), chunk in world.items():
        if abs(x - cx) <= radius and abs(z - cz) <= radius:
            counts = Counter(n for _, n in chunk.blocks() if n not in ("minecraft:air", "minecraft:cave_air", "minecraft:water"))
            grid[(x, z)] = counts.most_common(1)[0][0].replace("minecraft:", "") if counts else "empty"
    return grid


def run(version, seed, mod):
    port = mcserver.port_for(version, 25760, 25770)
    label = "mod" if mod else "vanilla"
    server = mcserver.Server(f"village-{version}-{label}", version, port=port, properties={"level-seed": seed})
    server.setup(config=json.dumps({} if mod else {"enabled": False}))
    server.start()
    try:
        out = server.text("execute in minecraft:overworld run locate structure #minecraft:village", 300)
        m = re.search(r"\[(-?\d+), (?:~|-?\d+), (-?\d+)\]", out)
        cx, cz = int(m[1]) >> 4, int(m[2]) >> 4
        print(f"[{version} {label}] seed {seed}: village near chunk {cx}, {cz}")
        load(server, "minecraft:overworld", cx - 4, cz - 4, cx + 4, cz + 4)
        world = read(server, "minecraft:overworld")
        grid = chunk_materials(world, cx, cz, 3)
        print("   chunk materials around the village: " + ", ".join(f"{k[0]},{k[1]}={v}" for k, v in sorted(grid.items())))
        crops = sorted(((x, y, z), n) for c in world.values() for (x, y, z), n in c.blocks()
                       if n in CROPS and abs(x - cx * 16) < 90 and abs(z - cz * 16) < 90)
        server.text("gamerule doDaylightCycle false")
        server.text("time set 1000")
        server.sprint(1200)
        first = snapshot(server, "after 1 minute")
        if QUICK:
            lost = deaths(server)
            print(f"   villager deaths: {len(lost)}: " + "; ".join(f"chunk {a},{b} y {y} ({grid.get((a, b), '?')}): {m}" for a, b, y, m in lost))
            return {"first": first, "deaths": len(lost)}
        for _ in range(6):
            server.text("execute as @e[type=minecraft:villager,limit=1] at @s run summon minecraft:villager ~ ~ ~")
        for (x, y, z), name in crops:
            server.text(f"execute in minecraft:overworld run setblock {x} {y} {z} {name}[age={CROPS[name]}]")
        ripe = mature(server, crops)
        server.text('execute as @e[type=minecraft:villager] run data modify entity @s Inventory set value [{id:"minecraft:bread",count:40}]')
        server.text("time set 1000")
        server.sprint(6000)
        second = snapshot(server, "after 5 more minutes with bread in every inventory")
        claims(server)
        ripe_after = mature(server, crops)
        server.text("time set 13000")
        server.sprint(2400)
        third = snapshot(server, "after a night")
        lost = deaths(server)
        print(f"   villager deaths: {len(lost)}: " + "; ".join(f"chunk {a},{b} y {y} ({chunk_materials(world, cx, cz, 5).get((a, b), '?')}): {m}" for a, b, y, m in lost))
        print(f"   crops: {len(crops)} planted, {ripe} made ripe, {ripe_after} still ripe five minutes later")
        jobs = {}
        for c in world.values():
            for p, n in c.blocks():
                if abs(p[0] - cx * 16) < 90 and abs(p[2] - cz * 16) < 90 and n in JOBS:
                    jobs[n] = jobs.get(n, 0) + 1
        print(f"   workstation blocks in the area: {jobs}")
        return {"first": first, "second": second, "third": third, "crops": len(crops), "ripe": ripe, "after": ripe_after}
    finally:
        server.stop()


if __name__ == "__main__":
    for mod in ((False, True) if len(sys.argv) < 4 else (sys.argv[3] == "mod",)):
        run(sys.argv[1], sys.argv[2], mod)
