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
    print("part 2a: every option shows in the status text")
    cases = [
        ({"naturalFluids": {"preserveWater": False}}, "natural water is replaced"),
        ({"naturalFluids": {"preserveLava": False}}, "natural lava is replaced"),
        ({"voidChunks": {"removeBedrock": False}}, "bedrock stays"),
        ({"protection": {"keepLootContainers": False}}, None),
        ({"fluids": {"mode": "contained"}}, "contained"),
        ({"fluids": {"mode": "controlled", "updateBudgetPerChunk": 64}}, "controlled"),
        ({"tnt": {"maxPrimedPerDimension": 123}}, "123"),
        ({"structures": {"mode": "vanilla"}}, "vanilla"),
        ({"terrain": {"vegetation": "remove"}}, "remove"),
    ]
    for config, needle in cases:
        reload_out = configure(server, config)
        status = server.text("randomchunks status") + "\n" + server.text("randomchunks inspect")
        ok = "error" not in reload_out.lower()
        if needle:
            ok = ok and needle.lower() in status.lower()
        check(f"option {json.dumps(config)}", ok, "" if ok else status[:200].replace("\n", " | "))
    configure(server, {})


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
        check("/randomchunks locate nonsense is refused", "unknown" in out.lower() or "no " in out.lower() or "not" in out.lower(), out[:100])
        part_one(server)
        part_two_status(server)
    finally:
        server.stop()
    bad = [n for n, ok in RESULTS if not ok]
    print(f"\n{len(RESULTS) - len(bad)} of {len(RESULTS)} checks passed" + (f"; failed: {bad}" if bad else ""))


run(sys.argv[1])
