"""Modded block support with a real block mod (tools/testmod: build it with gradle -Ptestmod=true).

Usage: python tools/modded_test.py <version>
"""
import json
import os
import sys
import time
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import anvil
import mcserver
from config_test_lib import check, configure, plan, counts, blocks_in, RESULTS

ROOT = Path(__file__).parent.parent


def run(version):
    jar = ROOT / "versions" / "build" / version / "build-testmod" / "libs" / f"rcwtest-blocks-mc{version}-0.1.0.jar"
    port = mcserver.port_for(version, 25830, 25840)
    server = mcserver.Server(f"modded-{version}", version, port=port, extra_mods=[jar], properties={"level-seed": "8675309"})
    server.setup(config="{}")
    server.start()
    try:
        out = server.text("randomchunks moddedblocks status")
        check("status says off by default", "off" in out, out[:120].replace("\n", " | "))
        base, _ = plan(server, -100, -100, 100, 100)
        check("a block mod changes nothing while moddedBlocks is off", not any("rcwtest" in r[2] for r in base))
        server.text("randomchunks moddedblocks enable")
        out = server.text("randomchunks moddedblocks status")
        check("status lists the modded namespace", "rcwtest" in out, out[:200].replace("\n", " | "))
        rows, _ = plan(server, -200, -200, 200, 200)
        c = counts(rows)
        names = sorted(k for k in c if k.startswith("rcwtest:"))
        check("plain and glowing modded blocks join the pool", "rcwtest:plain_block" in c and "rcwtest:glow_block" in c, str(names))
        check("a randomly ticking block and a slab stay out", "rcwtest:ticking_block" not in c and "rcwtest:slab_block" not in c, str(names))
        expected = len(rows) / len(set(c) - {"minecraft:water", "minecraft:lava", "minecraft:air", "minecraft:tnt"})
        check("modded blocks are drawn about as often as the others", c["rcwtest:plain_block"] > expected * 0.4, f"{c['rcwtest:plain_block']} vs {expected:.0f}")

        server.text("randomchunks blacklist add rcwtest:plain_block")
        rows, _ = plan(server, -200, -200, 200, 200)
        check("blacklist accepts a modded id", "rcwtest:plain_block" not in counts(rows) and "rcwtest:glow_block" in counts(rows))
        server.text("randomchunks blacklist remove rcwtest:plain_block")
        server.text("randomchunks blacklist add category:decorative")
        server.text("randomchunks blacklist remove category:decorative")

        server.text("randomchunks whitelist add rcwtest:glow_block")
        rows, _ = plan(server, -200, -200, 200, 200)
        extras = set(counts(rows)) - {"minecraft:water", "minecraft:lava", "minecraft:air", "minecraft:tnt"}
        check("whitelist accepts a modded id", extras == {"rcwtest:glow_block"}, str(sorted(extras)))
        server.text("randomchunks whitelist clear")
        server.text("randomchunks confirm")

        out = server.text("randomchunks weight set rcwtest:glow_block 6")
        check("weight accepts a modded id", "weight 6" in out or "6" in out, out[:140])
        rows, _ = plan(server, -300, -300, 300, 300)
        c = counts(rows)
        check("a heavier modded block is drawn more often", c["rcwtest:glow_block"] > 3 * c["rcwtest:plain_block"], f"{c['rcwtest:glow_block']} vs {c['rcwtest:plain_block']}")
        server.text("randomchunks weight reset all")
        server.text("randomchunks confirm")

        out = server.text("randomchunks assign rcwtest:glow_block 400 400")
        check("assign accepts a modded id", "will be rcwtest:glow_block" in out, out[:140])
        chunks = blocks_in(server, (400, 400, 400, 400))
        found = Counter(n for ch in chunks for _, n in ch.blocks())
        check("a chunk of the modded block is generated", found.get("rcwtest:glow_block", 0) > 1000, str(found.most_common(3)))
        out = server.text("randomchunks setblock rcwtest:plain_block 400 400")
        server.text("randomchunks confirm")
        time.sleep(8)
        chunks = blocks_in(server, (400, 400, 400, 400))
        found = Counter(n for ch in chunks for _, n in ch.blocks())
        check("setblock turns a generated chunk into a modded block", found.get("rcwtest:plain_block", 0) > 1000, str(found.most_common(3)))
        server.text("randomchunks undo")
        time.sleep(8)

        server.text("randomchunks moddedblocks disable")
        out = server.text("randomchunks setblock rcwtest:plain_block 400 400")
        check("setblock refuses modded blocks while they are off", "Modded blocks are off" in out, out[:100])
        rows, _ = plan(server, -100, -100, 100, 100)
        check("plan is back to the vanilla pool", rows == base)
    finally:
        server.stop()
    bad = [n for n, ok in RESULTS if not ok]
    print(f"\n{len(RESULTS) - len(bad)} of {len(RESULTS)} checks passed" + (f"; failed: {bad}" if bad else ""))


run(sys.argv[1])
