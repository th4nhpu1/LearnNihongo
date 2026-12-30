"""Check the bundled content. Exit status 1 if anything is wrong.

Usage: python validate.py KANJIDIC2_XML_OR_GZ [KANJIVG_DIR]
With KANJIVG_DIR, strokes.json is also compared with the source files.
"""
import re
import sys
import unicodedata
from pathlib import Path

from common import CONTENT, kanjidic, load
from extract_strokes import strokes as source_strokes

# Hán Việt readings that KANJIDIC2 does not list: (kanji, reading): reason. None needed for lesson 1.
HAND_CHECKED = {
    # KANJIDIC2 gives 住 only trụ; trú is the reading in cư trú, trú sở.
    ("住", "trú"): "cư trú",
    # KANJIDIC2 gives 着 khán, the reading of 看; 着 is a form of 著: trước, trứ.
    ("着", "trước"): "trước (mặc, đến nơi)",
    ("着", "trứ"): "trứ",
}

HAN = re.compile(r"[㐀-䶿一-鿿々]")
errors = []


def check(ok, message):
    if not ok:
        errors.append(message)


def walk(node, where):
    """Yield (where, value) for every dict and string."""
    yield where, node
    if isinstance(node, dict):
        for k, v in node.items():
            yield from walk(v, f"{where}.{k}")
    elif isinstance(node, list):
        for i, v in enumerate(node):
            yield from walk(v, f"{where}[{v.get('id', i) if isinstance(v, dict) else i}]")


def unique(items, label):
    ids = [x["id"] for x in items]
    check(len(ids) == len(set(ids)), f"duplicate id in {label}")


def main():
    # A Windows console or pipe is not UTF-8 by default.
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stderr.reconfigure(encoding="utf-8")
    if len(sys.argv) not in (2, 3):
        sys.exit(__doc__)
    names = sorted(p.stem for p in CONTENT.glob("lesson*.json"))
    for name in (*names, "vocab", "kanji", "strokes"):
        text = (CONTENT / f"{name}.json").read_text(encoding="utf-8")
        check(unicodedata.is_normalized("NFC", text), f"{name}.json is not NFC")

    lessons = [load(name) for name in names]
    vocab, kanji, strokes = load("vocab"), load("kanji"), load("strokes")
    words = {v["id"]: v for v in vocab}
    taught = {k["char"] for k in kanji}
    used_hand = set()

    # spellings: other ways a speech recogniser may write a word; never shown, so any kanji is allowed
    for where, node in [*walk(lessons, "lessons"), *walk(vocab, "vocab")]:
        if isinstance(node, dict) and "spellings" in node:
            forms = node["spellings"]
            check(isinstance(forms, list) and all(isinstance(x, str) and x.strip() for x in forms)
                  and len(set(forms)) == len(forms), f"{where}: spellings")

    unique(vocab, "vocab")
    unique(kanji, "kanji")
    check({i for lesson in lessons for i in lesson["vocab"]} == set(words), "lesson vocab lists and vocab.json differ")
    check([i for lesson in lessons for i in lesson["kanji"]] == [k["id"] for k in kanji],
          "lesson kanji lists and kanji.json differ")
    check(set(strokes) == taught, "strokes.json and kanji.json differ")

    used_chars = {c for v in vocab for c in v["ja"] if HAN.match(c)} | taught
    source = kanjidic(sys.argv[1], used_chars)

    def hv_ok(char, reading):
        if reading in source.get(char, {}).get("hv", []):
            return True
        if (char, reading) in HAND_CHECKED:
            used_hand.add((char, reading))
            return True
        return False

    for k in kanji:
        c, info = k["char"], source[k["char"]]
        check(k["id"] == f"k-{c}", f"{c}: id")
        check(k["strokes"] == info["strokes"] == len(strokes.get(c, [])),
              f"{c}: strokes kanji.json {k['strokes']}, KANJIDIC2 {info['strokes']}, KanjiVG {len(strokes.get(c, []))}")
        for kind in ("on", "kun"):
            for r in k[kind]:
                check(r in info[kind], f"{c}: {kind} reading {r} not in KANJIDIC2")
        for h in k["hv"]:
            check(hv_ok(c, h), f"{c}: Hán Việt {h} not in KANJIDIC2 and not hand-checked")
        check(k["words"] == [v["id"] for v in vocab if c in v["ja"]], f"{c}: words list")
        if len(sys.argv) == 3:
            check(strokes[c] == source_strokes(Path(sys.argv[2]) / f"{ord(c):05x}.svg", c), f"{c}: paths differ from KanjiVG")

    for v in vocab:
        check(v.get("wordClass") in (None, "godan", "ichidan", "irregular", "adj-i", "adj-na"), f"{v['id']}: wordClass")
        chars = [c for c in v["ja"] if HAN.match(c)]
        check([x["char"] for x in v["kanji"]] == chars, f"{v['id']}: kanji list does not match {v['ja']}")
        # A special reading, such as 今日, belongs to the whole word: then no kanji has one of its own.
        readings = [x.get("kana") for x in v["kanji"]]
        if None in readings:
            check(not any(readings), f"{v['id']}: reading given for some kanji only")
        else:
            parts = iter(readings)
            joined = "".join(next(parts, "?") if HAN.match(c) else c for c in v["ja"])
            check(joined == v["kana"], f"{v['id']}: {joined} is not {v['kana']}")
        for x in v["kanji"]:
            check(x["char"] in taught, f"{v['id']}: untaught kanji {x['char']}")
            check(hv_ok(x["char"], x["hv"]), f"{v['id']}: Hán Việt {x['hv']} of {x['char']} not in KANJIDIC2")
        if v["hanviet"]:
            check(v["hanviet"].lower() == " ".join(x["hv"] for x in v["kanji"]) and len(chars) == len(v["ja"]),
                  f"{v['id']}: word Hán Việt does not match its kanji")

    for where, node in [*walk(vocab, "vocab"), *walk(kanji, "kanji")]:
        if isinstance(node, str):
            check("!" not in node, f"{where}: exclamation mark")
    for name, data in (("vocab", vocab), ("kanji", kanji)):
        for where, node in walk(data, name):
            if isinstance(node, str) and not where.endswith((".char", ".id", ".ja")) and ".spellings[" not in where:
                check(all(c in taught for c in HAN.findall(node)), f"{where}: untaught kanji in {node}")

    known = set()
    for lesson in lessons:
        known |= {i.removeprefix("k-") for i in lesson["kanji"]}
        check_lesson(lesson, words, known)

    spoken = {t["vocab"] for _, t in walk(lessons, "lessons") if isinstance(t, dict) and "t" in t and "vocab" in t}
    check(spoken == set(words), f"words never used in a sentence: {sorted(set(words) - spoken)}")

    print(f"lessons {len(lessons)}, words {len(vocab)}, kanji {len(kanji)}, strokes {sum(map(len, strokes.values()))}, "
          f"hand-checked Hán Việt {len(used_hand)}")
    for message in errors:
        print("ERROR", message)
    print("FAILED" if errors else "OK")
    sys.exit(1 if errors else 0)


