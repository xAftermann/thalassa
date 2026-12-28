# Thalassa
# woldan wno91x xafterman xaeonn
# Copyright 2026. All rights reserved.
"""Starts the real game with the scripted driver of tools/driver and prints what it found.

In: a script of scripts/, one step a line, see Driver.run() for the words. Out: the lines of the driver, errors of the log, and chunk
files in the run folder that tools/compare.py reads.

    python tools/play.py scripts/speed.txt --without                    the game as it is
    python tools/play.py scripts/speed.txt                              with the jar of dist
    python tools/play.py scripts/speed.txt --game 1.20.1 --loader forge
    python tools/play.py scripts/speed.txt --mods sodium,lithium        next to other mods, taken from Modrinth
    python tools/play.py scripts/speed.txt --jars ../NeptuneWorld/dist/x.jar
    python tools/play.py scripts/speed.txt --config threads.steps=false
    python tools/play.py scripts/speed.txt --record                     a flight recording for tools/Hotspots.java

INVARIANT: the client runs on a desktop nobody sees and never touches the mouse. It never starts while the player has a game
open or another project tests, ends itself when a game is opened, and only processes this script started are ended.
"""
import argparse
import ctypes
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path

import buildmod
import hidden

ROOT = Path(__file__).resolve().parent.parent
PLAY = ROOT / "build" / "play"
# Libraries and mods of others stay here and never get into the jar. Shared with the test clients of the sister mods.
CACHE = Path.home() / ".gradle" / "caches" / "naiad-play"
HOME = Path(os.environ.get("APPDATA", str(Path.home()))) / ".minecraft"
LOADER = buildmod.LOADER
QUILT = "0.30.1"
# Forge and NeoForge are installed here and not in the folder of the player
SETUP = CACHE / "launcher"
RUNTIMES = {17: "java-runtime-gamma", 21: "java-runtime-delta", 25: "java-runtime-epsilon"}
OPTIONS = """onboardAccessibility:false
guiScale:2
soundCategory_master:0.0
pauseOnLostFocus:false
tutorialStep:none
enableVsync:false
maxFps:10
simulationDistance:5
skipMultiplayerWarning:true
"""
ENGINES = ("UnityWndClass", "UnrealWindow", "Valve001", "SDL_app", "RiotWindowClass")
KNOWN = {}


def games(tests=True):
    """Games that run on this machine. Test clients live in the temp folder or in build/play, tests=False leaves them out."""
    out = subprocess.run(["powershell", "-NoProfile", "-Command",
                          "Get-CimInstance Win32_Process -Filter \"Name='java.exe' or Name='javaw.exe'\" | ForEach-Object { $_.ProcessId.ToString() + ' ' + $_.CommandLine }"],
                         capture_output=True, text=True, encoding="utf-8", errors="replace").stdout
    folders = [str(Path(tempfile.gettempdir()).resolve()).lower(), "\\build\\play\\"]
    found = [line for line in out.splitlines() if "--gameDir" in line or "KnotClient" in line or "net.minecraft.client.main.Main" in line]
    return [line.split(" ", 1)[0] for line in found if tests or not any(f in line.lower().replace("/", "\\") for f in folders)]


def playing():
    """True while the player has a game on the screen. Cheap enough to ask all the time."""
    for pid, program, kind in hidden.windows():
        if program.endswith(("steamwebhelper.exe", "steam.exe")):
            # The shop and the list of games, drawn with the same library as many games
            continue
        # The lobby of League of Legends may stay open for days, the match is a program of its own
        if kind in ENGINES or "valorant" in program or program.endswith("league of legends.exe"):
            return True
        if kind == "GLFW30" or ".minecraft" in program:
            if pid not in KNOWN:
                KNOWN[pid] = str(pid) in games(tests=False)
            if KNOWN[pid]:
                return True
    return False


def measuring():
    """True while the client of Naiad runs, its numbers would suffer from any work next to it."""
    return any("neptunenaiad" in command(pid).lower() for pid in games())


def command(pid):
    return subprocess.run(["powershell", "-NoProfile", "-Command", f"(Get-CimInstance Win32_Process -Filter 'ProcessId={pid}').CommandLine"],
                          capture_output=True, text=True, encoding="utf-8", errors="replace").stdout


def load(seconds=4):
    """Part of the processor that is in use, from 0 to 1."""
    def times():
        values = [ctypes.c_uint64() for _ in range(3)]
        ctypes.windll.kernel32.GetSystemTimes(*map(ctypes.byref, values))
        return [v.value for v in values]
    first = times()
    time.sleep(seconds)
    idle, kernel, user = (b - a for a, b in zip(first, times()))
    return 1 - idle / max(1, kernel + user)


