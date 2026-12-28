# Thalassa
# woldan wno91x xafterman xaeonn
# Copyright 2026. All rights reserved.
"""Compares the chunk files of two runs block for block and everything else of a chunk by its checksum.

    python tools/compare.py build/play/runs/<one> build/play/runs/<other>

Ends with an error if anything differs. --spawners leaves out which mob a spawner of a dungeon has: NeoForge picks it from a list that
lies in another order after every start, so two runs without any mod differ there as well.
"""
import re
import struct
import sys
from pathlib import Path


SPAWNER = re.compile(rb'SpawnData:\{entity:\{id:"[^"]*"\}\}')


def read(path):
    data, at, chunks = path.read_bytes(), 0, {}

    def take(form):
        nonlocal at
        out = struct.unpack_from(form, data, at)
        at += struct.calcsize(form)
        return out

    def text():
        nonlocal at
        size, = take(">i")
        at += size
        return data[at - size:at]

    while at < len(data):
        x, z, count = take(">iii")
        blocks = data[at:at + count * 2]
        at += count * 2
        biomes, heights, light = take(">qqq")
        chunks[x, z] = {"blocks": blocks, "biomes": biomes, "heights": heights, "light": light, "entities": SPAWNER.sub(b"", text()) if "--spawners" in sys.argv else text(), "starts": text(), "references": text(), "waiting": take(">q")[0]}
    return chunks


def main():
    one, other = Path(sys.argv[1]), Path(sys.argv[2])
    names = sorted({p.name for p in one.glob("chunks-*.bin")} | {p.name for p in other.glob("chunks-*.bin")})
    if not names:
        sys.exit("Nothing to compare")
    bad = False
    for name in names:
        if not (one / name).is_file() or not (other / name).is_file():
            print(f"{name}: only in one of them")
            bad = True
            continue
        first, second = read(one / name), read(other / name)
        blocks, parts, total = 0, {}, 0
        for key in first.keys() | second.keys():
            if key not in first or key not in second:
                parts["missing"] = parts.get("missing", 0) + 1
                continue
            a, b = first[key], second[key]
            total += len(a["blocks"]) // 2
            for part in a:
                if a[part] != b[part]:
                    parts[part] = parts.get(part, 0) + 1
                    if part == "blocks":
                        blocks += sum(a[part][i:i + 2] != b[part][i:i + 2] for i in range(0, len(a[part]), 2))
        print(f"{name}: {len(first)} chunks, {total} blocks, " + ("the same" if not parts else f"{blocks} blocks differ, chunks with other " + ", ".join(f"{k} {v}" for k, v in sorted(parts.items()))))
        bad |= bool(parts)
    sys.exit(bad)


if __name__ == "__main__":
    main()
