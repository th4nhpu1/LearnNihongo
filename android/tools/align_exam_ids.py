"""Give exam words that a lesson also teaches the lesson's id (docs/exam-format.md).

Usage: python align_exam_ids.py [--check] [ASSETS_DIR]

A word with the same ja and kana as a lesson word takes its id, Hán Việt and kanji, in the word list and in
every question. Each replaced id is recorded in exam-aliases.json, from which the app moves the review cards
saved under it. Running again changes nothing. With --check nothing is written; exit status 1 if it would be.
"""
import json
import sys
from pathlib import Path

from common import CONTENT

# What must not differ between two entries with one id; the meaning may be worded differently.
SHARED = ("hanviet", "kanji")


def read(path):
    """The text with LF line ends, and the line end the file uses."""
    raw = path.read_bytes().decode("utf-8")
    newline = "\r\n" if "\r\n" in raw else "\n"
    return raw.replace("\r\n", "\n"), newline


def dump(value):
    return json.dumps(value, ensure_ascii=False)


def shared(word, field):
    if field == "kanji":
        return [{k: x.get(k) for k in ("char", "kana", "hv")} for x in word.get(field, [])]
    return word.get(field)


def align(text, lessons, changes, renames, errors, name):
    """[text] of one exam with its ids and shared fields made those of [lessons], keyed by (ja, kana)."""
    words = json.loads(text)["words"]
    ids = {w["id"] for w in words}
    for word in words:
        taught = lessons.get((word["ja"], word["kana"]))
        if taught is None:
            continue
        old, new = word["id"], taught["id"]
        fields = [f for f in SHARED if shared(word, f) != shared(taught, f)]
        if old == new and not fields:
            continue
        if old != new and new in ids:
            errors.append(f"{name}: {old} and {new} are the same word {word['ja']}")
            continue
        lines = text.split("\n")
        at = [i for i, line in enumerate(lines) if line.strip().startswith('{"id": ' + dump(old) + ",")]
        if len(at) != 1:
            errors.append(f"{name}: cannot find the line of word {old}")
            continue
        line = lines[at[0]]
        entry = dict(word, **{f: shared(taught, f) for f in SHARED})
        lines[at[0]] = line[: len(line) - len(line.lstrip())] + dump(entry) + ("," if line.rstrip().endswith(",") else "")
        text = "\n".join(lines)
        if old != new:
            # Ids are whole JSON strings, so this reaches the word list and every reference and nothing else.
            text = text.replace(dump(old), dump(new))
            renames[old] = new
            changes.append(f"{name}: {old} -> {new}")
        for field in fields:
            changes.append(f"{name}: {new} {field} {dump(shared(word, field))} -> {dump(shared(taught, field))}")
    return text


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    args = [a for a in sys.argv[1:] if a != "--check"]
    checking = "--check" in sys.argv[1:]
    if len(args) > 1 or any(a.startswith("-") for a in args):
        sys.exit(__doc__)
    assets = Path(args[0]) if args else CONTENT.parent
    vocab = json.loads((assets / "content" / "vocab.json").read_text(encoding="utf-8"))
    lessons = {(v["ja"], v["kana"]): v for v in vocab}

    changes, renames, errors, files = [], {}, [], {}
    for path in sorted((assets / "exams").glob("*.json")):
        text, newline = read(path)
        aligned = align(text, lessons, changes, renames, errors, path.stem)
        if aligned != text:
            json.loads(aligned)
            files[path] = (aligned, newline)

    if errors:
        for message in errors:
            print("ERROR", message)
        sys.exit(1)

    aliases_file = assets / "exam-aliases.json"
    aliases, newline = {}, "\n"
    if aliases_file.is_file():
        text, newline = read(aliases_file)
        aliases = json.loads(text)
    merged = {old: renames.get(new, new) for old, new in aliases.items()} | renames
    merged = {old: new for old, new in merged.items() if old != new}
    if merged != aliases:
        body = ",\n".join(f"  {dump(k)}: {dump(v)}" for k, v in sorted(merged.items()))
        files[aliases_file] = ("{\n" + body + "\n}\n", newline)

    for change in changes:
        print(change)
    if not files:
        print("OK, nothing to change")
    elif checking:
        print(f"{len(changes)} changes needed; run without --check")
        sys.exit(1)
    else:
        for path, (text, newline) in files.items():
            path.write_bytes(text.replace("\n", newline).encode("utf-8"))
        print(f"{len(changes)} changes written")


if __name__ == "__main__":
    main()
