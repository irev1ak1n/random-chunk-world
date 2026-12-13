"""Connected-client checks: a bot (Mineflayer on 1.21.11, MCProtocolLib client on 26.3) joins a real dedicated server."""
import json
import os
import random
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import anvil
import botclient
import mcserver
from verify import KEPT, composition, load, read

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")


def short(name):
    return (name or "").replace("minecraft:", "")


def run(version, port):
    forced = ["minecraft:the_nether 0 0 minecraft:water",
              "minecraft:overworld 20 20 minecraft:tnt",
              "minecraft:overworld 22 20 minecraft:sand"]
    config = {"debug": {"forcedChunks": forced}, "tnt": {"maxPrimedPerDimension": 40}, "spawnSafety": {"enabled": False}}
    server = mcserver.Server(f"play-{version}", version, port=port, properties={"level-seed": "4242"})
    server.setup(config=json.dumps(config))
    server.start()
    results = {}
    bots = []
    try:
        load(server, "minecraft:overworld", -2, -2, 2, 2)
        load(server, "minecraft:overworld", 20, 20, 23, 20)
        load(server, "minecraft:the_nether", 0, 0, 1, 1)
        world = {}
        for dim in ("minecraft:overworld", "minecraft:the_nether"):
            world[dim] = read(server, dim)

        # 1. join and sync: what the client sees matches the saved chunk
        a = botclient.Bot("BotA", server)
        bots.append(a)
        server.text("op BotA")
        server.text("gamemode creative BotA")
        server.text("tp BotA 8 200 8")
        time.sleep(6)
        chunk = world["minecraft:overworld"][(0, 0)]
        rng = random.Random(7)
        samples = []
        while len(samples) < 60:
            x, z = rng.randrange(0, 16), rng.randrange(0, 16)
            y = rng.randrange(40, 110)
            samples.append((x, y, z))
        names = a.call("blocks", positions=[list(p) for p in samples])
        mismatches = [(p, short(chunk.block(*p)), short(n)) for p, n in zip(samples, names)
                      if short(chunk.block(*p)) != short(n) and n is not None]
        unloaded = sum(1 for n in names if n is None)
        print(f"[{version}] client view vs saved chunk: {len(samples) - len(mismatches) - unloaded} match, "
              f"{len(mismatches)} differ, {unloaded} not loaded on the client; mark {chunk.mark()}")
        print("   state:", {k: v for k, v in a.state().items() if k in ("dimension", "gameMode", "chunksReceived")})
        results["view"] = not mismatches and unloaded < 20

        # 2. block break / place seen by a second player
        b = botclient.Bot("BotB", server)
        bots.append(b)
        server.text("op BotB")
        server.text("gamemode creative BotB")
        top = max(y for y in range(-60, 300) if chunk.block(8, y, 8) not in ("minecraft:air", "minecraft:cave_air"))
        target = [8, top, 8]
        server.text(f"tp BotA 8 {top + 3} 12")
        server.text(f"tp BotB 12 {top + 3} 8")
        time.sleep(4)
        before = b.block(target)
        a.call("dig", pos=target)
        time.sleep(1.5)
        after_dig = b.block(target)
        server.text("give BotA minecraft:stone 4")
        time.sleep(0.5)
        a.call("equip", item="stone")
        a.call("place", pos=[8, top - 1, 8], face=[0, 1, 0])
        time.sleep(1.5)
        after_place = b.block(target)
        print(f"[{version}] block at {target}: before {short((before or {}).get('name'))}, "
              f"after A digs (seen by B) {short((after_dig or {}).get('name'))}, "
              f"after A places stone {short((after_place or {}).get('name'))}")
        results["sync"] = (short((after_dig or {}).get("name")) in ("air", "cave_air")
                           and short((after_place or {}).get("name")) == "stone")
        # server agrees
        print("   server:", server.text(f"execute if block 8 {top} 8 minecraft:stone"))

        # 3. Nether water seen by the client
        nether = world["minecraft:the_nether"][(0, 0)]
        water = [(x, y, z) for (x, y, z), n in nether.blocks() if n == "minecraft:water"][:1]
        if water:
            wx, wy, wz = water[0]
            server.text(f"execute in minecraft:the_nether run tp BotA {wx} {wy + 1} {wz}")
            time.sleep(8)
            st = a.state()
            seen = a.call("blocks", positions=[[wx, wy, wz], [wx + 1, wy, wz]])
            print(f"[{version}] Nether: client dimension {st['dimension']}, water block seen as {seen}, health {st['health']}")
            results["nether_water"] = "water" in [short(n) for n in seen]
            server.text(f"execute in minecraft:overworld run tp BotA 8 {top + 3} 12")

        # 4. TNT chunk: ignite and chain react; cap keeps primed TNT bounded
        tnt = world["minecraft:overworld"].get((20, 20)) if (20, 20) in world["minecraft:overworld"] else None
        tnt_chunks = read(server, "minecraft:overworld")
        tnt = tnt_chunks[(20, 20)]
        total_before = composition(tnt).get("minecraft:tnt", 0)
        spot = next(((x, y, z) for (x, y, z), n in tnt.blocks()
                     if n == "minecraft:tnt" and tnt.block(x, y + 1, z) == "minecraft:air" and y > 60), None)
        server.text("gamerule mobGriefing true")
        server.text("execute in minecraft:overworld run forceload add 320 320 335 335")
        server.text(f"tp BotA {spot[0]} {spot[1] + 4} {spot[2]}")
        server.text("give BotA minecraft:flint_and_steel 1")
        time.sleep(4)
        a.call("equip", item="flint_and_steel")
        try:
            a.call("activate", pos=list(spot))
        except RuntimeError as e:
            print("   activate:", e)
        peak = 0
        for _ in range(60):
            time.sleep(0.5)
            out = server.text("execute if entity @e[type=minecraft:tnt]")
            count = 0
            if "Test passed" in out:
                import re
                m = re.search(r"count: (\d+)", out)
                count = int(m[1]) if m else 1
            if "Test passed" in out:
                peak = max(peak, count)
        remaining = composition(read(server, "minecraft:overworld")[(20, 20)]).get("minecraft:tnt", 0)
        print(f"[{version}] TNT chunk: {total_before} TNT blocks, {remaining} left after ignition, peak primed entities seen {peak}")
        results["tnt"] = remaining < total_before

        # 5. sand chunk falls when disturbed
        sand = tnt_chunks[(22, 20)]
        pos = next(((x, y, z) for (x, y, z), n in sand.blocks()
                    if n == "minecraft:sand" and sand.block(x, y - 1, z) == "minecraft:sand"
                    and sand.block(x, y - 2, z) == "minecraft:sand"
                    and sand.block(x, y + 1, z) in ("minecraft:air", "minecraft:water")), None)
        server.text("execute in minecraft:overworld run forceload add 352 320 367 335")
        before = server.text("execute if entity @e[type=minecraft:falling_block]")
        server.text(f"setblock {pos[0]} {pos[1] - 1} {pos[2]} minecraft:air")
        saw = False
        for _ in range(10):
            if "Test passed" in server.text(f"execute if entity @e[type=minecraft:falling_block]"):
                saw = True
                break
            time.sleep(0.2)
        print(f"[{version}] sand chunk: falling block entity appeared after removing support: {saw}")
        results["gravity"] = saw

        # 6. restart and reconnect
        for bot in bots:
            bot.quit()
        bots.clear()
        server.stop()
        server.start()
        c = botclient.Bot("BotA", server)
        bots.append(c)
        print(f"[{version}] reconnected after restart, chunks received {c.state()['chunksReceived']}")
        results["reconnect"] = True
        errors = [l for l in server.lines if ("ERROR" in l or "Exception" in l) and "oshi" not in l
                  and "Perflib" not in l and "win32" not in l.lower() and "jna" not in l.lower()]
        print(f"[{version}] server errors: {len(errors)}", errors[:3])
        results["no_errors"] = not errors
    finally:
        for bot in bots:
            bot.quit()
        server.stop()
    print(f"[{version}] RESULTS", results)
    return results


if __name__ == "__main__":
    version = sys.argv[1]
    run(version, 25640 if version == "1.21.11" else 25650)
