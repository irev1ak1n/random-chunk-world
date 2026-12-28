"""Copies the built jars into dist/ with checksums, and checks they hold what a release needs."""
import hashlib
import json
import re
import shutil
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VERSIONS = json.loads((ROOT / "versions.json").read_text())
MOD_VERSION = re.search(r"^mod_version=(\S+)", (ROOT / "gradle.properties").read_text(), re.M)[1]


def main():
    dist = ROOT / "dist"
    shutil.rmtree(dist, ignore_errors=True)
    dist.mkdir()
    lines = []
    for version in VERSIONS:
        row = VERSIONS[version]
        name = f"random-chunk-world-mc{row.get('jarName', version)}-{MOD_VERSION}.jar"
        source = ROOT / "versions" / "build" / version / "build" / "libs" / name
        if not source.exists():
            raise SystemExit(f"missing {source}; run gw.ps1 build first")
        with zipfile.ZipFile(source) as jar:
            names = set(jar.namelist())
            for required in ("fabric.mod.json", "randomchunkworld.mixins.json", "LICENSE"):
                assert required in names, f"{name} lacks {required}"
            assert not any("junit" in n or "mineflayer" in n for n in names), "test code leaked into the jar"
            mod = json.loads(jar.read("fabric.mod.json"))
            assert mod["depends"]["minecraft"] == row.get("mcRange", version), mod["depends"]
        shutil.copy(source, dist / name)
        digest = hashlib.sha256(source.read_bytes()).hexdigest()
        lines.append(f"{digest}  {name}")
        print(f"{name}: {source.stat().st_size // 1024} KiB, minecraft {mod['depends']['minecraft']}")
    (dist / "SHA256SUMS").write_bytes(("\n".join(lines) + "\n").encode())


if __name__ == "__main__":
    main()
