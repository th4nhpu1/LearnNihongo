"""Write assets/kanjidata/jouyou.tsv, what the lesson compiler knows about every jouyou kanji.

Usage: python extract_kanjidata.py KANJIDIC2_XML_OR_GZ KANJIVG_MAIN_ZIP
KANJIVG_MAIN_ZIP is kanjivg-20260714-main.zip from the KanjiVG release r20260714; it is read in place.
One line per kanji, sorted by code point, tab separated:
character, stroke count, on readings (hiragana), kun readings (KANJIDIC2 form, with "." before the
okurigana and "-" for affixes), Vietnamese readings, stroke paths. Lists use ",", paths use "|".
English meanings are left out.
"""
import gzip
import re
import sys
import unicodedata
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets" / "kanjidata" / "jouyou.tsv"
SVG = "{http://www.w3.org/2000/svg}"
JOUYOU = {"1", "2", "3", "4", "5", "6", "8"}  # KANJIDIC2 grades of the jouyou list


def hiragana(reading):
    return "".join(chr(ord(c) - 0x60) if "ァ" <= c <= "ヶ" else c for c in reading)


def paths(data, char):
    code = f"{ord(char):05x}"
    group = next(g for g in ET.fromstring(data).iter(SVG + "g") if g.get("id") == f"kvg:StrokePaths_{code}")
    out = []
    for n, p in enumerate(group.iter(SVG + "path"), 1):
        if not re.fullmatch(f"kvg:{code}-s{n}", p.get("id", "")):
            sys.exit(f"{char}: stroke {n} has unexpected id {p.get('id')}")
        out.append(p.get("d"))
    return out


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    opener = gzip.open if sys.argv[1].endswith(".gz") else open
    with opener(sys.argv[1], "rb") as f:
        root = ET.parse(f).getroot()
    lines, mismatched = {}, []
    with zipfile.ZipFile(sys.argv[2]) as archive:
        for ch in root.iter("character"):
            if ch.findtext("misc/grade") not in JOUYOU:
                continue
            char = ch.findtext("literal")
            readings = lambda kind: list(dict.fromkeys(r.text for r in ch.iter("reading") if r.get("r_type") == kind))
            strokes = paths(archive.read(f"kanji/{ord(char):05x}.svg"), char)
            count = int(ch.findtext("misc/stroke_count"))
            if count != len(strokes):
                mismatched.append(f"{char} {count}/{len(strokes)}")
            fields = [
                char,
                str(len(strokes)),  # the paths are what the app draws
                ",".join(hiragana(r) for r in readings("ja_on")),
                ",".join(readings("ja_kun")),
                ",".join(dict.fromkeys(unicodedata.normalize("NFC", r).lower() for r in readings("vietnam"))),
                "|".join(strokes),
            ]
            if any("\t" in x or "\n" in x for x in fields):
                sys.exit(f"{char}: a field holds a separator")
            lines[char] = "\t".join(fields)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text("".join(lines[c] + "\n" for c in sorted(lines)), encoding="utf-8", newline="\n")
    no_hv = [c for c in sorted(lines) if not lines[c].split("\t")[4]]
    print(f"{len(lines)} kanji, {OUT.stat().st_size} bytes")
    print(f"without a Vietnamese reading ({len(no_hv)}): {''.join(no_hv)}")
    print(f"stroke count differs from KANJIDIC2 ({len(mismatched)}): {', '.join(mismatched)}")


if __name__ == "__main__":
    main()
