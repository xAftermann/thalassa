# Thalassa
# woldan wno91x xafterman xaeonn
# Copyright 2026. All rights reserved.
"""Runs one script with and without the mod side by side and compares the chunks. All further arguments go to tools/play.py.

    python tools/pair.py scripts/same.txt --mods lithium
"""
import re
import subprocess
import sys

from buildmod import ROOT


def main():
    more = sys.argv[1:]
    plain = list(more)
    if "--jar" in plain:
        at = plain.index("--jar")
        del plain[at:at + 2]
    both = [subprocess.Popen([sys.executable, "-B", str(ROOT / "tools" / "play.py"), *part, "--wait", "240"], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors="replace")
            for part in ([*plain, "--without", "--name", "without"], [*more, "--name", "with"])]
    said = [one.communicate()[0] for one in both]
    runs = [re.search(r"[A-Z]:\\\S+\\runs\\[^\s,]+", text) for text in said]
    good = all(runs) and not any(one.returncode for one in both)
    text = ""
    if all(runs):
        done = subprocess.run([sys.executable, "-B", str(ROOT / "tools" / "compare.py"), runs[0][0], runs[1][0]], capture_output=True, text=True)
        good &= done.returncode == 0
        text = done.stdout + done.stderr
    print(f"#### {' '.join(more)}: {'the same world' if good else 'NOT GOOD'}")
    print(*(() if good else said), text, sep="\n")
    sys.exit(not good)


if __name__ == "__main__":
    main()
