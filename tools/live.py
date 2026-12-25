"""Server load while the world is used, not just while chunks generate.

Usage: python tools/live.py <version> <scenario> <label> [config-json]
Scenarios:
  tnt      light a chunk of TNT (about 30,000 blocks) and run 2400 ticks
  fluid    a water chunk ringed by stone, three fluid modes' worth is chosen by the config, run 3000 ticks
  explore  a player teleports along a line for a minute, loading new chunks
label "vanilla" turns the mod off. RCW_JAR selects another jar (the previous implementation).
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


def mspt(server):
    out = server.text("tick query")
    m = re.search(r"Average time per tick: ([\d.]+)ms", out)
    return float(m[1]) if m else None


def rss_mb(server):
    """Working set of the server's Java process in megabytes."""
    import subprocess
    out = subprocess.run(["tasklist", "/FI", f"PID eq {server.process.pid}", "/FO", "CSV", "/NH"],
                         capture_output=True, text=True).stdout
    m = re.findall(r'"([\d,]+) K"', out)
    return int(m[-1].replace(",", "")) // 1024 if m else 0


def sprint(server, ticks):
    started = time.time()
    line = server.sprint(ticks, 1200)
    return time.time() - started, line.strip()[-90:]


def overloads(server):
    return sum(1 for l in server.lines if "Can't keep up" in l)


def tnt(server, label):
    if label == "vanilla":
        load(server, "minecraft:overworld", 20, 20, 20, 20)
        server.text("execute in minecraft:overworld run fill 320 -60 320 335 3 335 minecraft:tnt")
        server.text("execute in minecraft:overworld run fill 320 4 320 335 67 335 minecraft:tnt")
        spot = (325, 68, 325)
    else:
        load(server, "minecraft:overworld", 20, 20, 20, 20)
        spot = dry_top_tnt(read(server, "minecraft:overworld")[(20, 20)])
    server.text("execute in minecraft:overworld run forceload add 320 320 335 335")
    server.text("gamerule mobGriefing true")
    server.text(f"execute in minecraft:overworld run summon tnt {spot[0]} {spot[1] + 1.2} {spot[2]} {{fuse:40}}")
    elapsed, line = sprint(server, 2400)
    left = composition(read(server, "minecraft:overworld")[(20, 20)]).get("minecraft:tnt", 0)
    print(f"   2400 ticks of the chain reaction took {elapsed:.0f} s ({elapsed / 2400 * 1000:.0f} ms per tick); {left} TNT blocks left; "
          f"overload warnings {overloads(server)}; {line}")


def fluid(server, label):
    load(server, "minecraft:overworld", -2, -2, 2, 2)
    elapsed, line = sprint(server, 3000)
    print(f"   3000 ticks with a water chunk took {elapsed:.0f} s ({elapsed / 3000 * 1000:.1f} ms per tick); {line}")


def explore(server, label):
    bot = botclient.Bot("BotA", server)
    server.text("op BotA")
    server.text("gamemode creative BotA")
    samples = []
    started = time.time()
    for i in range(40):
        server.text(f"execute in minecraft:overworld run tp BotA {i * 96} 110 {(i % 4) * 96}")
        time.sleep(1.5)
        samples.append(mspt(server) or 0)
    memory = rss_mb(server)
    bot.quit()
    mean = sum(samples) / len(samples)
    print(f"   exploring 40 stops 96 blocks apart in {time.time() - started:.0f} s: mean {mean:.1f} ms per tick (TPS {min(20, 1000 / mean) if mean else 20:.1f}), "
          f"worst {max(samples):.1f}; overload warnings {overloads(server)}; server memory {memory} MB")


def multi(server, label):
    """Three players explore in different directions at the same time, so their chunks generate concurrently."""
    names = ["BotA", "BotB", "BotC"]
    bots = [botclient.Bot(name, server) for name in names]
    for name in names:
        server.text(f"op {name}")
        server.text(f"gamemode creative {name}")
    directions = [(96, 0), (-96, 48), (0, -96)]
    samples = []
    started = time.time()
    for i in range(30):
        for name, (dx, dz) in zip(names, directions):
            server.text(f"execute in minecraft:overworld run tp {name} {(i + 1) * dx} 110 {(i + 1) * dz}")
        time.sleep(2)
        samples.append(mspt(server) or 0)
    memory = rss_mb(server)
    for bot in bots:
        bot.quit()
    mean = sum(samples) / len(samples)
    print(f"   three players, 30 stops each, in {time.time() - started:.0f} s: mean {mean:.1f} ms per tick (TPS {min(20, 1000 / mean) if mean else 20:.1f}), "
          f"worst {max(samples):.1f}; overload warnings {overloads(server)}; server memory {memory} MB")


def main():
    version, scenario, label = sys.argv[1:4]
    extra = json.loads(sys.argv[4]) if len(sys.argv) > 4 else {}
    config = {"enabled": False} if label == "vanilla" else {"spawnSafety": {"enabled": False}}
    config.update(extra)
    if scenario == "tnt" and label != "vanilla":
        config["debug"] = {"forcedChunks": ["minecraft:overworld 20 20 minecraft:tnt"]}
    if scenario == "fluid" and label != "vanilla":
        ring = [f"minecraft:overworld {x} {z} minecraft:stone" for x in range(-3, 4) for z in range(-3, 4)]
        ring.remove("minecraft:overworld 0 0 minecraft:stone")
        config["debug"] = {"forcedChunks": ring + ["minecraft:overworld 0 0 minecraft:water"]}
    port = mcserver.port_for(version, 25800, 25810)
    server = mcserver.Server(f"live-{version}", version, port=port, properties={"level-seed": "4242"})
    server.setup(config=json.dumps(config))
    server.start()
    try:
        print(f"[{version} {scenario} {label}]")
        {"tnt": tnt, "fluid": fluid, "explore": explore, "multi": multi}[scenario](server, label)
    finally:
        server.stop()


main()
