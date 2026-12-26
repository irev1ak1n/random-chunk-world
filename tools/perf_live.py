"""Tick cost of a live chunk edit: percentiles of the tick time before, during and after setblock on a generated chunk.

Usage: python tools/perf_live.py <version>
"""
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import mcserver


def ticks(server):
    out = server.text("tick query")
    m = re.search(r"Average time per tick: ([\d.]+)ms", out)
    p = re.search(r"P50: ([\d.]+) ms. P95: ([\d.]+) ms. P99: ([\d.]+) ms", out)
    return (float(m[1]) if m else None, tuple(float(x) for x in p.groups()) if p else None, out)


def run(version):
    port = mcserver.port_for(version, 25870, 25880)
    server = mcserver.Server(f"perflive-{version}", version, port=port, properties={"level-seed": "8675309"})
    server.setup(config="{}")
    server.start()
    try:
        server.forceload(300, 300, 301, 301, dimension="minecraft:overworld")
        time.sleep(20)
        base = ticks(server)
        print("idle:", base[0], base[1])
        for block in ("glass", "oak_leaves", "diamond_block"):
            server.text(f"randomchunks setblock {block} 300 300")
            server.text("randomchunks confirm")
            worst = 0.0
            for _ in range(12):
                time.sleep(0.25)
                t = ticks(server)
                worst = max(worst, t[1][2] if t[1] else 0)
            print(f"{block}: worst P99 while editing {worst} ms; average {t[0]} ms")
            time.sleep(6)
            server.text("randomchunks undo")
            time.sleep(6)
        print("done", ticks(server)[1])
    finally:
        server.stop()


run(sys.argv[1])
