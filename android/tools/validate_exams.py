"""Check the bundled mock exams (docs/exam-format.md). Exit status 1 if anything is wrong.

Usage: python validate_exams.py KANJIDIC2_XML_OR_GZ [EXAM_DIR]
"""
import json
import re
import sys
import unicodedata
from collections import Counter
from pathlib import Path

from common import CONTENT, kanjidic

EXAMS = CONTENT.parent / "exams"

HAN = re.compile(r"[㐀-䶿一-鿿々]")
KANA = re.compile(r"[ぁ-ゖァ-ヺー]+")
# Lower-case or accented Latin letters: Vietnamese (or romaji) left in a Japanese field.
LATIN = re.compile(r"[a-zÀ-ɏḀ-ỿ]")

# Approximate item counts published on jlpt.jp (tests from December 2020).
COUNTS = {
    "N5": {"kanji-reading": 7, "orthography": 5, "context": 6, "paraphrase": 3,
           "grammar-form": 9, "composition": 4, "text-grammar": 4, "reading-short": 2, "reading-mid": 2,
           "info-search": 1, "task": 7, "point": 6, "utterance": 5, "response": 6},
    "N4": {"kanji-reading": 7, "orthography": 5, "context": 8, "paraphrase": 4, "usage": 4,
           "grammar-form": 13, "composition": 4, "text-grammar": 4, "reading-short": 3, "reading-mid": 3,
           "info-search": 2, "task": 8, "point": 7, "utterance": 5, "response": 8},
}
SECTIONS = {
    "vocab": ("kanji-reading", "orthography", "context", "paraphrase", "usage"),
    "grammar": ("grammar-form", "composition", "text-grammar", "reading-short", "reading-mid", "info-search"),
    "listening": ("task", "point", "utterance", "response"),
}
MINUTES = {"N5": (20, 40, 30), "N4": (25, 55, 35)}

# Kanji a learner of the level is expected to know (there is no official list; this is the common one).
N5_KANJI = set(
    "一二三四五六七八九十百千万円日月火水木金土年時分半午前後今毎週曜間何人男女子父母友先生学校"
    "上下中外右左東西南北山川田天気雨大小高安新古長白行来出入休食飲見聞読書話買言立会社店駅車電道本語国名口目耳手足花空多少")
N4_KANJI = N5_KANJI | set(
    "同事自発者地業方場員開力問代明動京通理体主題意不作用度強公持野以思家世正院心界教文元重近考画海売知集別物使品計死特私始朝"
    "運終台広住無真有町料工建急止送切転研究楽起着病質待試族銀早映親験英医仕去味写字答夜音注帰歌悪図室歩風紙黒春赤青館屋色走秋"
    "夏習洋旅服夕借肉貸堂鳥飯勉冬昼茶弟牛魚兄犬妹姉漢遠暑寒説合"
    "暗門部好野薬区県市村回覚園引産寺弱首所乗心短池都動頭売便方用林光低太京")

errors = []


def check(ok, message):
    if not ok:
        errors.append(message)


def strings(node):
    if isinstance(node, str):
        yield node
    elif isinstance(node, dict):
        for v in node.values():
            yield from strings(v)
    elif isinstance(node, list):
        for v in node:
            yield from strings(v)


def japanese(where, text, empty_ok=False):
    check(isinstance(text, str) and (empty_ok or text.strip() != ""), f"{where}: missing Japanese text")
    if isinstance(text, str):
        check(not LATIN.search(text), f"{where}: Latin or Vietnamese letters in Japanese field: {text}")


def vietnamese(where, text):
    check(isinstance(text, str) and text.strip() != "" and "\n" not in text, f"{where}: needs one line of Vietnamese")


