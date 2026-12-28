# Thalassa
# woldan wno91x xafterman xaeonn
# Copyright 2026. All rights reserved.
"""Makes the same land with and without the mod, side by side, and compares it block for block.

    python tools/port.py fabric 1.20.1 1.21.4      these game versions
    python tools/port.py forge                     every version the loader has
"""
import re
import shutil
import subprocess
import sys
from pathlib import Path

import buildmod

ROOT = buildmod.ROOT


def start(loader, game, *more):
    return subprocess.Popen([sys.executable, "-B", str(ROOT / "tools" / "play.py"), str(ROOT / "scripts" / "port.txt"), "--loader", loader, "--game", game,
                             "--wait", "240", *more], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors="replace")


def main():
    loader, *games = sys.argv[1:]
    kind = "fabric" if loader == "quilt" else loader
    bad = []
    for game in games or [t[2] for t in buildmod.TARGETS if t[1] == kind]:
        both = [start(loader, game, "--without", "--name", "without"), start(loader, game, "--name", "with")]
        said = [one.communicate()[0] for one in both]
        runs = [re.search(r"[A-Z]:\\\S+\\runs\\[^\s,]+", text) for text in said]
        good = not any(one.returncode for one in both)
        text = ""
        if all(runs):
            done = subprocess.run([sys.executable, "-B", str(ROOT / "tools" / "compare.py"), runs[0][0], runs[1][0]], capture_output=True, text=True)
            good &= done.returncode == 0
            text = done.stdout + done.stderr
        print(f"#### {loader} {game}: {'the same world' if good else 'NOT GOOD'}")
        if good:
            print("%d files, %d blocks" % (text.count("the same"), sum(int(n) for n in re.findall(r"(\d+) blocks,", text))))
            for run in runs:
                shutil.rmtree(Path(run[0]), ignore_errors=True)
        else:
            bad.append(game)
            print(*said, text, sep="\n")
        sys.stdout.flush()
    sys.exit(bool(bad))


if __name__ == "__main__":
    main()
