"""Production parity: the marks of generated chunks must equal what ChunkPlan assigns for the same seed.

Generates an area with the default configuration (spawn safety off), asks the server for its plan of the same
area with `/randomchunks plan`, and compares. Differences are expected only where a planned TNT chunk held
natural lava and became an ordinary chunk. Usage: python tools/parity.py <version> <seed> [radius]
"""
import sys
from collections import Counter

import anvil
import mcserver
import verify

version, seed = sys.argv[1], sys.argv[2]
radius = int(sys.argv[3]) if len(sys.argv) > 3 else 24
dim = "minecraft:overworld"
server = verify.new_server(version, f"parity-{version}", {"spawnSafety": {"enabled": False}},
                           mcserver.port_for(version, 25780, 25781), seed)
server.start()
try:
    verify.load(server, dim, -radius, -radius, radius - 1, radius - 1)
    marks = {pos: mark for pos, mark in verify.read(server, dim, reduce=lambda c: c.mark()).items()}
    server.text(f"randomchunks plan {-radius} {-radius} {radius - 1} {radius - 1}")
    planned = {}
    for line in (server.dir / "config" / "randomchunkworld-plan.txt").read_text().splitlines():
        x, z, material = line.split()
        planned[(int(x), int(z))] = material
finally:
    server.stop()

compared = differing = 0
differences = Counter()
for pos, mark in marks.items():
    if pos not in planned:
        continue
    compared += 1
    if mark != planned[pos]:
        differing += 1
        differences[(planned[pos], mark)] += 1
print(f"[{version} seed {seed}] {compared} chunks compared, {differing} differ")
for (plan, got), count in differences.most_common():
    print(f"   planned {plan}, generated {got}: {count}")
unexpected = sum(count for (plan, got), count in differences.items() if plan != "minecraft:tnt")
print("every difference is a planned TNT chunk that held natural lava:", unexpected == 0)
