"""Progress markers other sessions can read: tmp/coord/*.json plus empty phase marker files."""
import json
import sys
import time
from pathlib import Path

DIR = Path(__file__).resolve().parent.parent / "tmp" / "coord"
DEV_HOURS = 6
VALIDATION_HOURS = 2


def now():
    return time.strftime("%Y-%m-%d %H:%M:%S")


def write(name, **data):
    DIR.mkdir(parents=True, exist_ok=True)
    data["updated"] = now()
    (DIR / name).write_text(json.dumps(data, indent=2), encoding="utf-8")


def start_dev():
    t = time.time()
    write("phase1.started", started=now(), devDeadline=time.strftime("%Y-%m-%d %H:%M", time.localtime(t + 5.5 * 3600)),
          hardDeadline=time.strftime("%Y-%m-%d %H:%M", time.localtime(t + DEV_HOURS * 3600)),
          note="compat expansion running; heavy tests run one server at a time")
    write("status.json", phase="phase1-dev", started=now())


def finish(phase, **data):
    write(f"{phase}.done", finished=now(), **data)
    write("status.json", phase=f"{phase}-done", finished=now())


if __name__ == "__main__":
    {"start": start_dev, "waiting": lambda: write("status.json", phase="waiting-for-oneblock")}[sys.argv[1]]()
