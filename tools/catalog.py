"""Starts a throwaway server and copies the mod's material catalog for the offline frequency report."""
import os
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import mcserver

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")

version = sys.argv[1]
port = int(sys.argv[2]) if len(sys.argv) > 2 else 25620
server = mcserver.Server(f"catalog-{version}", version, port=port)
server.setup()
server.start()
try:
    print(server.text("randomchunks catalog"))
finally:
    server.stop()
target = Path(__file__).parent.parent / "core" / "src" / "test" / "resources" / f"catalog-{version}.txt"
target.parent.mkdir(parents=True, exist_ok=True)
shutil.copy(server.dir / "config" / "randomchunkworld-catalog.txt", target)
print("copied", target)
