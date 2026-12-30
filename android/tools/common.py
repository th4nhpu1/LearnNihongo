"""Paths, JSON and KANJIDIC2 helpers shared by the content scripts."""
import gzip
import json
import unicodedata
import xml.etree.ElementTree as ET
from pathlib import Path

CONTENT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets" / "content"


def load(name):
    return json.loads((CONTENT / f"{name}.json").read_text(encoding="utf-8"))


def save(name, data):
    """One entry per line, NFC, LF."""
    dump = lambda x: json.dumps(x, ensure_ascii=False)
    if isinstance(data, dict):
        body = "{\n" + ",\n".join(f"  {dump(k)}: {dump(v)}" for k, v in data.items()) + "\n}\n"
    else:
        body = "[\n" + ",\n".join(f"  {dump(v)}" for v in data) + "\n]\n"
    CONTENT.mkdir(parents=True, exist_ok=True)
    (CONTENT / f"{name}.json").write_text(unicodedata.normalize("NFC", body), encoding="utf-8", newline="\n")


def hiragana(reading):
    """KANJIDIC2 reading as written in the app: hiragana, without the okurigana dot and affix hyphen."""
    return "".join(chr(ord(c) - 0x60) if "ァ" <= c <= "ヶ" else c for c in reading if c not in ".-")


def kanjidic(path, chars):
    """{char: {strokes, on, kun, hv}} from kanjidic2.xml or kanjidic2.xml.gz."""
    opener = gzip.open if str(path).endswith(".gz") else open
    with opener(path, "rb") as f:
        root = ET.parse(f).getroot()
    out = {}
    for ch in root.iter("character"):
        literal = ch.findtext("literal")
        if literal not in chars:
            continue
        readings = lambda kind: [r.text for r in ch.iter("reading") if r.get("r_type") == kind]
        out[literal] = {
            "strokes": int(ch.find("misc").findtext("stroke_count")),
            "on": [hiragana(r) for r in readings("ja_on")],
            "kun": [hiragana(r) for r in readings("ja_kun")],
            "hv": [unicodedata.normalize("NFC", r).lower() for r in readings("vietnam")],
        }
    return out