def check_exam(path, source, vocab, seen_ids, words_everywhere):
    text = path.read_text(encoding="utf-8")
    check(unicodedata.is_normalized("NFC", text), f"{path.name}: not NFC")
    exam = json.loads(text)
    level = exam.get("level")
    name = exam.get("id")
    check(name == path.stem, f"{path.name}: id {name} differs from file name")
    check(level in COUNTS, f"{name}: level {level}")
    if level not in COUNTS:
        return
    allowed = N5_KANJI if level == "N5" else N4_KANJI
    check([s["kind"] for s in exam["sections"]] == list(SECTIONS), f"{name}: sections must be vocab, grammar, listening")
    check([s["minutes"] for s in exam["sections"]] == list(MINUTES[level]), f"{name}: section minutes")

    words = {}
    for w in exam["words"]:
        i = w.get("id", "?")
        where = f"{name} word {i}"
        check(set(w) == {"id", "ja", "kana", "vi", "hanviet", "kanji"}, f"{where}: fields")
        check(i.startswith("v-") and i not in words, f"{where}: bad or repeated id")
        words[i] = w
        japanese(where, w["ja"])
        check(bool(KANA.fullmatch(w["kana"])), f"{where}: kana {w['kana']}")
        vietnamese(where, w["vi"])
        chars = [c for c in w["ja"] if HAN.match(c)]
        check([k["char"] for k in w["kanji"]] == chars, f"{where}: kanji list does not match {w['ja']}")
        check(all(c in allowed for c in chars), f"{where}: kanji above {level}: {w['ja']}")
        # A lesson word with a special reading, such as 今日, has none per kanji; the exam copies that.
        special = i in vocab and any(k.get("kana") is None for k in w["kanji"])
        parts = iter(w["kanji"])
        joined = "".join(next(parts, {"kana": "?"})["kana"] or "" if HAN.match(c) else c for c in w["ja"])
        check(special or joined == w["kana"], f"{where}: {joined} is not {w['kana']}")
        for k in w["kanji"]:
            info = source.get(k["char"], {})
            check(special or bool(KANA.fullmatch(k["kana"] or "")), f"{where}: kanji kana {k['kana']}")
            check(k["hv"] in info.get("hv", []), f"{where}: Hán Việt {k['hv']} of {k['char']} not in KANJIDIC2")
        if w["hanviet"] is not None:
            check(len(chars) == len(w["ja"]) >= 2 and w["hanviet"].lower() == " ".join(k["hv"] for k in w["kanji"]),
                  f"{where}: word Hán Việt does not match its kanji")
        if i in vocab:
            same = ("ja", "kana", "hanviet", "kanji")
            check(all(w[f] == vocab[i][f] for f in same), f"{where}: differs from vocab.json")
        key = (w["ja"], w["kana"], w["hanviet"], json.dumps(w["kanji"], ensure_ascii=False))
        check(words_everywhere.setdefault(i, key) == key, f"{where}: differs from the same id in another exam")
    ja_kana = Counter((w["ja"], w["kana"]) for w in words.values())
    check(all(n == 1 for n in ja_kana.values()), f"{name}: the same word under two ids")
    for i, v in vocab.items():
        for w in words.values():
            check(not (w["ja"] == v["ja"] and w["kana"] == v["kana"] and w["id"] != i), f"{name}: {w['id']} should reuse {i}")

    def unique(i):
        check(i not in seen_ids, f"duplicate id {i}")
        seen_ids.add(i)

    counts = Counter()
    used = set()
    positions = {}
    for section in exam["sections"]:
        kind = section["kind"]
        unique(section["id"])
        for group in section["groups"]:
            gid, gtype = group["id"], group["type"]
            unique(gid)
            check(gtype in SECTIONS.get(kind, ()), f"{gid}: type {gtype} not allowed in {kind}")
            vietnamese(f"{gid} instruction", group.get("instruction", ""))
            passage = group.get("passage")
            needs_passage = gtype in ("text-grammar", "reading-short", "reading-mid", "info-search")
            check(bool(passage) == needs_passage, f"{gid}: passage {'missing' if needs_passage else 'not expected'}")
            for p in passage or []:
                japanese(f"{gid} passage", p)
            for q in group["questions"]:
                qid = q["id"]
                unique(qid)
                counts[gtype] += 1
                listening = kind == "listening"
                fields = {"id", "prompt", "options", "answer", "explanation", "words"} | ({"script", "ask"} if listening else set())
                check(set(q) - {"lesson"} == fields, f"{qid}: fields {sorted(set(q) ^ fields)}")
                japanese(f"{qid} prompt", q["prompt"], empty_ok=gtype in ("task", "point", "response"))
                options = q["options"]
                wanted = 3 if gtype in ("utterance", "response") else 4
                check(len(options) == wanted, f"{qid}: needs {wanted} options")
                for o in options:
                    japanese(f"{qid} option", o)
                folded = [re.sub(r"[\s。、]", "", unicodedata.normalize("NFKC", o)) for o in options]
                check(len(set(folded)) == len(folded), f"{qid}: duplicate options")
                answer = q["answer"]
                check(type(answer) is int and 0 <= answer < len(options), f"{qid}: answer index")
                positions.setdefault((kind, wanted), Counter())[answer] += 1
                vietnamese(f"{qid} explanation", q["explanation"])
                for w in q["words"]:
                    check(w in words, f"{qid}: unknown word {w}")
                    used.add(w)
                check(q.get("lesson", "l01") == "l01", f"{qid}: unknown lesson")

                if gtype in ("kanji-reading", "orthography"):
                    check(q["prompt"].count("【") == 1 and q["prompt"].count("】") == 1, f"{qid}: needs one 【】 mark")
                if gtype == "kanji-reading":
                    mark = re.search("【(.*)】", q["prompt"])
                    check(bool(mark and HAN.search(mark[1])), f"{qid}: underlined part has no kanji")
                    check(all(KANA.fullmatch(o) for o in options), f"{qid}: readings must be kana")
                if gtype == "orthography":
                    mark = re.search("【(.*)】", q["prompt"])
                    check(bool(mark and KANA.fullmatch(mark[1])), f"{qid}: underlined part must be kana")
                if gtype in ("context", "grammar-form"):
                    check(q["prompt"].count("＿＿") == 1, f"{qid}: needs one blank")
                if gtype == "composition":
                    check(q["prompt"].count("＿＿") == 3 and q["prompt"].count("★") == 1, f"{qid}: needs 3 blanks and ★")
                if gtype == "text-grammar":
                    check(any(q["prompt"] in p for p in passage or []), f"{qid}: blank {q['prompt']} not in passage")

                if listening:
                    japanese(f"{qid} ask", q["ask"], empty_ok=gtype == "response")
                    check((q["ask"] == "") == (gtype == "response"), f"{qid}: ask")
                    check(len(q["script"]) >= 1, f"{qid}: script")
                    for line in q["script"]:
                        check(set(line) == {"speaker", "ja", "vi"} and line["speaker"] in (0, 1, 2), f"{qid}: script line")
                        japanese(f"{qid} script", line["ja"])
                        vietnamese(f"{qid} script", line["vi"])
                    if gtype in ("task", "point"):
                        check(q["script"][0]["speaker"] == 0 and len(q["script"]) >= 2, f"{qid}: starts with the narrator")

                # kanji level; wrong kanji among orthography options are deliberately not limited
                shown = {k: v for k, v in q.items() if k not in ("id", "words", "lesson", "answer")}
                if gtype == "orthography":
                    shown["options"] = [options[answer]]
                high = sorted({c for s in strings(shown) for c in HAN.findall(s)} - allowed)
                check(not high, f"{qid}: kanji above {level}: {''.join(high)}")
            high = sorted({c for s in strings(passage or []) for c in HAN.findall(s)} - allowed)
            check(not high, f"{gid}: kanji above {level}: {''.join(high)}")

    check(not set(words) - used, f"{name}: words never referred to: {sorted(set(words) - used)}")
    for gtype, wanted in COUNTS[level].items():
        check(counts[gtype] == wanted, f"{name}: {gtype} has {counts[gtype]} questions, expected {wanted}")
    check(set(counts) <= set(COUNTS[level]), f"{name}: unexpected types {set(counts) - set(COUNTS[level])}")
    for (kind, size), c in sorted(positions.items()):
        spread = [c[i] for i in range(size)]
        check(max(spread) - min(spread) <= 1, f"{name} {kind}: answers not spread evenly over {size} positions: {spread}")
    print(f"{name}: {sum(counts.values())} questions, {len(words)} words; answer positions "
          + ", ".join(f"{k}/{s} {[c[i] for i in range(s)]}" for (k, s), c in sorted(positions.items())))


def main():
    if len(sys.argv) not in (2, 3):
        sys.exit(__doc__)
    folder = Path(sys.argv[2]) if len(sys.argv) == 3 else EXAMS
    paths = sorted(folder.glob("*.json"))
    check(bool(paths), f"no exams in {folder}")
    vocab = {v["id"]: v for v in json.loads((CONTENT / "vocab.json").read_text(encoding="utf-8"))}
    chars = {c for p in paths for w in json.loads(p.read_text(encoding="utf-8"))["words"] for c in w["ja"] if HAN.match(c)}
    source = kanjidic(sys.argv[1], chars)
    seen, words_everywhere = set(), {}
    for path in paths:
        check_exam(path, source, vocab, seen, words_everywhere)
    for message in errors:
        print("ERROR", message)
    print("FAILED" if errors else "OK")
    sys.exit(1 if errors else 0)


if __name__ == "__main__":
    main()
