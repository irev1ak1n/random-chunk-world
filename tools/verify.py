"""Dedicated-server checks that read the saved world files. No client is connected."""
import json
import math
import os
import sys
import time
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import anvil
import mcserver

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")

FLUIDS = {"minecraft:water", "minecraft:lava"}
# blocks the mod keeps on purpose, so they may sit inside any chunk
KEPT = {"minecraft:bedrock", "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel",
        "minecraft:spawner", "minecraft:end_portal_frame", "minecraft:vault", "minecraft:trial_spawner",
        "minecraft:ender_chest", "minecraft:decorated_pot", "minecraft:suspicious_sand",
        "minecraft:suspicious_gravel", "minecraft:nether_portal", "minecraft:end_gateway",
        "minecraft:end_portal", "minecraft:reinforced_deepslate", "minecraft:iron_bars",
        # natural fluids stay as generated in every chunk
        "minecraft:water", "minecraft:lava", "minecraft:kelp", "minecraft:kelp_plant", "minecraft:seagrass",
        "minecraft:tall_seagrass", "minecraft:bubble_column"}


def new_server(version, name, config, port, seed="8675309"):
    server = mcserver.Server(name, version, port=port, properties={"level-seed": seed})
    server.setup(config=json.dumps(config))
    return server


def load(server, dim, x1, z1, x2, z2):
    server.forceload(x1, z1, x2, z2, dimension=dim)


def read(server, dim, reduce=None):
    server.command("save-all flush", 180)
    return anvil.read_world(server.dir / "world", dim, reduce=reduce)


def dry_top_tnt(chunk):
    """The highest TNT block with air above it and no water within two blocks (explosions do nothing under water)."""
    best = None
    for (x, y, z), n in chunk.blocks():
        if n != "minecraft:tnt" or chunk.block(x, y + 1, z) != "minecraft:air" or not (321 <= x <= 333 and 321 <= z <= 333):
            continue
        near = {chunk.block(x + dx, y + dy, z + dz) for dx in (-2, 0, 2) for dy in (-2, 0, 2, 3) for dz in (-2, 0, 2)}
        if "minecraft:water" in near:
            continue
        if best is None or y > best[1]:
            best = (x, y, z)
    return best


def composition(chunk):
    counts = Counter()
    for _, name in chunk.blocks():
        if name not in ("minecraft:air", "minecraft:cave_air", "minecraft:void_air"):
            counts[name] += 1
    return counts


def reaction(name, mark):
    """Fluids that flowed in from a neighbour, and what they turn into on contact."""
    if name in FLUIDS or name in ("minecraft:obsidian", "minecraft:cobblestone", "minecraft:stone", "minecraft:basalt"):
        return True
    # budding amethyst grows buds
    if "amethyst" in name:
        return True
    # water washes cobweb away
    if mark in ("minecraft:cobweb", "minecraft:powder_snow") and name == mark:
        return True
    if mark and mark.endswith("_concrete_powder") and name == mark.replace("_powder", ""):
        return True
    # Random ticks: covered grass and mycelium turn to dirt, copper weathers.
    if name == "minecraft:dirt" and mark in ("minecraft:grass_block", "minecraft:mycelium", "minecraft:podzol"):
        return True
    if mark in ("minecraft:grass_block", "minecraft:mycelium") and name == mark:
        return True
    if mark and mark.endswith("_nylium") and name in ("minecraft:netherrack", mark):
        return True
    if mark and mark.endswith("_concrete_powder") and name == mark:
        return True
    return "copper" in name and "copper" in (mark or "")


def check_one_material(chunks, label):
    bad = []
    marks = {}
    for (x, z), chunk in chunks.items():
        mark = chunk.mark()
        marks[(x, z)] = mark
        counts = composition(chunk)
        extra = {n: c for n, c in counts.items() if n != mark and n not in KEPT and not reaction(n, mark)}
        if mark is None:
            bad.append(((x, z), "no mark"))
        elif mark == "minecraft:air" and extra:
            bad.append(((x, z), f"void chunk holds {dict(list(extra.items())[:4])}"))
        elif mark != "minecraft:air" and extra:
            # fluids of the chunk beside other things are only a problem if they are solid leftovers
            bad.append(((x, z), f"{mark} chunk also holds {dict(list(extra.items())[:4])}"))
    print(f"[{label}] {len(chunks)} chunks, {len(bad)} with a second material")
    for item in bad[:8]:
        print("   ", item)
    return marks, bad


