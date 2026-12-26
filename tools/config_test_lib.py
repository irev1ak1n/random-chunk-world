"""Checks every command and configuration option on a running server, through the commands and the saved world.

Helpers shared by the config and modded block tests.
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


def blocks_in(server, area):
    server.forceload(*area, dimension="minecraft:overworld")
    server.command("save-all flush", 300)
    world = anvil.read_world(server.dir / "world", "minecraft:overworld")
    return [world[(x, z)] for x in range(area[0], area[2] + 1) for z in range(area[1], area[3] + 1) if (x, z) in world]


