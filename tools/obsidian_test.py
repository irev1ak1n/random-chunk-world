"""Lights a nether portal in and beside chunks of obsidian: obsidian chunks must not get in the way.

Usage: python tools/obsidian_test.py <version>
"""
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import mcserver
from config_test_lib import check, RESULTS


def run(version):
    port = mcserver.port_for(version, 25850, 25860)
    server = mcserver.Server(f"obsidian-{version}", version, port=port, properties={"level-seed": "8675309"})
    server.setup(config="{}")
    server.start()
    try:
        server.text("randomchunks assign obsidian 500 500")
        server.text("randomchunks assign obsidian 501 500")
        server.forceload(500, 500, 501, 500, dimension="minecraft:overworld")
        time.sleep(3)
        x, z, y = 8014, 8010, 180
        server.text(f"fill {x} {y} {z} {x+3} {y+4} {z} minecraft:obsidian")
        server.text(f"fill {x+1} {y+1} {z} {x+2} {y+3} {z} minecraft:air")
        server.text(f"setblock {x+1} {y} {z} minecraft:obsidian")
        server.text(f"setblock {x+1} {y+1} {z} minecraft:fire")
        time.sleep(2)
        out = server.text(f"execute if block {x+1} {y+1} {z} minecraft:nether_portal")
        check("a portal lights in a frame inside an obsidian chunk", "passed" in out.lower() or "test passed" in out.lower(), out[:100])
        out = server.text(f"execute if block {x+2} {y+3} {z} minecraft:nether_portal")
        check("the whole portal interior is filled", "passed" in out.lower(), out[:100])
        out = server.text("randomchunks inspect")
        check("inspect still answers", len(out) > 10)
    finally:
        server.stop()
    bad = [n for n, ok in RESULTS if not ok]
    print(f"\n{len(RESULTS) - len(bad)} of {len(RESULTS)} checks passed" + (f"; failed: {bad}" if bad else ""))


run(sys.argv[1])
