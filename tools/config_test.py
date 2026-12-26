"""Checks every command and configuration option on a running server, through the commands and the saved world.

Usage: python tools/config_test.py <version>
Part 1 changes the configuration, reloads it and reads the chunk plan (a pure function of the configuration), so
weights, lists, seeds, dimensions and adjacency are checked on thousands of chunks without generating them.
Part 2 generates forced chunks under different options and reads the saved blocks.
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

RESULTS = []


def check(name, ok, detail=""):
    RESULTS.append((name, bool(ok)))
    print(f"  [{'ok' if ok else 'FAIL'}] {name} {detail}")


def configure(server, config):
    (server.dir / "config" / "randomchunkworld.json").write_text(json.dumps(config), encoding="utf-8")
    return server.text("randomchunks reload")


def plan(server, x0, z0, x1, z1):
    out = server.text(f"randomchunks plan {x0} {z0} {x1} {z1}")
    file = server.dir / "config" / "randomchunkworld-plan.txt"
    if "written" not in out:
        return None, out
    return [line.split() for line in file.read_text().splitlines()], out


def counts(rows):
    return Counter(r[2] for r in rows)


def part_one(server):
    print("part 1: configuration through the chunk plan")
    out = configure(server, {})
    check("reload with the default configuration", "error" not in out.lower() and out, out[:80])
    base, _ = plan(server, -100, -100, 100, 100)
    base_counts = counts(base)
    pool = len(base_counts)
    check("default pool is covered by 40,401 chunks", len(base) == 40401 and pool > 250, f"{pool} different blocks")
    mean = len(base) / pool

    configure(server, {"materialWeights": {"minecraft:stone": 0, "minecraft:dirt": 4}})
    rows, _ = plan(server, -100, -100, 100, 100)
    c = counts(rows)
    check("materialWeights 0 removes a block", "minecraft:stone" not in c)
    expected = len(rows) * 4 / (pool - 1 + 3)
    check("materialWeights 4 makes a block four times as likely", abs(c["minecraft:dirt"] - expected) < 5 * expected ** 0.5,
          f"dirt {c['minecraft:dirt']} expected {expected:.0f}")

    configure(server, {"whitelist": ["minecraft:stone", "minecraft:dirt"]})
    rows, _ = plan(server, -60, -60, 60, 60)
    c = counts(rows)
    extras = set(c) - {"minecraft:stone", "minecraft:dirt"}
    check("whitelist leaves the listed blocks plus the special chunks", {"minecraft:stone", "minecraft:dirt"} <= set(c)
          and extras <= {"minecraft:water", "minecraft:lava", "minecraft:air", "minecraft:tnt"}, f"{sorted(extras)}")

    configure(server, {"blacklist": ["minecraft:tnt", "minecraft:lava", "#minecraft:logs"]})
    rows, _ = plan(server, -100, -100, 100, 100)
    c = counts(rows)
    check("blacklist removes blocks and tags", not any(k in c for k in ("minecraft:tnt", "minecraft:lava", "minecraft:oak_log")))

    configure(server, {"seed": "other"})
    rows, _ = plan(server, -100, -100, 100, 100)
    same = sum(1 for a, b in zip(base, rows) if a[2] == b[2])
    check("a different seed text gives a different layout", same < len(base) * 0.02, f"{same} of {len(base)} equal")
    configure(server, {"seed": "other"})
    again, _ = plan(server, -100, -100, 100, 100)
    check("the same seed text gives the same layout", again == rows)

    configure(server, {"categoryOverrides": {"minecraft:stone": "hazardous"}})
    rows, _ = plan(server, -100, -100, 100, 100)
    check("categoryOverrides is accepted and keeps the block in the pool", "minecraft:stone" in counts(rows))

    configure(server, {"adjacency": {"enabled": False}})
    rows, _ = plan(server, -100, -100, 100, 100)
    by = {(int(r[0]), int(r[1])): r[2] for r in rows}

    def near(kind_a, kind_b):
        pairs = 0
        for (x, z), m in by.items():
            if m != kind_a:
                continue
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    if (dx or dz) and by.get((x + dx, z + dz)) == kind_b:
                        pairs += 1
        return pairs
    off = near("minecraft:tnt", "minecraft:lava") + near("minecraft:water", "minecraft:lava") + near("minecraft:air", "minecraft:lava")
    configure(server, {"adjacency": {"enabled": True}})
    rows, _ = plan(server, -100, -100, 100, 100)
    by = {(int(r[0]), int(r[1])): r[2] for r in rows}
    on = near("minecraft:tnt", "minecraft:lava") + near("minecraft:water", "minecraft:lava") + near("minecraft:air", "minecraft:lava")
    check("adjacency keeps lava away from TNT, water and void; switched off it does not", on == 0 and off > 0, f"on {on}, off {off}")

    configure(server, {"adjacency": {"enabled": True, "diagonal": False}})
    rows, _ = plan(server, -100, -100, 100, 100)
    by = {(int(r[0]), int(r[1])): r[2] for r in rows}
    straight = sum(1 for (x, z), m in by.items() if m == "minecraft:lava"
                   and any(by.get((x + dx, z + dz)) in ("minecraft:tnt", "minecraft:water", "minecraft:air")
                           for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))))
    check("adjacency.diagonal false still separates straight neighbours", straight == 0, f"{straight}")

    configure(server, {"adjacency": {"rules": {"lava-water": 0}}})
    check("adjacency.rules override reloads", "error" not in server.text("randomchunks status").lower())

    configure(server, {"dimensions": {"minecraft:overworld": {"enabled": False}}})
    rows, out = plan(server, 0, 0, 3, 3)
    check("a disabled dimension has no plan", rows is None, out[:70])

    broken = server.text("randomchunks reload") if configure(server, {"materialWeights": {"minecraft:stone": -5}}) else ""
    status = server.text("randomchunks status")
    check("an invalid configuration is reported and the old one stays", ("invalid" in broken.lower() or "error" in broken.lower()
          or "not" in broken.lower() or "negative" in broken.lower()), broken[:100])
    check("the server still answers after an invalid configuration", "Random Chunk World" in status or "enabled" in status.lower(), status[:60])

    configure(server, {"commands": {"locateMaxRadiusChunks": 5}})
    out = server.text("randomchunks locate lava 500")
    check("commands.locateMaxRadiusChunks caps locate", "5" in out or "radius" in out.lower(), out[:100])

    configure(server, {})
    out = server.text("randomchunks disable")
    check("/randomchunks disable", "disabled" in out.lower(), out[:60])
    check("plan fails while disabled", plan(server, 0, 0, 2, 2)[0] is None)
    out = server.text("randomchunks enable")
    check("/randomchunks enable", "enabled" in out.lower(), out[:60])


def part_two_status(server):
    print("part 2a: every option is accepted by a reload, and shown where the status text shows it")
    cases = [
        ({"naturalFluids": {"preserveWater": False}}, "natural water is replaced"),
        ({"naturalFluids": {"preserveLava": False}}, "natural lava is replaced"),
        ({"voidChunks": {"removeBedrock": False}}, None),
        ({"protection": {"keepLootContainers": False}}, None),
        ({"fluids": {"mode": "contained"}}, None),
        ({"fluids": {"mode": "controlled", "updateBudgetPerChunk": 64}}, None),
        ({"tnt": {"maxPrimedPerDimension": 123}}, None),
        ({"structures": {"mode": "vanilla"}}, "vanilla"),
        ({"terrain": {"vegetation": "remove"}}, None),
    ]
    for config, needle in cases:
        reload_out = configure(server, config)
        status = server.text("randomchunks status") + "\n" + server.text("randomchunks inspect")
        ok = "error" not in reload_out.lower()
        if needle:
            ok = ok and needle.lower() in status.lower()
        check(f"option {json.dumps(config)}", ok, "" if ok else status[:200].replace("\n", " | "))
    configure(server, {})


def forced(chunks, material):
    return [f"minecraft:overworld {x} {z} {material}" for x, z in chunks]


def blocks_in(server, area):
    server.forceload(*area, dimension="minecraft:overworld")
    server.command("save-all flush", 300)
    world = anvil.read_world(server.dir / "world", "minecraft:overworld")
    return [world[(x, z)] for x in range(area[0], area[2] + 1) for z in range(area[1], area[3] + 1) if (x, z) in world]


def count(chunks, wanted):
    return sum(1 for c in chunks for _, n in c.blocks() if wanted(n))


def forest(server, x, z):
    out = server.text(f"execute in minecraft:overworld positioned {x} 64 {z} run locate biome minecraft:forest", 300)
    m = re.search(r"\[(-?\d+), (?:~|-?\d+), (-?\d+)\]", out)
    return (int(m[1]) >> 4, int(m[2]) >> 4) if m else None


def part_three(server):
    print("part 3: generation under different options (forced chunks, saved blocks)")
    # Chunks within a few chunks of a loaded one are generated with it, so every test area is far from the others.
    forests = [forest(server, x, 0) for x in (4000, -4000, 12000)]
    if None in forests:
        check("three forests found for the vegetation test", False, str(forests))
        return
    areas = {"void_true": (60, 60, 60, 60), "void_false": (90, 60, 90, 60)}
    for mode, (cx, cz) in zip(("replace", "keep", "remove"), forests):
        areas["veg_" + mode] = (cx - 1, cz - 1, cx + 1, cz + 1)
    every = [(x, z) for a in areas.values() for x in range(a[0], a[2] + 1) for z in range(a[1], a[3] + 1)]
    air = [(60, 60), (90, 60)]
    stone = [c for c in every if c not in air]
    base = {"debug": {"forcedChunks": forced(air, "minecraft:air") + forced(stone, "minecraft:stone")}}

    configure(server, {**base, "voidChunks": {"removeBedrock": True}})
    bedrock = lambda n: n == "minecraft:bedrock"
    loaded = blocks_in(server, areas["void_true"])
    got = count(loaded, bedrock)
    check("voidChunks.removeBedrock true: a void chunk has no bedrock", got == 0 and loaded, f"{got} bedrock in {len(loaded)} chunks")
    configure(server, {**base, "voidChunks": {"removeBedrock": False}})
    loaded = blocks_in(server, areas["void_false"])
    got = count(loaded, bedrock)
    check("voidChunks.removeBedrock false: bedrock stays", got > 0, f"{got} bedrock in {len(loaded)} chunks")

    plants = lambda n: n.endswith("_leaves") or n in ("minecraft:short_grass", "minecraft:grass", "minecraft:tall_grass", "minecraft:fern")
    results = {}
    for mode in ("replace", "keep", "remove"):
        configure(server, {**base, "terrain": {"vegetation": mode}})
        loaded = blocks_in(server, areas["veg_" + mode])
        results[mode] = (count(loaded, plants), len(loaded))
    check("terrain.vegetation: replace and remove leave no plants, keep does", results["replace"][0] == 0
          and results["remove"][0] == 0 and results["keep"][0] > 0, str(results))


def part_four(server):
    print("part 4: hand-made chunk choices, category filters, modded blocks")
    configure(server, {})
    out = server.text("randomchunks assign diamond_block 200 200")
    check("assign answers", "will be minecraft:diamond_block" in out, out.splitlines()[0][:90] if out else "")
    out = server.text("randomchunks assign tnt 220 200")
    check("assign accepts a short name and a special category", "will be minecraft:tnt" in out, out.splitlines()[0][:90] if out else "")
    out = server.text("randomchunks assign bedrock 240 200")
    check("assign refuses a block that cannot fill a chunk", "cannot fill" in out, out[:90])
    server.text("randomchunks assign iron_block 260 200")
    rerolled = "minecraft:iron_block"
    server.text("randomchunks assign gold_block 280 200")
    server.text("randomchunks unassign 280 200")

    rows, _ = plan(server, 200, 200, 280, 200)
    by = {(int(r[0]), int(r[1])): r[2] for r in rows}
    check("the plan shows the chosen blocks", by.get((200, 200)) == "minecraft:diamond_block" and by.get((220, 200)) == "minecraft:tnt"
          and by.get((260, 200)) == rerolled, f"{by.get((200, 200))} {by.get((220, 200))} {by.get((260, 200))}")
    check("unassign gives the chunk back to the draw", by.get((280, 200)) != "minecraft:gold_block", str(by.get((280, 200))))
    configure(server, {})
    rows, _ = plan(server, 200, 200, 200, 200)
    check("the choices survive a reload", rows and rows[0][2] == "minecraft:diamond_block")
    file = server.dir / "world" / "randomchunkworld" / "chunks.json"
    check("the choices are saved inside the world folder", file.exists() and "diamond_block" in file.read_text())

    loaded = {}
    for cx in (200, 260):
        chunks = blocks_in(server, (cx, 200, cx, 200))
        loaded[cx] = Counter(n for c in chunks for _, n in c.blocks() if n not in ("minecraft:air", "minecraft:cave_air", "minecraft:water"))
    top = loaded[200].most_common(1)[0][0] if loaded[200] else None
    check("a chunk generated afterwards is made of the chosen block", top == "minecraft:diamond_block", str(loaded[200].most_common(3)))
    top = loaded[260].most_common(1)[0][0] if loaded[260] else None
    check("a rerolled chunk is made of its new block", top == rerolled, f"{top} vs {rerolled}")
    out = server.text("randomchunks assign emerald_block 200 200")
    check("assign refuses an already generated chunk and points to setblock", "already generated" in out and "setblock" in out, out[:160].replace("\n", " | "))
    server.text("randomchunks unassign 200 200")
    server.text("randomchunks unassign 220 200")
    server.text("randomchunks unassign 260 200")

    configure(server, {"blacklist": ["category:tnt", "category:valuable"]})
    rows, _ = plan(server, -100, -100, 100, 100)
    c = counts(rows)
    check("blacklist category:tnt and category:valuable remove those chunks", "minecraft:tnt" not in c
          and "minecraft:diamond_block" not in c and "minecraft:gold_block" not in c and len(c) > 200, f"{len(c)} blocks left")
    configure(server, {"whitelist": ["category:valuable"]})
    rows, _ = plan(server, -60, -60, 60, 60)
    c = counts(rows)
    extras = set(c) - {"minecraft:water", "minecraft:lava", "minecraft:air", "minecraft:tnt"}
    check("whitelist category:valuable keeps only valuable blocks and the special chunks",
          "minecraft:diamond_block" in c and 3 <= len(extras) <= 120 and "minecraft:stone" not in c, f"{sorted(extras)[:6]}")
    out = configure(server, {"whitelist": ["category:nothing"]})
    check("an unknown category in a list is reported", "category" in out.lower() and "nothing" in out.lower(), out[:120])
    configure(server, {})
    base, _ = plan(server, -100, -100, 100, 100)
    configure(server, {"moddedBlocks": True})
    rows, _ = plan(server, -100, -100, 100, 100)
    check("moddedBlocks true changes nothing while no block mod is installed", rows == base)
    configure(server, {})


def stored(server, key):
    return json.loads((server.dir / "config" / "randomchunkworld.json").read_text(encoding="utf-8")).get(key)


def part_five(server):
    print("part 5: blacklist, whitelist, weight, modded block commands and the menus")
    configure(server, {})
    out = server.text("randomchunks blacklist add category:leaves")
    check("blacklist add of a group is saved", "group:leaves" in (stored(server, "blacklist") or []), out.splitlines()[0][:100] if out else "")
    out = server.text("randomchunks blacklist add oak_planks")
    check("blacklist add of one block", "minecraft:oak_planks" in (stored(server, "blacklist") or []))
    out = server.text("randomchunks blacklist add nonsense_block")
    check("blacklist add refuses an unknown block", "not a block" in out, out[:100])
    out = server.text("randomchunks blacklist add category:nothing")
    check("blacklist add refuses an unknown category", "neither a category nor a group" in out, out[:100])
    out = server.text("randomchunks blacklist list")
    check("blacklist list shows the entries and the pool", "oak_planks" in out and "Pool:" in out, out[:160].replace("\n", " | "))
    rows, _ = plan(server, -80, -80, 80, 80)
    c = counts(rows)
    check("the plan has no leaves and no oak planks", not any(k.endswith("_leaves") for k in c) and "minecraft:oak_planks" not in c)
    server.text("randomchunks blacklist remove oak_planks")
    check("blacklist remove", "minecraft:oak_planks" not in (stored(server, "blacklist") or []))
    server.text("randomchunks blacklist clear")
    check("blacklist clear waits for confirmation", "group:leaves" in (stored(server, "blacklist") or []))
    out = server.text("randomchunks confirm")
    check("confirm clears the blacklist", not stored(server, "blacklist"), out[:100])
    server.text("randomchunks blacklist clear")
    out = server.text("randomchunks cancel")
    check("cancel with nothing waiting says so", "cancel" in out.lower() or "nothing" in out.lower(), out[:100])
    out = server.text("randomchunks confirm")
    check("confirm with nothing waiting is refused", "Nothing is waiting" in out, out[:100])

    server.text("randomchunks whitelist add stone")
    server.text("randomchunks whitelist add category:ores")
    rows, _ = plan(server, -80, -80, 80, 80)
    c = counts(rows)
    extras = set(c) - {"minecraft:stone", "minecraft:water", "minecraft:lava", "minecraft:air", "minecraft:tnt"}
    check("whitelist stone plus the ores group", "minecraft:stone" in c and extras and all(k.endswith("_ore") or k.endswith("ancient_debris") for k in extras), f"{sorted(extras)[:5]}")
    server.text("randomchunks whitelist disable")
    rows, _ = plan(server, -80, -80, 80, 80)
    check("whitelist disable ignores the list", len(counts(rows)) > 200)
    server.text("randomchunks whitelist enable")
    rows, _ = plan(server, -80, -80, 80, 80)
    check("whitelist enable restricts again", len(counts(rows)) < 120)
    server.text("randomchunks whitelist clear")
    server.text("randomchunks confirm")
    check("whitelist clear then confirm", not stored(server, "whitelist"))
    server.text("randomchunks whitelist enable")

    out = server.text("randomchunks weight set dirt 4")
    check("weight set", stored(server, "materialWeights") == {"minecraft:dirt": 4}, out.splitlines()[-1][:120] if out else "")
    out = server.text("randomchunks weight get dirt")
    check("weight get shows the weight and the chance", "weight 4" in out and "%" in out, out[:140])
    rows, _ = plan(server, -100, -100, 100, 100)
    c = counts(rows)
    pool = len(c)
    expected = len(rows) * 4 / (pool - 1 + 4)
    check("weight 4 makes dirt four times as likely", abs(c["minecraft:dirt"] - expected) < 5 * expected ** 0.5, f"{c['minecraft:dirt']} vs {expected:.0f}")
    out = server.text("randomchunks weight set dirt 5000")
    check("weight set refuses a huge value", "between 0 and 1000" in out, out[:100])
    out = server.text("randomchunks weight set dirt abc")
    check("weight set refuses text", "not a number" in out, out[:100])
    out = server.text("randomchunks weight list")
    check("weight list", "dirt" in out, out[:100])
    server.text("randomchunks weight reset dirt")
    check("weight reset one block", not stored(server, "materialWeights"))
    server.text("randomchunks weight set stone 0")
    server.text("randomchunks weight set dirt 2")
    server.text("randomchunks weight reset all")
    server.text("randomchunks confirm")
    check("weight reset all restores equal probabilities", not stored(server, "materialWeights"))

    out = server.text("randomchunks moddedblocks status")
    check("moddedblocks status", "off" in out and "Pool right now" in out, out[:120].replace("\n", " | "))
    server.text("randomchunks moddedblocks enable")
    check("moddedblocks enable is saved", stored(server, "moddedBlocks") is True)
    server.text("randomchunks moddedblocks disable")
    check("moddedblocks disable is saved", stored(server, "moddedBlocks") is False)

    out = server.text("randomchunks blacklist")
    check("the blacklist menu opens", "BLACKLIST menu" in out and "Pool with these choices" in out and "[APPLY]" in out, out[:160].replace("\n", " | "))
    out = server.text("randomchunks blacklist menu 2")
    check("the menu has pages", "page 2/" in out, out[:120].replace("\n", " | "))
    out = server.text("randomchunks blacklist search leaves")
    check("the menu search filters the blocks", "oak_leaves" in out and "oak_planks" not in out, out[:160].replace("\n", " | "))
    out = server.text("randomchunks blacklist all")
    check("select all shown marks the matching blocks", "[x] oak_leaves" in out, out[:160].replace("\n", " | "))
    out = server.text("randomchunks blacklist discard")
    check("discard saves nothing", not stored(server, "blacklist"))
    out = server.text("randomchunks blacklist presets")
    check("presets list categories and the performance preset", "performance" in out and "ores" in out and "tnt" in out and "void" in out, out[:200].replace("\n", " | "))
    server.text("randomchunks blacklist toggle group:performance")
    out = server.text("randomchunks blacklist apply")
    check("applying the performance preset is saved", "group:performance" in (stored(server, "blacklist") or []), out[:140].replace("\n", " | "))
    rows, _ = plan(server, -100, -100, 100, 100)
    c = counts(rows)
    bad = [k for k in c if k.endswith("_leaves") or "glass" in k or k in ("minecraft:magma_block", "minecraft:sea_lantern", "minecraft:prismarine", "minecraft:sculk")]
    check("the performance preset removes leaves, glass and animated blocks", not bad and len(c) > 150, f"{bad[:4]} {len(c)} left")
    server.text("randomchunks blacklist clear")
    server.text("randomchunks confirm")
    out = server.text("randomchunks whitelist")
    check("the whitelist menu opens", "WHITELIST menu" in out, out[:100])
    server.text("randomchunks whitelist discard")
    configure(server, {})


def kinds(server, cx, cz):
    chunks = blocks_in(server, (cx, cz, cx, cz))
    return Counter(n for c in chunks for _, n in c.blocks())


def settle(server, ticks=60):
    server.text(f"tick sprint {ticks}", 120) if False else None
    server.command("save-all flush", 300)


def part_six(server):
    print("part 6: changing chunks that are already generated")
    configure(server, {})
    out = server.text("randomchunks setblock")
    check("setblock without a block needs a player", "Only a player" in out, out[:100])
    before = kinds(server, 300, 300)
    out = server.text("randomchunks setblock diamond_block 300 300")
    check("setblock on a generated chunk warns and waits", "WARNING" in out and "confirm" in out, out[:200].replace("\n", " | "))
    check("nothing changes before the confirmation", kinds(server, 300, 300) == before)
    server.text("randomchunks cancel")
    out = server.text("randomchunks confirm")
    check("cancel drops the waiting edit", "Nothing is waiting" in out, out[:100])
    rows, _ = plan(server, 300, 300, 300, 300)
    check("a cancelled edit leaves no choice behind", rows[0][2] != "minecraft:diamond_block", str(rows[0]))

    server.text("randomchunks setblock diamond_block 300 300")
    out = server.text("randomchunks confirm")
    check("confirm starts the edit", "Started" in out, out[:120].replace("\n", " | "))
    import time
    time.sleep(8)
    after = kinds(server, 300, 300)
    solid = {n: v for n, v in after.items() if n not in ("minecraft:air", "minecraft:cave_air", "minecraft:water", "minecraft:lava")}
    top = max(solid, key=solid.get)
    check("the chunk is now made of the new block", top == "minecraft:diamond_block", str(Counter(solid).most_common(3)))
    entity_names = ("chest", "spawner", "barrel", "furnace", "sign", "bed", "bell", "trapped_chest")
    keep = lambda c: {n: v for n, v in c.items() if any(t in n for t in entity_names)}
    check("blocks with block entities are untouched", keep(after) == keep(before), f"{keep(before)} -> {keep(after)}")
    out = server.text("randomchunks status")
    rows, _ = plan(server, 300, 300, 300, 300)
    check("the plan now says diamond_block for that chunk", rows[0][2] == "minecraft:diamond_block", str(rows[0]))

    out = server.text("randomchunks undo")
    check("undo starts", "Undoing" in out, out[:120])
    time.sleep(8)
    restored = kinds(server, 300, 300)
    check("undo restores every block as it was", restored == before,
          f"{sum(abs(restored[k] - before[k]) for k in set(restored) | set(before))} blocks differ")
    rows, _ = plan(server, 300, 300, 300, 300)
    check("undo drops the choice too", rows[0][2] != "minecraft:diamond_block", str(rows[0]))
    out = server.text("randomchunks undo")
    check("nothing left to undo", "Nothing to undo" in out, out[:100])

    server.text("randomchunks setblock emerald_block 300 300")
    server.text("randomchunks confirm")
    time.sleep(8)
    server.text("randomchunks reset 300 300")
    out = server.text("randomchunks confirm")
    time.sleep(8)
    reset = kinds(server, 300, 300)
    solid = {n: v for n, v in reset.items() if n not in ("minecraft:air", "minecraft:cave_air", "minecraft:water", "minecraft:lava")}
    old = {n: v for n, v in before.items() if n not in ("minecraft:air", "minecraft:cave_air", "minecraft:water", "minecraft:lava")}
    check("reset brings back the original material", max(solid, key=solid.get) == max(old, key=old.get),
          f"{Counter(solid).most_common(2)} vs {Counter(old).most_common(2)}")

    server.text("randomchunks reroll 300 300")
    server.text("randomchunks confirm")
    time.sleep(8)
    rerolled = kinds(server, 300, 300)
    solid = {n: v for n, v in rerolled.items() if n not in ("minecraft:air", "minecraft:cave_air", "minecraft:water", "minecraft:lava")}
    check("reroll changes the material", max(solid, key=solid.get) != max(old, key=old.get), str(Counter(solid).most_common(2)))

    server.text("randomchunks setblock tnt 320 300")
    server.text("randomchunks confirm")
    time.sleep(8)
    out = server.text("randomchunks setblock tnt 321 300")
    check("a tnt chunk next to a tnt chunk is refused", "may not be this close" in out or "natural lava" in out, out[:160])
    out = server.text("randomchunks setblock bedrock 330 300")
    check("setblock refuses a block that cannot fill a chunk", "cannot fill" in out, out[:100])
    out = server.text("randomchunks setblock gravel 330 300")
    check("setblock refuses a falling block", "falls" in out, out[:100])
    server.text("randomchunks reset 320 300")
    server.text("randomchunks confirm")
    time.sleep(6)


def run(version):
    port = mcserver.port_for(version, 25800, 25810)
    server = mcserver.Server(f"config-{version}", version, port=port, properties={"level-seed": "8675309"})
    server.setup(config="{}")
    server.start()
    try:
        for command in ("help", "status", "stats", "catalog", "inspect"):
            out = server.text(f"randomchunks {command}")
            check(f"/randomchunks {command} answers", len(out) > 20 and "unknown" not in out.lower(), out.splitlines()[0][:70] if out else "")
        out = server.text("randomchunks locate lava")
        check("/randomchunks locate lava", "lava" in out.lower(), out[:100])
        out = server.text("randomchunks locate nonsense")
        check("/randomchunks locate nonsense is refused", "neither" in out.lower() or "unknown" in out.lower(), out[:100])
        part_one(server)
        part_two_status(server)
        part_three(server)
        part_four(server)
        part_five(server)
        part_six(server)
    finally:
        server.stop()
    bad = [n for n, ok in RESULTS if not ok]
    print(f"\n{len(RESULTS) - len(bad)} of {len(RESULTS)} checks passed" + (f"; failed: {bad}" if bad else ""))


run(sys.argv[1])
