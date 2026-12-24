"""Lights TNT inside a TNT chunk and measures the chain reaction and the server's tick time.

Usage: python tools/tnt.py <version> <mode> [cap]
Modes: mod (a forced TNT chunk with the mod), vanilla (mod off, the same volume filled with /fill).
"""
import json
import os
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import botclient
import mcserver
from verify import composition, dry_top_tnt, load, read

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")


def tnt_blocks(server):
    return composition(read(server, "minecraft:overworld")[(20, 20)]).get("minecraft:tnt", 0)


def mspt(server):
    out = server.text("tick query")
    m = re.search(r"Average time per tick: ([\d.]+)ms", out)
    return float(m[1]) if m else None


def run(version, mode, cap):
    port = mcserver.port_for(version, 25700, 25710)
    config = {"spawnSafety": {"enabled": False}, "tnt": {"maxPrimedPerDimension": cap}}
    if mode == "vanilla":
        config = {"enabled": False}
    else:
        config["debug"] = {"forcedChunks": ["minecraft:overworld 20 20 minecraft:tnt"]}
    server = mcserver.Server(f"tnt-{version}-{mode}", version, port=port, properties={"level-seed": "4242"})
    server.setup(config=json.dumps(config))
    server.start()
    try:
        load(server, "minecraft:overworld", 20, 20, 20, 20)
        if mode == "vanilla":
            server.text("execute in minecraft:overworld run fill 320 40 320 335 70 335 minecraft:tnt")
        before = tnt_blocks(server)
        chunk = read(server, "minecraft:overworld")[(20, 20)]
        top = None
        spot = dry_top_tnt(chunk) if mode == "mod" else (325, 70, 325)
        if os.environ.get("SPOT"):
            spot = tuple(int(v) for v in os.environ["SPOT"].split(","))
        print(f"[{version} {mode}] {before} TNT blocks, top {top}, lighting at {spot}, cap {cap}")
        server.text("gamerule mobGriefing true")
        server.text("execute in minecraft:overworld run forceload add 320 320 335 335")
        bot = None
        if os.environ.get("IGNITE") == "bot":
            bot = botclient.Bot("BotA", server)
            server.text("op BotA")
            server.text("gamemode creative BotA")
            server.text(f"tp BotA {spot[0]} {spot[1] + 4} {spot[2]}")
            server.text("give BotA minecraft:flint_and_steel 1")
            time.sleep(4)
            bot.call("equip", item="flint_and_steel")
            bot.call("activate", pos=list(spot))
        else:
            server.text(f"execute in minecraft:overworld run summon tnt {spot[0]} {spot[1] + 1.2} {spot[2]} {{fuse:40}}")
        peak, samples, started = 0, [], time.time()
        timeline = []
        for _ in range(int(os.environ.get("POLLS", "240"))):
            time.sleep(0.5)
            out = server.text("execute if entity @e[type=minecraft:tnt]")
            m = re.search(r"(?i)count: (\d+)", out)
            count = int(m[1]) if m else (1 if "Test passed" in out else 0)
            peak = max(peak, count)
            if int(time.time() - started) % 5 == 0:
                samples.append((round(time.time() - started), count, mspt(server)))
            if int(time.time() - started) % 20 == 0 and (not timeline or timeline[-1][0] != int(time.time() - started)):
                timeline.append((int(time.time() - started), tnt_blocks(server)))
            if count == 0 and time.time() - started > 10:
                break
        after = tnt_blocks(server)
        print(f"[{version} {mode}] peak primed {peak}, TNT blocks {before} -> {after}, "
              f"seconds until quiet {time.time() - started:.0f}")
        print(f"[{version} {mode}] (second, primed, ms per tick): {samples[:14]}")
        print(f"[{version} {mode}] TNT blocks over time: {timeline}")
        if bot:
            bot.quit()
        log = [l for l in server.lines if "Can't keep up" in l or "ERROR" in l and "Perflib" not in l]
        print(f"[{version} {mode}] overload warnings: {len(log)}")
    finally:
        server.stop()


if __name__ == "__main__":
    run(sys.argv[1], sys.argv[2], int(sys.argv[3]) if len(sys.argv) > 3 else 2000)