def crowded(calm):
    """A measurement needs the machine for itself, a check whether the world is right only some memory."""
    clients = games()
    if calm:
        return len(clients) > 2 or bool(clients) and measuring() or load() > 0.2
    return len(clients) > 2 or bool(clients) and measuring()


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "test-client"}), timeout=60) as answer:
        return answer.read()


def cached(name, url, sha1=None):
    path = CACHE / name
    if not path.is_file():
        data = get(url)
        if sha1 and hashlib.sha1(data).hexdigest() != sha1:
            sys.exit(f"Wrong checksum: {url}")
        path.parent.mkdir(parents=True, exist_ok=True)
        # In one move, a second client may read it at the same time
        part = path.with_name(f"{path.name}.{os.getpid()}")
        part.write_bytes(data)
        try:
            os.replace(part, path)
        except PermissionError:
            # The other client was first and has it open
            part.unlink()
            if not path.is_file():
                raise
    return path


def maven(name, repo="", artifact=None):
    """A library of the game or of a loader. Forge makes some itself while it installs, those lie in SETUP."""
    group, title, version, *rest = name.split(":")
    version, _, kind = version.partition("@")
    path = artifact["path"] if artifact else f"{group.replace('.', '/')}/{title}/{version}/{title}-{version}{'-' + rest[0] if rest else ''}.{kind or 'jar'}"
    # SETUP first, Forge names these files to Java a second time by that place
    for folder in (SETUP, HOME):
        if (folder / "libraries" / path).is_file():
            return folder / "libraries" / path
    url = artifact["url"] if artifact else repo.rstrip("/") + "/" + path
    if not url:
        sys.exit(f"{name} is missing, the loader was not installed completely")
    return cached("libraries/" + path, url, artifact.get("sha1") if artifact else None)


def modrinth(slug, loader, game):
    """slug or slug:version, without a version the newest one."""
    slug, _, wanted = slug.partition(":")
    versions = json.loads(get(f"https://api.modrinth.com/v2/project/{slug}/version?loaders=%5B%22{loader}%22%5D&game_versions=%5B%22{game}%22%5D"))
    versions = [v for v in versions if not wanted or v["version_number"] == wanted]
    if not versions:
        sys.exit(f"{slug} {wanted}: no file for {loader} {game}")
    file = next((f for f in versions[0]["files"] if f["primary"]), versions[0]["files"][0])
    return cached(f"mods/{urllib.parse.unquote(file['filename'])}", file["url"], file["hashes"]["sha1"])


def java(major):
    return next((HOME / "runtime" / RUNTIMES[major]).glob("*/*/bin/java.exe"))


def profile(game, loader):
    """What the loader adds to the game, in the form the launcher keeps it. Forge and NeoForge come from their own installers."""
    if loader == "fabric":
        return json.loads(cached(f"{game}/fabric-{LOADER}.json", f"https://meta.fabricmc.net/v2/versions/loader/{game}/{LOADER}/profile/json").read_text(encoding="utf-8"))
    if loader == "quilt":
        return json.loads(cached(f"{game}/quilt-{QUILT}.json", f"https://meta.quiltmc.org/v3/versions/loader/{game}/{QUILT}/profile/json").read_text(encoding="utf-8"))
    if loader == "forge":
        number = f"{game}-{buildmod.FORGE[game]}"
        url = f"https://maven.minecraftforge.net/net/minecraftforge/forge/{number}/forge-{number}-installer.jar"
    else:
        number = {"1.20.2": "20.2.93"}.get(game) or buildmod.NEOFORGE[game]
        url = f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{number}/neoforge-{number}-installer.jar"
    installer = cached(f"installers/{loader}-{number}.jar", url)
    with zipfile.ZipFile(installer) as jar:
        made = json.loads(jar.read("version.json"))
    done = SETUP / "versions" / made["id"] / "thalassa.done"
    if not done.is_file():
        SETUP.mkdir(parents=True, exist_ok=True)
        (SETUP / "launcher_profiles.json").write_text('{"profiles": {}}', encoding="utf-8")
        out = subprocess.run([str(java(21)), "-Djava.awt.headless=true", "-jar", str(installer), "--installClient", str(SETUP)], cwd=SETUP, capture_output=True, text=True, errors="replace")
        if out.returncode:
            sys.exit(f"{loader} {number} was not installed: {(out.stdout + out.stderr)[-1500:]}")
        done.parent.mkdir(parents=True, exist_ok=True)
        done.touch()
    return made