def strip(counts):
    return {n: c for n, c in counts.items() if n not in FLUIDS and not n.endswith("_concrete")
            and n not in ("minecraft:obsidian", "minecraft:cobblestone", "minecraft:stone")}


def run_overworld(version, port):
    # structures are fully randomized here so a chunk really holds one material
    config = {"fluids": {"mode": "contained"}, "structures": {"mode": "full"}, "debug": {"logging": True}}
    server = new_server(version, f"verify-{version}-ow", config, port)
    server.start()
    try:
        load(server, "minecraft:overworld", -4, -4, 3, 3)
        chunks = read(server, "minecraft:overworld")
        marks, bad = check_one_material(chunks, f"{version} overworld")
        print("   materials:", Counter(marks.values()).most_common(8))
        errors = [l for l in server.lines if "ERROR" in l or "Exception" in l]
        print(f"[{version}] errors in log: {len(errors)}", errors[:3])
        return marks, bad
    finally:
        server.stop()
    return None


def run_forced(version, port):
    """Forced chunk types in the Nether and Overworld, including persistence of Nether water."""
    forced = []
    kinds = {0: "minecraft:water", 1: "minecraft:lava", 2: "minecraft:air", 3: "minecraft:tnt",
             4: "minecraft:sand", 5: "minecraft:diamond_block"}
    for x, block in kinds.items():
        forced.append(f"minecraft:the_nether {x} 0 {block}")
        forced.append(f"minecraft:overworld {x} 8 {block}")
    config = {"debug": {"forcedChunks": forced}, "fluids": {"mode": "natural"}}
    server = new_server(version, f"verify-{version}-forced", config, port)
    server.start()
    results = {}
    try:
        load(server, "minecraft:the_nether", 0, 0, 5, 0)
        load(server, "minecraft:overworld", 0, 8, 5, 8)
        # let the fluids that natural mode started finish flowing before anything is counted
        server.sprint(400)
        chunks_n = read(server, "minecraft:the_nether")
        chunks_o = read(server, "minecraft:overworld")
        for x, block in kinds.items():
            for label, chunks, z in (("nether", chunks_n, 0), ("overworld", chunks_o, 8)):
                chunk = chunks.get((x, z))
                counts = composition(chunk) if chunk else Counter()
                results[(label, x)] = counts
                top = counts.most_common(3)
                print(f"[{version}] {label} chunk {x},{z} forced {block}: {top}")
        water_before = results[("nether", 0)].get("minecraft:water", 0)
        server.stop()
        server.start()
        chunks_n = read(server, "minecraft:the_nether")
        water_after = composition(chunks_n[(0, 0)]).get("minecraft:water", 0)
        print(f"[{version}] nether water blocks before restart {water_before}, after {water_after}")
        live = server.text("execute in minecraft:the_nether if block 8 40 8 minecraft:water")
        print(f"[{version}] live check:", live)
        errors = [l for l in server.lines if "ERROR" in l or "Exception" in l]
        print(f"[{version}] errors in log: {len(errors)}", errors[:3])
        return results, water_before, water_after
    finally:
        server.stop()


