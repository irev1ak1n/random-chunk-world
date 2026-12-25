"""Stops test servers this project started and left behind, using the pids mcserver.py recorded."""
import os
import subprocess
from pathlib import Path

LIST = Path(__file__).resolve().parent.parent / "tmp" / "mypids.txt"

if LIST.exists():
    for line in LIST.read_text().split():
        out = subprocess.run(["tasklist", "/FI", f"PID eq {line}", "/FO", "CSV", "/NH"], capture_output=True, text=True).stdout
        if "java.exe" in out:
            subprocess.run(["taskkill", "/F", "/PID", line], capture_output=True)
            print("stopped leftover test server", line)
    LIST.unlink()
