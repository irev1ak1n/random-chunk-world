"""A chunk edit that was cut off (crash) is rolled back at the next start, from the journal in the world folder.

Usage: python tools/journal_test.py <version>
The journal is written by hand: it says "this block was air before the edit made it stone".
"""
import os
import struct
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import mcserver

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")


def utf(text):
    raw = text.encode()
    return struct.pack(">H", len(raw)) + raw


def run(version):
    port = mcserver.port_for(version, 25890, 25900)
    server = mcserver.Server(f"journal-{version}", version, port=port, properties={"level-seed": "8675309"})
    server.setup(config="{}")
    server.start()
    ok = {}
    try:
        server.forceload(0, 0, 0, 0, dimension="minecraft:overworld")
        server.text("setblock 1 200 1 minecraft:stone")
        server.text("setblock 2 200 1 minecraft:stone")
        out = server.text("execute if block 1 200 1 minecraft:stone")
        ok["placed"] = "passed" in out.lower()
        server.command("save-all flush", 300)
    finally:
        server.stop()
    folder = server.dir / "world" / "randomchunkworld"
    folder.mkdir(parents=True, exist_ok=True)
    positions = [((200 + 64) << 8) | (1 << 4) | 1]
    body = utf("minecraft:overworld") + struct.pack(">iii", 0, 0, -64) + utf("")
    body += struct.pack(">i", len(positions))
    for p in positions:
        body += struct.pack(">iii", p, 0, 1)
    (folder / "journal.bin").write_bytes(body)
    server.start()
    try:
        time.sleep(2)
        one = server.text("execute if block 1 200 1 minecraft:air")
        two = server.text("execute if block 2 200 1 minecraft:stone")
        ok["rolled_back"] = "passed" in one.lower()
        ok["others_untouched"] = "passed" in two.lower()
        ok["journal_deleted"] = not (folder / "journal.bin").exists()
        ok["logged"] = any("rolled back an unfinished chunk edit" in l for l in server.lines)
    finally:
        server.stop()
    print(f"[{version}] journal recovery", ok, "PASS" if all(ok.values()) else "FAIL")


run(sys.argv[1])