def allowed(library):
    rules, name = library.get("rules"), library["name"]
    return (not rules or any(r["action"] == "allow" and r.get("os", {}).get("name", "windows") == "windows" for r in rules)) and "arm64" not in name and "x86" not in name


def launcher(game, loader, run, flags):
    """The command line the launcher of the game would use."""
    manifest = json.loads(cached("versions.json", "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").read_text(encoding="utf-8"))
    entry = next(v for v in manifest["versions"] if v["id"] == game)
    base = json.loads(cached(f"{game}/{game}.json", entry["url"], entry["sha1"]).read_text(encoding="utf-8"))
    own = profile(game, loader)
    libraries = {}
    for library in [*own["libraries"], *base["libraries"]]:
        parts = library["name"].split(":")
        key = ":".join(parts[:2] + parts[3:])
        artifact = library.get("downloads", {}).get("artifact")
        if key not in libraries and allowed(library) and (artifact or "downloads" not in library):
            libraries[key] = maven(library["name"], library.get("url", ""), artifact)
    download = base["downloads"]["client"]
    client = cached(f"{game}/client.jar", download["url"], download["sha1"])
    if loader in ("forge", "neoforge"):
        # They know the jar of the game by the name the launcher gives it
        named = SETUP / "versions" / own["id"] / f"{own['id']}.jar"
        if not named.is_file():
            shutil.copy2(client, named)
        client = named
    # Only sounds and languages, those of the nearest version do as well
    have = [int(p.stem) for p in (HOME / "assets" / "indexes").glob("*.json") if p.stem.isdigit()]
    index = min(have, key=lambda n: abs(n - int(base["assetIndex"]["id"])))
    (run / "natives").mkdir(exist_ok=True)
    words = {"library_directory": str(SETUP / "libraries"), "classpath_separator": os.pathsep, "version_name": own["id"], "primary_jar_name": client.name,
             "natives_directory": str(run / "natives"), "launcher_name": "test", "launcher_version": "1"}

    def fill(values):
        return [re.sub(r"\$\{(\w+)\}", lambda m: words.get(m[1], m[0]), v) for v in values if isinstance(v, str)]

    arguments = own.get("arguments", {})
    return [str(java(base["javaVersion"]["majorVersion"])), "-Xmx3G", *flags, f"-Djava.library.path={run / 'natives'}", *fill(arguments.get("jvm", [])),
            "-cp", os.pathsep.join(str(p) for p in [*libraries.values(), client]), own["mainClass"],
            "--username", "Test", "--version", game, "--gameDir", str(run), "--assetsDir", str(HOME / "assets"), "--assetIndex", str(index),
            "--accessToken", "0", "--width", "640", "--height", "360", *fill(arguments.get("game", []))]


def made(folder, target):
    """The jar of a target, None when it was not built."""
    return max(folder.glob(f"*+{target[1]}-{buildmod.version(target).split('-', 1)[1]}.jar"), key=lambda p: p.stat().st_mtime, default=None)


def settings(text):
    """threads.steps=false,noise.cells=false as the mod writes it."""
    out = {}
    for part in text.split(","):
        name, value = part.split("=")
        out[name] = json.loads(value)
    return out


