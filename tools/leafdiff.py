"""Shows which blocks of one chunk change between a first read and a read after a restart and a wider load."""
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import verify
from verify import load, read, new_server

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
version, cx, cz = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
server = new_server(version, f"leafdiff-{version}", {"fluids": {"mode": "contained"}}, 25950)
server.start()
try:
    load(server, "minecraft:overworld", -4, -4, 3, 3)
    first = read(server, "minecraft:overworld")
    before = dict(first[(cx, cz)].blocks())
    server.stop()
    server.start()
    load(server, "minecraft:overworld", -6, -6, 5, 5)
    after = dict(read(server, "minecraft:overworld")[(cx, cz)].blocks())
    changed = [(p, before.get(p), after.get(p)) for p in set(before) | set(after) if before.get(p) != after.get(p)]
    print("changed blocks:", len(changed))
    for item in sorted(changed)[:20]:
        print("  ", item)
finally:
    server.stop()
