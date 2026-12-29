"""Update lesson 1's kanji in strokes.json from KanjiVG SVG files; other lessons' entries are kept.

Usage: python extract_strokes.py KANJIVG_DIR
KANJIVG_DIR holds the files of the KanjiVG "kanji" folder (079c1.svg, ...), release r20260714.
Only the path data of each stroke is kept, in document order, which is the stroke order.
"""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from common import load, save

SVG = "{http://www.w3.org/2000/svg}"


def strokes(path, char):
    code = f"{ord(char):05x}"
    group = next(g for g in ET.parse(path).getroot().iter(SVG + "g")
                 if g.get("id") == f"kvg:StrokePaths_{code}")
    out = []
    for n, p in enumerate(group.iter(SVG + "path"), 1):
        if not re.fullmatch(f"kvg:{code}-s{n}", p.get("id", "")):
            sys.exit(f"{char}: stroke {n} has unexpected id {p.get('id')}")
        out.append(p.get("d"))
    return out


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    source = Path(sys.argv[1])
    chars = [k.removeprefix("k-") for k in load("lesson01")["kanji"]]
    save("strokes", {**load("strokes"), **{c: strokes(source / f"{ord(c):05x}.svg", c) for c in chars}})


if __name__ == "__main__":
    main()