def spikes():
    out = []
    for i in range(10):
        angle = 2 * math.pi * i / 10
        out.append((int(math.floor(42 * math.cos(angle))), int(math.floor(42 * math.sin(angle))),
                    76 + i * 3, 2 + i // 3))
    return out


def run_end(version, port):
    forced = [f"minecraft:the_end {x} {z} minecraft:air" for x in range(-4, 5) for z in range(-4, 5)]
    config = {"debug": {"forcedChunks": forced}}
    server = new_server(version, f"verify-{version}-end", config, port)
    server.start()
    try:
        load(server, "minecraft:the_end", -4, -4, 4, 4)
        chunks = read(server, "minecraft:the_end")
        ok = True
        caged = 0
        for cx, cz, _, radius in spikes():
            chunk = chunks.get((cx >> 4, cz >> 4))
            if chunk is None:
                print(f"[{version}] tower at {cx},{cz}: chunk missing")
                ok = False
                continue
            # the crystal base is the highest bedrock in the column
            # vanilla rounds some centres one block off what a plain cosine gives, so search a 3x3
            base = None
            for ox in (0, -1, 1):
                for oz in (0, -1, 1):
                    c = chunks.get(((cx + ox) >> 4, (cz + oz) >> 4))
                    found = c and next((y for y in range(130, 40, -1)
                                        if c.block(cx + ox, y, cz + oz) == "minecraft:bedrock"), None)
                    if found and base is None:
                        base, chunk, cx, cz = found, c, cx + ox, cz + oz
            core = chunk.block(cx, base - 6, cz) if base else None
            deep = chunk.block(cx, 60, cz)
            bars = sum(1 for dx in range(-3, 4) for dz in range(-3, 4)
                       if (cx + dx) >> 4 == cx >> 4 and (cz + dz) >> 4 == cz >> 4
                       and chunk.block(cx + dx, base + 2, cz + dz) == "minecraft:iron_bars") if base else 0
            print(f"[{version}] tower {cx},{cz}: base y {base}, core {core}, y60 {deep}, cage bars in chunk {bars}")
            ok &= base is not None and core == "minecraft:obsidian" and deep == "minecraft:obsidian"
            caged += bars > 0
        # only the first few crystals are caged in vanilla
        ok &= caged >= 2
        centre = chunks.get((0, 0))
        print(f"[{version}] End centre chunk 0,0 mark {centre.mark() if centre else None} (forced void is overridden "
              f"only by the safe rule if configured)")
        return ok
    finally:
        server.stop()


def run_spawn_and_commands(version, port):
    ok = True
    for seed in ("1", "22", "333"):
        # Void, lava, water and TNT chunks forced around the origin make the spawn search work for its result.
        specials = ["minecraft:air", "minecraft:lava", "minecraft:water", "minecraft:tnt"]
        forced = [f"minecraft:overworld {x} {z} {specials[(x * 3 + z) % 4 if (x * 3 + z) % 4 >= 0 else 0]}"
                  for x in range(-3, 4) for z in range(-3, 4)]
        config = {"debug": {"logging": False, "forcedChunks": forced}}
        server = new_server(version, f"verify-{version}-spawn", config, port, seed=seed)
        server.start()
        try:
            deadline = time.time() + 90
            while time.time() < deadline and not any("spawn safety" in l for l in server.lines):
                time.sleep(2)
            moved = [l for l in server.lines if "spawn safety" in l]
            inspect = server.text("randomchunks inspect")
            assigned = next((l.strip() for l in inspect.splitlines() if "assigned:" in l), "no assigned line")
            print(f"[{version}] seed {seed}: {moved[-1][-70:] if moved else 'no spawn line'} | {assigned}")
            ok &= "assigned:" in inspect and not any(c in inspect for c in ("category void", "category water",
                                                       "category lava", "category tnt"))
            if seed == "1":
                for command in ("randomchunks help", "randomchunks status", "randomchunks locate lava",
                                "randomchunks locate diamond_block 20", "randomchunks locate nonsense",
                                "randomchunks stats", "randomchunks reload",
                                "randomchunks disable", "randomchunks enable"):
                    print(f"  > {command}")
                    for line in server.command(command)[:4]:
                        print("     ", line[:150])
        finally:
            server.stop()
    return ok


def locate_structure(server, structure, dim, near="0 64 0"):
    import re
    out = server.text(f"execute in {dim} positioned {near} run locate structure {structure}", 300)
    m = re.search(r"\[(-?\d+), (?:~|-?\d+), (-?\d+)\]", out)
    return (int(m[1]), int(m[2])) if m else None


def run_progression(version, port):
    """Stronghold frames and the blaze spawner survive, also when the surrounding chunks are void or water."""
    targets = (("minecraft:stronghold", "minecraft:overworld", "minecraft:end_portal_frame", 12),
               ("minecraft:fortress", "minecraft:the_nether", "minecraft:spawner", 1))
    probe = new_server(version, f"verify-{version}-prog", {}, port, seed="2024")
    probe.start()
    try:
        spots = {t[0]: locate_structure(probe, t[0], t[1]) for t in targets}
    finally:
        probe.stop()
    print(f"[{version}] structures at {spots}")
    ok = all(spots.values())
    for label, forced_block in (("as assigned", None), ("forced void", "minecraft:air"),
                                ("forced water", "minecraft:water")):
        for structure, dim, block, expect in targets:
            if not spots[structure]:
                continue
            cx, cz = spots[structure][0] >> 4, spots[structure][1] >> 4
            config = {}
            if forced_block:
                config["debug"] = {"forcedChunks": [f"{dim} {x} {z} {forced_block}"
                                                   for x in range(cx - 5, cx + 6) for z in range(cz - 5, cz + 6)]}
            server = new_server(version, f"verify-{version}-prog", config, port, seed="2024")
            server.start()
            try:
                load(server, dim, cx - 4, cz - 4, cx + 4, cz + 4)
                chunks = read(server, dim)
                found = sum(composition(c).get(block, 0) for k, c in chunks.items()
                            if abs(k[0] - cx) <= 4 and abs(k[1] - cz) <= 4)
                print(f"   {structure} {label}: {block} count {found} (need at least {expect})")
                ok &= found >= expect
                if block == "minecraft:end_portal_frame":
                    frames = [(x, y, z, c) for k, c in chunks.items() for (x, y, z), n in c.blocks() if n == block]
                    lava = sum(composition(c).get("minecraft:lava", 0) for k, c in chunks.items()
                               if abs(k[0] - cx) <= 1 and abs(k[1] - cz) <= 1)
                    floor = sum(1 for x, y, z, c in frames if c.block(x, y - 2, z) not in
                                ("minecraft:air", "minecraft:cave_air", "minecraft:water"))
                    print(f"      frames with a floor two blocks under them: {floor}/{len(frames)}")
                    ok &= floor >= len(frames) - 2 or forced_block is None
            finally:
                server.stop()
    return ok


def run_dragon(version, port):
    """Starts the real dragon fight with a bot in a hostile End and checks crystals, kill and exit portal."""
    import botclient
    import re
    forced = [f"minecraft:the_end {x} {z} minecraft:air" for x in range(-6, 7) for z in range(-6, 7)
              if not (-1 <= x <= 0 and -1 <= z <= 0)]
    config = {"debug": {"forcedChunks": forced}, "spawnSafety": {"enabled": False}}
    server = new_server(version, f"verify-{version}-dragon", config, port, seed="77")
    server.start()
    bot = None
    out = {}
    try:
        load(server, "minecraft:the_end", -6, -6, 6, 6)
        bot = botclient.Bot("Slayer", server)
        server.text("op Slayer")
        server.text("gamemode creative Slayer")
        server.text("execute in minecraft:the_end run tp Slayer 0 70 0")
        time.sleep(15)

        server.text("scoreboard objectives add c dummy")

        def count(selector):
            server.text(f"execute in minecraft:the_end store result score #n c if entity {selector}")
            text = server.text("scoreboard players get #n c")
            m = re.search(r"has (-?\d+)", text)
            return int(m[1]) if m else -1

        out["dragon"] = count("@e[type=minecraft:ender_dragon]")
        out["crystals"] = count("@e[type=minecraft:end_crystal]")
        print(f"[{version}] dragon entities {out['dragon']}, end crystals {out['crystals']}")
        server.text("execute in minecraft:the_end run kill @e[type=minecraft:end_crystal]")
        time.sleep(1)
        server.text("execute in minecraft:the_end run kill @e[type=minecraft:ender_dragon]")
        time.sleep(30)
        out["dragon_after"] = count("@e[type=minecraft:ender_dragon]")
        found = []
        for dx, dz in ((0, 0), (2, 0), (0, 2), (-2, 0), (0, -2), (1, 1)):
            found += [(dx, y, dz) for y in range(40, 110) if "Test passed" in server.text(
                f"execute in minecraft:the_end if block {dx} {y} {dz} minecraft:end_portal")]
        print(f"[{version}] dragon left after the kill {out['dragon_after']}; exit portal blocks at {found[:3]}")
        out["portal"] = bool(found)
        errors = [l for l in server.lines if ("ERROR" in l or "Exception" in l) and "oshi" not in l
                  and "Perflib" not in l and "jna" not in l.lower() and "win32" not in l.lower()]
        print(f"[{version}] errors: {len(errors)}", errors[:3])
    finally:
        if bot:
            bot.quit()
        server.stop()
    return out


def water_by_chunk(chunks):
    return {k: composition(c).get("minecraft:water", 0) for k, c in chunks.items()}


def leak_steps(server, label_prefix, center, version, mode):
    """Water per chunk after generation and after two stretches of ticks."""
    out = {}
    for label, ticks in [("generated", None), ("after 600 ticks", 600), ("after 6000 ticks", 6000)]:
        if ticks:
            server.sprint(ticks)
        out[label] = water_by_chunk(read(server, "minecraft:overworld"))
    return out


def run_leak(version, port):
    """Water chunk ringed by stone chunks: how much more water ends up outside it than with a stone centre.

    Natural water stays in every chunk now, so a control world with a stone centre gives the baseline.
    """
    ring = [f"minecraft:overworld {x} {z} minecraft:stone"
            for x in range(-3, 4) for z in range(-3, 4) if (x, z) != (0, 0)]
    results = {}
    for mode in ("contained", "controlled", "natural"):
        # the control has the same fluid mode, so natural water behaves the same in both worlds
        control_config = {"debug": {"forcedChunks": ring + ["minecraft:overworld 0 0 minecraft:stone"]},
                          "fluids": {"mode": mode}}
        control_server = new_server(version, f"verify-{version}-leak-control", control_config, port)
        control_server.start()
        try:
            load(control_server, "minecraft:overworld", -2, -2, 2, 2)
            control = leak_steps(control_server, "control", (0, 0), version, "control")
        finally:
            control_server.stop()
        config = {"debug": {"forcedChunks": ring + ["minecraft:overworld 0 0 minecraft:water"]},
                  "fluids": {"mode": mode}}
        server = new_server(version, f"verify-{version}-leak-{mode}", config, port)
        server.start()
        try:
            load(server, "minecraft:overworld", -2, -2, 2, 2)
            steps = leak_steps(server, mode, (0, 0), version, mode)
            for label, water in steps.items():
                inside = water.get((0, 0), 0)
                extra = {k: v - control[label].get(k, 0) for k, v in water.items()
                         if k != (0, 0) and max(abs(k[0]), abs(k[1])) <= 3 and v != control[label].get(k, 0)}
                gained = sum(v for v in extra.values() if v > 0)
                print(f"[{version}] {mode:10} {label:17} water in centre {inside:6}, "
                      f"outside beyond the control {gained:6} in {sum(1 for v in extra.values() if v > 0)} chunks")
                results[(mode, label)] = (inside, gained)
        finally:
            server.stop()
    return results


def run_restart(version, port):
    """Reload the same area after a restart, then a larger one, and explain every difference."""
    config = {"fluids": {"mode": "contained"}}
    server = new_server(version, f"verify-{version}-restart", config, port)
    server.start()
    try:
        load(server, "minecraft:overworld", -4, -4, 3, 3)
        first = read(server, "minecraft:overworld")
        before = {k: composition(c) for k, c in first.items()}
        marks = {k: c.mark() for k, c in first.items()}
        server.stop()
        server.start()
        load(server, "minecraft:overworld", -4, -4, 3, 3)
        same = read(server, "minecraft:overworld")
        diffs = [k for k in before if composition(same[k]) != before[k]]
        remarked = [k for k in marks if same[k].mark() != marks[k]]
        print(f"[{version}] same area after restart: {len(diffs)} of {len(before)} chunks differ, "
              f"{len(remarked)} re-marked")
        for k in diffs[:6]:
            a, b = before[k], composition(same[k])
            print("   same-area diff", k, marks[k], {n: (a.get(n, 0), b.get(n, 0)) for n in set(a) | set(b) if a.get(n, 0) != b.get(n, 0)})
        stats = server.text("randomchunks stats")
        print(f"[{version}] stats after restart: {stats}")
        load(server, "minecraft:overworld", -6, -6, 5, 5)
        wider = read(server, "minecraft:overworld")
        unexplained = []
        for k in before:
            after = composition(wider[k])
            for name in set(before[k]) | set(after):
                if before[k].get(name, 0) != after.get(name, 0) and not reaction(name, marks[k]):
                    unexplained.append((k, marks[k], name, before[k].get(name, 0), after.get(name, 0)))
        print(f"[{version}] larger area: {len(unexplained)} changes that are not fluid reactions")
        for item in unexplained[:6]:
            print("   ", item)
        return len(diffs), len(remarked), len(unexplained)
    finally:
        server.stop()


if __name__ == "__main__":
    version = sys.argv[1]
    which = sys.argv[2:] or ["overworld", "forced", "end"]
    base = mcserver.port_for(version, 25610, 25620)
    if "overworld" in which:
        run_overworld(version, base)
    if "forced" in which:
        run_forced(version, base + 1)
    if "spawn" in which:
        print("spawn safe and commands ran:", run_spawn_and_commands(version, base + 3))
    if "progression" in which:
        print("progression ok:", run_progression(version, base + 4))
    if "dragon" in which:
        print("dragon:", run_dragon(version, base + 5))
    if "leak" in which:
        run_leak(version, base + 6)
    if "restart" in which:
        run_restart(version, base + 7)
    if "end" in which:
        print("end towers intact:", run_end(version, base + 2))

