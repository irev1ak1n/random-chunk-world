"""A connected player and live chunk edits: refusals around a player, and what the client sees after setblock and undo.

Usage: python tools/live_play.py <version>
"""
import os
import random
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import botclient
import mcserver
from verify import load, read

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")


def short(name):
    return (name or "").replace("minecraft:", "")


def run(version):
    port = mcserver.port_for(version, 25660, 25670)
    server = mcserver.Server(f"liveplay-{version}", version, port=port, properties={"level-seed": "4242"})
    server.setup(config="{}")
    server.start()
    results = {}
    bots = []
    try:
        load(server, "minecraft:overworld", 38, 38, 42, 42)
        a = botclient.Bot("BotA", server)
        bots.append(a)
        server.text("op BotA")
        server.text("gamemode creative BotA")
        server.text("tp BotA 648 200 648")
        time.sleep(6)

        out = server.text("execute as BotA at BotA run randomchunks setblock lava")
        out2 = server.text("execute as BotA at BotA run randomchunks setblock diamond_block")
        print("held-block form without a block item:", out2[:100].replace("\n", " | "))
        out = server.text("randomchunks setblock lava 40 40")
        results["refuses_lava_around_player"] = "standing in this chunk" in out
        print(f"[{version}] lava with a player inside:", out[:140].replace("\n", " | "))

        server.text("give BotA minecraft:emerald_block 1")
        time.sleep(1)
        a.call("equip", item="emerald_block")
        time.sleep(1)
        out = server.text("execute as BotA at BotA run randomchunks setblock")
        results["held_block_warns"] = "WARNING" in out and "emerald_block" in out
        print(f"[{version}] held block:", out[:160].replace("\n", " | "))
        server.text("randomchunks cancel")

        rng = random.Random(3)
        samples = [(rng.randrange(640, 656), rng.randrange(40, 110), rng.randrange(640, 656)) for _ in range(80)]
        before = [short(n) for n in a.call("blocks", positions=[list(p) for p in samples])]
        server.text("execute as BotA at BotA run randomchunks setblock glass")
        server.text("execute as BotA at BotA run randomchunks confirm")
        time.sleep(10)
        after = [short(n) for n in a.call("blocks", positions=[list(p) for p in samples])]
        changed = sum(1 for x, y in zip(before, after) if x != y)
        glass = sum(1 for n in after if n == "glass")
        server.text("save-all flush")
        time.sleep(3)
        saved = read(server, "minecraft:overworld")[(40, 40)]
        wrong = sum(1 for p, n in zip(samples, after) if n and short(saved.block(p[0] - 640, p[1], p[2] - 640)) != n)
        print(f"[{version}] client after setblock glass: {changed} of {len(samples)} sampled blocks changed, {glass} glass, "
              f"{wrong} differ from the saved chunk")
        results["client_sees_edit"] = glass > 10 and wrong == 0

        server.text("randomchunks undo")
        time.sleep(10)
        back = [short(n) for n in a.call("blocks", positions=[list(p) for p in samples])]
        print(f"[{version}] client after undo: {sum(1 for x, y in zip(before, back) if x != y)} of {len(samples)} differ from before")
        results["client_sees_undo"] = back == before
        st = a.state()
        print("   state:", {k: v for k, v in st.items() if k in ("dimension", "gameMode", "health")})
        errors = [l for l in server.lines if ("ERROR" in l or "Exception" in l) and "oshi" not in l
                  and "Perflib" not in l and "win32" not in l.lower() and "jna" not in l.lower()]
        print(f"[{version}] server errors: {len(errors)}", errors[:3])
        results["no_errors"] = not errors
    finally:
        for bot in bots:
            bot.quit()
        server.stop()
    print(f"[{version}] RESULTS", results)


run(sys.argv[1])