def play(args):
    """Gives whether all went well, and the reason when the run was ended early."""
    kind = "fabric" if args.loader == "quilt" else args.loader
    target = next((t for t in buildmod.TARGETS if t[1] == kind and t[2] == args.game), None)
    if not target:
        sys.exit(f"No target is built against {args.loader} {args.game}")
    jar, driver = made(ROOT / "dist", target), made(PLAY / "jars", target)
    if not driver or not jar and not args.without:
        sys.exit(f"Build first: python tools/build.py {target[0]}, also with --driver")
    run = PLAY / "runs" / f"{time.strftime('%d-%H%M%S')}-{args.game}-{args.loader}-{args.name or Path(args.script).stem}"
    (run / "mods").mkdir(parents=True)
    shutil.copy2(driver, run / "mods")
    if not args.without:
        shutil.copy2(args.jar or jar, run / "mods")
    for slug in filter(None, args.mods.split(",")):
        shutil.copy2(modrinth(slug, args.loader, args.game), run / "mods")
    for path in filter(None, args.jars.split(",")):
        shutil.copy2(path, run / "mods")
    (run / "options.txt").write_text(f"lang:en_us\nrenderDistance:{args.distance}\n{OPTIONS}", encoding="utf-8")
    shutil.copy2(args.script, run / "script.txt")
    (run / "config").mkdir()
    # Only a window that shows how far the loader is
    (run / "config" / "fml.toml").write_text("earlyWindowControl = false\n", encoding="utf-8")
    for pair in filter(None, args.files.split(",")):
        source, name = pair.split("=")
        shutil.copy(source, run / "config" / name)
    if args.config:
        (run / "config" / "thalassa.json").write_text(json.dumps(settings(args.config), indent=2) + "\n", encoding="utf-8")
    if args.world:
        shutil.copytree(args.world, run / "saves" / "test")
    flags = args.flags.split()
    if args.record:
        flags += [f"-XX:StartFlightRecording=filename={run / 'flight.jfr'},settings=profile,dumponexit=true", "-XX:FlightRecorderOptions=stackdepth=160"]
    command = launcher(args.game, args.loader, run, flags)
    began = time.time()

    def stuck():
        with open(run / "out.txt", "rb") as log:
            log.seek(max(0, log.seek(0, 2) - 65536))
            return "the game stopped" if re.search(rb"incompatible with the game or each other|Mod Loading has failed|found an invalid mod file|Failed to start the minecraft|Reported exception thrown|This crash report has been saved|Exception in server tick loop", log.read()) else None

    why = hidden.run(command, run, os.environ, run / "out.txt", args.limit, playing, stuck)
    text = (run / "out.txt").read_text(encoding="utf-8", errors="replace").splitlines()
    lines = [line.split("[T] ", 1)[1] for line in text if "[T] " in line]
    good = "finished" in lines and not any(line.startswith("BAD") for line in lines)
    print(f"== {args.loader} {args.game} {args.name or Path(args.script).stem} {args.mods} {args.config}: {'clean' if good else 'TROUBLE'}, {time.time() - began:.0f} s, {run}" + (f", {why}" if why else ""))
    for line in lines:
        print("  ", line)
    bad = [line[:330] for line in text if "[T] " not in line and re.search(r"/(ERROR|FATAL|WARN)\]|Exception|Caused by|^\s+at woldan", line)
           and not re.search(r"Failed to fetch|profile|Realms|realms|yggdrasil|AuthenticationException|Session|authlib|Ambiguity between|narrator|flite|Missing sound", line)]
    for line in list(dict.fromkeys(bad))[:args.errors]:
        print("  !", line)
    if args.config and not args.without:
        # A setting that does not reach the mod would make every comparison worthless
        now = json.loads((run / "config" / "thalassa.json").read_text(encoding="utf-8"))
        for name, value in settings(args.config).items():
            if now.get(name) != value:
                print(f"  ! {name} is {now.get(name)} and not {value}")
                good = False
    if not args.keep:
        shutil.rmtree(run / "saves", ignore_errors=True)
    return good, why


def main():
    sys.stdout.reconfigure(errors="replace")
    parser = argparse.ArgumentParser()
    parser.add_argument("script")
    parser.add_argument("--game", default="1.21.1")
    parser.add_argument("--loader", default="fabric", choices=["fabric", "quilt", "forge", "neoforge"])
    parser.add_argument("--without", action="store_true", help="the game without this mod")
    parser.add_argument("--name", default="")
    parser.add_argument("--jar", default="", help="another jar than the one in dist")
    parser.add_argument("--mods", default="")
    parser.add_argument("--jars", default="", help="files of other mods")
    parser.add_argument("--world", default="")
    parser.add_argument("--flags", default="")
    parser.add_argument("--distance", type=int, default=2)
    parser.add_argument("--limit", type=int, default=420)
    parser.add_argument("--errors", type=int, default=15)
    parser.add_argument("--config", default="")
    parser.add_argument("--files", default="", help="settings of other mods, from=name in config, with commas between them")
    parser.add_argument("--record", action="store_true")
    parser.add_argument("--calm", action="store_true", help="for measurements, starts only when nothing else keeps the processor busy")
    parser.add_argument("--keep", action="store_true", help="keeps the world")
    parser.add_argument("--wait", type=int, default=0, help="seconds to wait until the test client of somebody else is done")
    args = parser.parse_args()
    began = time.time()
    # INVARIANT: a game of the player is never waited for, his evening is not ours to plan
    while not playing() and not games(tests=False) and time.time() - began < args.wait and crowded(args.calm):
        time.sleep(3)
    if playing() or games(tests=False):
        sys.exit("A game is open on this machine, nothing was started")
    if crowded(args.calm):
        sys.exit("Other work runs on this machine, nothing was started")
    good, _ = play(args)
    sys.exit(0 if good else 1)


if __name__ == "__main__":
    main()
