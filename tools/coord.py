"""Progress markers other sessions can read: tmp/coord/*.json. The 15:00 deadline wins over phase budgets."""
import ctypes
import json
import os
import sys
import time
from datetime import datetime, timedelta
from pathlib import Path

DIR = Path(__file__).resolve().parent.parent / "tmp" / "coord"
HARD = datetime(2026, 12, 28, 15, 0)
PACKAGING = timedelta(minutes=15)
DEV = timedelta(hours=4.5)
VALIDATION = timedelta(hours=2)
ONEBLOCK = timedelta(hours=4.5 + 1.5)
FMT = "%Y-%m-%d %H:%M"


def stamp(t):
    return t.strftime(FMT)


def write(name, **data):
    DIR.mkdir(parents=True, exist_ok=True)
    data["updated"] = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    (DIR / name).write_text(json.dumps(data, indent=2), encoding="utf-8")


def deadlines(start):
    last = HARD - PACKAGING
    dev_end = min(start + DEV, last - ONEBLOCK)
    return dev_end, min(max(dev_end, start) + VALIDATION, last)


def start_dev():
    t = datetime.now()
    dev_end, val_end = deadlines(t)
    feasible = dev_end > t + timedelta(hours=1)
    write("phase1.started", started=stamp(t), devEnd=stamp(dev_end), validationEnd=stamp(val_end),
          hardDeadline=stamp(HARD), feasible=feasible,
          note="phase1.done is written when expansion, packaging and commits end; OneBlock may start then")
    write("status.json", phase="phase1-dev", started=stamp(t), devEnd=stamp(dev_end), hardDeadline=stamp(HARD))


def finish(phase, **data):
    write(f"{phase}.done", finished=stamp(datetime.now()), **data)
    write("status.json", phase=f"{phase}-done", finished=stamp(datetime.now()))


def free_gb():
    class Mem(ctypes.Structure):
        _fields_ = [("len", ctypes.c_ulong), ("load", ctypes.c_ulong), ("total", ctypes.c_ulonglong),
                    ("avail", ctypes.c_ulonglong), ("pt", ctypes.c_ulonglong), ("pa", ctypes.c_ulonglong),
                    ("vt", ctypes.c_ulonglong), ("va", ctypes.c_ulonglong), ("ve", ctypes.c_ulonglong)]

    m = Mem()
    m.len = ctypes.sizeof(m)
    ctypes.windll.kernel32.GlobalMemoryStatusEx(ctypes.byref(m))
    return m.avail / 2**30


HEAVY = DIR / "heavy-server.lock"


def heavy_acquire(owner="randomchunk", wait=3600):
    """Exclusive lock shared with OneBlock; a lock untouched for 45 minutes is stale."""
    DIR.mkdir(parents=True, exist_ok=True)
    end = time.time() + wait
    while time.time() < end:
        if HEAVY.exists() and time.time() - HEAVY.stat().st_mtime > 45 * 60:
            HEAVY.unlink()
        try:
            fd = os.open(HEAVY, os.O_CREAT | os.O_EXCL | os.O_WRONLY)
        except FileExistsError:
            time.sleep(20)
            continue
        with os.fdopen(fd, "w") as f:
            json.dump({"owner": owner, "since": datetime.now().strftime("%Y-%m-%d %H:%M:%S"), "pid": os.getpid()}, f)
        return True
    return False


def heavy_release():
    HEAVY.unlink(missing_ok=True)


def wait_for_ram(min_gb=5, timeout=1800):
    end = time.time() + timeout
    while free_gb() < min_gb and time.time() < end:
        time.sleep(30)
    return free_gb() >= min_gb


if __name__ == "__main__":
    cmd = sys.argv[1]
    if cmd == "start":
        start_dev()
    elif cmd == "waiting":
        write("status.json", phase="waiting-for-oneblock", hardDeadline=stamp(HARD))
    elif cmd == "heavy-acquire":
        print("acquired" if heavy_acquire(*sys.argv[2:3]) else "timeout")
    elif cmd == "heavy-release":
        heavy_release()
    elif cmd == "ram":
        print(round(free_gb(), 1), "GB free")
    elif cmd == "plan":
        print(*deadlines(datetime.now()))