def check_lesson(lesson, words, taught):
    """Tokens, grammar, exercises and texts of one lesson; [taught] is every kanji up to it."""
    for label, items in (("grammar", lesson["grammar"]), ("exercises", lesson["exercises"]),
                         ("reading", lesson["reading"]["sentences"]), ("listening", lesson["listening"]["lines"]),
                         ("speaking", lesson["speaking"])):
        unique(items, f"{lesson['id']} {label}")
    for where, node in walk(lesson, lesson["id"]):
        if isinstance(node, dict) and "t" in node:
            t = node["t"]
            if "vocab" in node:
                word = words.get(node["vocab"], {})
                # A verb or adjective may show another form: it names the form and reads its own kanji.
                form = word.get("wordClass") and node.get("role") and (not HAN.search(t) or node.get("kana"))
                check(node["vocab"] in words and (word.get("ja") == t or bool(form)), f"{where}: vocab {node['vocab']} for {t}")
            elif HAN.search(t):
                check(bool(node.get("kana") and node.get("vi")), f"{where}: kanji without gloss: {t}")
        elif isinstance(node, str) and not where.endswith(".t") and ".spellings[" not in where:
            bad = [c for c in HAN.findall(node) if c not in taught]
            check(not bad, f"{where}: untaught kanji {bad}")
    for where, node in walk(lesson, lesson["id"]):
        if isinstance(node, str):
            check("!" not in node, f"{where}: exclamation mark")

    # grammar, exercises, texts
    points = [g["id"] for g in lesson["grammar"]]
    for g in lesson["grammar"]:
        check(len(g["examples"]) == 3, f"{g['id']}: needs 3 examples")
        check(any(e["grammar"] == g["id"] for e in lesson["exercises"]), f"{g['id']}: no exercise")
    for e in lesson["exercises"]:
        i = e["id"]
        check(e["grammar"] in points, f"{i}: unknown grammar")
        check(len(e["answers"]) > 0, f"{i}: no answer")
        if e["type"] == "particle":
            blanks = [t for t in e["ja"] if t.get("blank")]
            check(len(blanks) == 1 and blanks[0]["t"] in e["answers"], f"{i}: blank")
            check(set(e["answers"]) <= set(e["options"]) and len(set(e["options"])) == len(e["options"]), f"{i}: options")
        elif e["type"] == "order":
            for a in e["answers"]:
                check(sorted(a) == list(range(len(e["tiles"]))), f"{i}: not a permutation")
        elif e["type"] == "choice":
            texts = ["".join(t["t"] for t in o) for o in e["options"]]
            check(len(set(texts)) == len(texts) and all(0 <= a < len(texts) for a in e["answers"]), f"{i}: options")
        else:
            check(False, f"{i}: unknown type")

    reading, listening = lesson["reading"], lesson["listening"]
    check(5 <= len(reading["sentences"]) <= 8, "reading: 5 to 8 sentences")
    check(6 <= len(listening["lines"]) <= 8, "listening: 6 to 8 lines")
    check(len(listening["speakers"]) == 2 and all(x["speaker"] in (0, 1) for x in listening["lines"]), "listening: speakers")
    for block, key in ((reading, "sentences"), (listening, "lines")):
        unique(block["questions"], block["id"])
        check(len(block["questions"]) == 3, f"{block['id']}: 3 questions")
        ids = {x["id"] for x in block[key]}
        for q in block["questions"]:
            check(q["evidence"] in ids, f"{block['id']} {q['id']}: evidence")
            check(0 <= q["answer"] < len(q["options"]) == len(set(q["options"])), f"{block['id']} {q['id']}: answer")
    check(len(lesson["speaking"]) == 5, f"{lesson['id']}: 5 phrases")
    # Lessons from 4 on are longer; LessonFilesTest holds the same limits.
    long = lesson["number"] >= 4
    for key, low, high in (("vocab", 14, 30 if long else 20), ("kanji", 4 if long else 5, 12 if long else 8),
                           ("exercises", 12, 14 if long else 12)):
        check(low <= len(lesson[key]) <= high, f"{lesson['id']}: {low} to {high} {key}, has {len(lesson[key])}")


if __name__ == "__main__":
    main()
