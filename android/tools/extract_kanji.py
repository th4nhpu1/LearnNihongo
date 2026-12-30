"""Update lesson 1's kanji in kanji.json from KANJIDIC2; other lessons' entries are kept.

Usage: python extract_kanji.py KANJIDIC2_XML_OR_GZ
Stroke counts and Vietnamese readings come from KANJIDIC2. The Vietnamese meaning and the
choice of readings taught at this level are ours; each choice must exist in KANJIDIC2.
"""
import sys

from common import kanjidic, load, save

# char: (meaning, on, kun, Hán Việt shown first)
PICK = {
    "私": ("tôi, riêng", ["し"], ["わたし"], "tư"),
    "先": ("trước", ["せん"], ["さき"], "tiên"),
    "生": ("sống, sinh ra", ["せい", "しょう"], ["いきる", "うまれる"], "sinh"),
    "学": ("học", ["がく"], ["まなぶ"], "học"),
    "大": ("to, lớn", ["だい", "たい"], ["おおきい"], "đại"),
    "人": ("người", ["じん", "にん"], ["ひと"], "nhân"),
    "日": ("mặt trời, ngày", ["にち", "じつ"], ["ひ", "か"], "nhật"),
    "本": ("sách, gốc", ["ほん"], ["もと"], "bản"),
}


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    chars = [k.removeprefix("k-") for k in load("lesson01")["kanji"]]
    source = kanjidic(sys.argv[1], set(chars))
    vocab = load("vocab")
    out = []
    for c in chars:
        meaning, on, kun, first = PICK[c]
        info = source[c]
        for kind, picked in (("on", on), ("kun", kun), ("hv", [first])):
            missing = [r for r in picked if r not in info[kind]]
            if missing:
                sys.exit(f"{c}: {kind} {missing} not in KANJIDIC2")
        out.append({"id": f"k-{c}", "char": c, "hv": [first] + [h for h in info["hv"] if h != first],
                    "vi": meaning, "on": on, "kun": kun, "strokes": info["strokes"],
                    "words": [v["id"] for v in vocab if c in v["ja"]]})
    mine = {k["id"] for k in out}
    save("kanji", out + [k for k in load("kanji") if k["id"] not in mine])


if __name__ == "__main__":
    main()
