"""Real-server smoke test: python tools/compat_smoke.py <version>

Takes the shared heavy-test lock, starts the version's server with the mod, loads a few chunks, runs the
main commands (including a live edit and undo), and fails on errors in the log.
"""
import json
import os
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import coord
import mcserver

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")
RESULTS = Path(__file__).resolve().parent.parent / "test-results"
BAD = re.compile(r"\bERROR\b|Exception|Mixin apply failed|NoSuchMethod|NoSuchField|NoClassDef", re.I)


def main():
    version = sys.argv[1]
    checks = {}
    coord.wait_for_ram(4.5)
    if not coord.heavy_acquire("randomchunk"):
        raise SystemExit("heavy lock busy")
    server = mcserver.Server(f"smoke-{version}", version, port=25800 + len(version) * 7 % 90,
                             properties={"level-seed": "8675309"})
    try:
        server.setup()
        server.start()
        checks["loaded"] = "randomchunkworld" in server.log_text().lower() or "random chunk" in server.log_text().lower()
        out = server.text("randomchunks status")
        checks["status"] = "Random Chunk World" in out or "enabled" in out.lower()
        server.text("forceload add 0 0 160 160", 300)
        server.sprint(200)
        inspect = server.text("execute in minecraft:overworld positioned 8 64 8 run randomchunks inspect")
        checks["inspect"] = "minecraft:" in inspect
        stone = server.text("execute in minecraft:overworld run fill 8 70 8 8 70 8 minecraft:air")
        checks["menu"] = "nknown" not in server.text("randomchunks blacklist")
        checks["plan"] = "nknown" not in server.text("randomchunks plan 0 0 3 3")
        edit = server.text("execute in minecraft:overworld positioned 40 64 40 run randomchunks setblock minecraft:glass", 120)
        confirm = server.text("randomchunks confirm", 120)
        server.sprint(60)
        checks["live_edit"] = "glass" in (edit + confirm).lower() or "queued" in confirm.lower()
        undo = server.text("randomchunks undo", 120)
        server.sprint(60)
        checks["undo"] = "undo" in undo.lower() or "restor" in undo.lower()
        checks["no_errors"] = not [l for l in server.lines if BAD.search(l) and "ignoring" not in l.lower()]
        RESULTS.mkdir(exist_ok=True)
        detail = {"inspect": inspect[:200], "edit": (edit + confirm)[:300], "undo": undo[:200]}
        print(version, checks, detail)
        (RESULTS / f"smoke-{version}.json").write_text(json.dumps({"version": version, "checks": checks,
                                                                      "detail": detail}, indent=1))
        return all(checks.values())
    finally:
        server.stop()
        server.kill()
        coord.heavy_release()


sys.exit(0 if main() else 1)
