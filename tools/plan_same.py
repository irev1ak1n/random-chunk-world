"""Writes the plan of one area with the jar given in RCW_JAR (or the built one) and prints a hash; equal hashes mean an unchanged draw.

Usage: python tools/plan_same.py <version>
"""
import hashlib
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import mcserver

os.environ.setdefault("ACCEPT_MINECRAFT_EULA", "true")
os.environ.setdefault("JAVA_HOME_25_X64", r"D:\random-block-world\.jdks\jdk-25.0.5.1+2")

version = sys.argv[1]
server = mcserver.Server(f"plansame-{version}", version, port=mcserver.port_for(version, 25910, 25920), properties={"level-seed": "8675309"})
server.setup(config="{}")
server.start()
try:
    server.text("randomchunks plan -150 -150 150 150")
    data = (server.dir / "config" / "randomchunkworld-plan.txt").read_bytes()
    print(version, hashlib.sha256(data).hexdigest()[:16], len(data.splitlines()))
finally:
    server.stop()
