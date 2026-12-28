# Thalassa
# woldan wno91x xafterman xaeonn
# Copyright 2026. All rights reserved.
"""Runs tools/buildmod.py or the unit tests, but never next to a game or a test client, and gives up when the player opens a game.

    python tools/build.py fabric-1.21             these targets into dist, without a name all of them
    python tools/build.py fabric-1.21 --driver    the test driver of these targets
    python tools/build.py test                    unit tests
"""
import os
import re
import subprocess
import sys
import time
from pathlib import Path

import play

ROOT = play.ROOT


def jdk():
    homes = [Path(os.environ["JAVA_HOME"])] if os.environ.get("JAVA_HOME") else []
    for base in (Path(os.environ.get("ProgramFiles", "C:/Program Files")), Path("/usr/lib/jvm")):
        homes += sorted(base.glob("Eclipse Adoptium/*")) + sorted(base.glob("Java/*"))
    homes += play.HOME.glob("runtime/*/*/*")
    for home in homes:
        if (home / "bin" / ("javac.exe" if os.name == "nt" else "javac")).is_file() and re.search(r'JAVA_VERSION="2[1-9]', (home / "release").read_text(encoding="utf-8", errors="replace")):
            return home
    sys.exit("A JDK 21 or newer is needed, set JAVA_HOME")


def main():
    if play.playing() or play.games(tests=False) or play.measuring():
        sys.exit("A game is open on this machine, nothing is built")
    command = [sys.executable, "-B", str(ROOT / "tools" / "buildmod.py"), *sys.argv[1:]]
    if sys.argv[1:] == ["test"]:
        command = [str(ROOT / "gradlew.bat"), "--no-daemon", "--console=plain", "--priority=low", "test"]
    # Gradle and all it starts run below normal, so the machine stays usable
    process = subprocess.Popen(command, cwd=ROOT, env={**os.environ, "JAVA_HOME": str(jdk())}, creationflags=0x4000)
    while process.poll() is None:
        time.sleep(1)
        if play.playing():
            subprocess.run(["taskkill", "/PID", str(process.pid), "/T", "/F"], capture_output=True)
            sys.exit("The player opened a game, the build was given up")
    sys.exit(process.returncode)


if __name__ == "__main__":
    main()
