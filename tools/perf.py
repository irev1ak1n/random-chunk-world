"""Wall-clock chunk generation with the mod off and on, plus the mod's own per-chunk timing."""
import json
import os
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import mcserver
from verify import new_server

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")


def measure(version, port, label, config, dim, size):
    server = new_server(version, f"perf-{version}", config, port, seed="31337")
    server.start()
    try:
        start = time.time()
        server.forceload(0, 0, size - 1, size - 1, dimension=dim, timeout=1500)
        elapsed = time.time() - start
        stats = server.text("randomchunks stats") if config.get("enabled", True) else ""
        m = re.search(r"([\d]+) us per chunk", stats)
        mine = int(m[1]) if m else 0
        print(f"[{version}] {dim.split(':')[1]:9} {label:22} {size * size} chunks in {elapsed:6.1f}s "
              f"({elapsed / (size * size) * 1000:6.1f} ms/chunk wall), mod pass {mine} us/chunk")
        return elapsed
    finally:
        server.stop()


if __name__ == "__main__":
    version = sys.argv[1]
    port = 25660 if version == "1.21.11" else 25670
    only = set(sys.argv[2:])
    runs = [("mod disabled (vanilla)", {"enabled": False}), ("classic", {"preset": "classic"}),
            ("extreme (auto)", {"preset": "extreme"}),
            ("extreme, natural", {"preset": "extreme", "fluids": {"mode": "natural"}}),
            ("extreme, contained", {"preset": "extreme", "fluids": {"mode": "contained"}})]
    for dim, size in (("minecraft:overworld", 20), ("minecraft:the_nether", 14)):
        for label, config in runs:
            if not only or label in only:
                measure(version, port, label, config, dim, size)
