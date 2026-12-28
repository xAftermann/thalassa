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
import play

ROOT = buildmod.ROOT


def start(loader, game, *more):
    return subprocess.Popen([sys.executable, "-B", str(ROOT / "tools" / "play.py"), str(ROOT / "scripts" / "port.txt"), "--loader", loader, "--game", game,
                             "--wait", "900", *more], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors="replace")


def main():
    loader, *games = sys.argv[1:]
    kind = "fabric" if loader == "quilt" else loader
    bad = []
    for game in games or [t[2] for t in buildmod.TARGETS if t[1] == kind]:
        if play.playing():
            sys.exit(f"The player opened a game, stopped before {loader} {game}")
        # Once, before two clients want it at the same time
        play.profile(game, loader)
        ways = [("--without", "--name", "without"), ("--name", "with")]
        both = [start(loader, game, *way) for way in ways]
        said = [one.communicate()[0] for one in both]
        for i, way in enumerate(ways):
            # 26.3 crashes in native code while it starts, without this mod as well, so it gets a few tries
            for _ in range(10):
                if re.search("0xc0000(005|409)", said[i]):
                    print(f"{loader} {game} {way[-1]}: the game crashed while it started, once more", flush=True)
                    both[i] = start(loader, game, *way)
                    said[i] = both[i].communicate()[0]
        runs = [re.search(r"[A-Z]:\\\S+\\runs\\[^\s,]+", text) for text in said]
        good = not any(one.returncode for one in both)
        text = ""
        if all(runs):
            done = subprocess.run([sys.executable, "-B", str(ROOT / "tools" / "compare.py"), runs[0][0], runs[1][0], *(["--spawners"] if "forge" in loader else [])], capture_output=True, text=True)
            good &= done.returncode == 0
            text = f"{done.stdout}{done.stderr}comparison ended with {done.returncode}\n"
        print(f"#### {loader} {game}: {'the same world' if good else 'NOT GOOD'}")
        if good:
            print("%d files, %d blocks" % (text.count("the same"), sum(int(n) for n in re.findall(r"(\d+) blocks,", text))))
            for run in runs:
                shutil.rmtree(Path(run[0]), ignore_errors=True)
        else:
            bad.append(game)
            print(*said, *(one.returncode for one in both), text, sep="\n")
        sys.stdout.flush()
    sys.exit(bool(bad))


if __name__ == "__main__":
    main()
