"""Assigns birch_leaves to a strip of chunks and counts the non-persistent leaves generated in them (destructive)."""
import os
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from verify import load, new_server

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
version = sys.argv[1]
port = int(sys.argv[2]) if len(sys.argv) > 2 else 25951
server = new_server(version, f"leafcount-{version}", {"fluids": {"mode": "contained"}}, port)
server.start()
try:
    strip = [(x, z) for x in range(30, 38) for z in (30, 36, 42)]
    for x, z in strip:
        server.text(f"randomchunks assign minecraft:birch_leaves {x} {z}")
    load(server, "minecraft:overworld", 29, 29, 38, 43)
    total, per = 0, []
    for x, z in strip:
        n = 0
        for y in range(-64, 320, 64):
            out = server.text(f"execute in minecraft:overworld run fill {x*16} {y} {z*16} {x*16+15} {y+63} {z*16+15} "
                              f"minecraft:diamond_block replace #minecraft:leaves[persistent=false]")
            m = re.search(r"Successfully filled (\d+)", out)
            n += int(m[1]) if m else 0
        per.append(n)
    print(f"[{version}] non-persistent leaves in {len(strip)} birch_leaves chunks:", per)
finally:
    server.stop()
