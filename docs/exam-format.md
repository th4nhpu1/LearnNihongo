# Mock exam format

Behaviour: UC18 and UC19 in [use-case-model.md](use-case-model.md). One file per exam in
`android/app/src/main/assets/exams/<id>.json`, UTF-8, NFC, LF. All questions are original.

## File

```jsonc
{
  "id": "n5-1",            // equals the file name
  "level": "N5",           // "N5" or "N4"
  "title": "Đề 1",
  "sections": [ {          // always three, in this order
    "id": "n5-1-s1",
    "kind": "vocab",       // "vocab" | "grammar" | "listening"
    "minutes": 20,         // countdown: N5 20/40/30, N4 25/55/35
    "groups": [ {
      "id": "n5-1-s1-g01",
      "type": "kanji-reading",
      "instruction": "Chọn cách đọc đúng của phần trong 【】.",  // Vietnamese, one line
      "passage": ["…"],    // only text-grammar, reading-short, reading-mid, info-search; absent otherwise
      "questions": [ {
        "id": "n5-1-s1-q01",
        "prompt": "【先生】に　ききます。",  // Japanese; "" allowed for task, point, response
        "options": ["…","…","…","…"],      // 4; 3 for utterance and response
        "answer": 0,                        // index into options
        "explanation": "…",                 // Vietnamese, shown only on review
        "words": ["v-sensei"],              // ids in "words", offered for review
        "lesson": "l01",                    // optional
        "script": [ { "speaker": 0, "ja": "…", "vi": "…" } ],  // listening only
        "ask": "…"                          // listening only; "" for response
      } ]
    } ]
  } ],
  "words": [ {             // Vocab fields of the app (no note or falseFriend)
    "id": "v-sensei", "ja": "先生", "kana": "せんせい", "vi": "giáo viên",
    "hanviet": "tiên sinh",   // null unless the whole word is a real Vietnamese word
    "kanji": [ { "char": "先", "kana": "せん", "hv": "tiên" } ]
  } ]
}
```

Ids are unique across all exams and stable, since saved attempts refer to them. A word already in
`content/vocab.json` keeps its id and its `ja`, `kana`, `hanviet` and `kanji`.

After a lesson is bundled, `python android/tools/align_exam_ids.py` gives the exam words it teaches the
lesson ids (`--check` only reports). Replaced ids are recorded in `assets/exam-aliases.json`; the app moves
review cards saved under them, so commit that file with the exams and do not remove its entries.

Japanese strings are plain text, not tokens: exams have no tap-for-meaning help (UC18). Kanji stay
within the level (the list is in `validate_exams.py`); anything above is written in kana. The wrong
options of orthography questions are exempt, since they are deliberately wrong characters.

## Marks in Japanese text

| Mark | Where | Meaning |
|---|---|---|
| `【…】` | prompt | the underlined part (kanji reading, orthography) |
| `＿＿` | prompt | a blank (context, grammar form) |
| `＿＿ ＿＿ ★ ＿＿` | prompt | sentence ordering: four places; the answer is the piece that goes at `★` |
| `［1］` | passage, prompt | numbered blank of a text-grammar passage; the prompt is the mark itself |

In `usage` questions the prompt is the word and each option is a sentence. Each `passage` item is one
paragraph or one line of a notice.

## Group types

| type | Section | Options |
|---|---|---|
| `kanji-reading`, `orthography`, `context`, `paraphrase`, `usage` | vocab | 4 |
| `grammar-form`, `composition`, `text-grammar`, `reading-short`, `reading-mid`, `info-search` | grammar | 4 |
| `task`, `point` | listening | 4 |
| `utterance`, `response` | listening | 3 |

## Listening

`speaker`: 0 narrator, 1 woman, 2 man (three distinguishable voices, or one voice with different
pitch). Nothing from `script` or `vi` is shown before review. Each item plays once, at normal speed.

| type | On screen | Spoken, in order |
|---|---|---|
| `task`, `point` | the options | `script[0]` (narrator: the situation), `ask`, the rest of `script`, `ask` again |
| `utterance` | `prompt` (the situation, in place of the picture) and the numbers 1-3 | `script`, `ask`, then "1", option, "2", option, "3", option |
| `response` | the numbers 1-3 | `script`, then "1", option, "2", option, "3", option |

The options of `utterance` and `response` are read by the narrator voice and their text appears only
on review, as in the real test. No item needs intonation to be understood.

## Scoring

Sections 1 and 2 together are scaled to 120 and listening to 60 (UC19). Pass marks: N5 80 overall,
N4 90 overall; both need 38 of 120 and 19 of 60.

## Item counts

| Task type (official name) | type | N5 | N4 |
|---|---|---|---|
| Kanji reading | `kanji-reading` | 7 | 7 |
| Orthography | `orthography` | 5 | 5 |
| Contextually-defined expressions | `context` | 6 | 8 |
| Paraphrases | `paraphrase` | 3 | 4 |
| Usage | `usage` | - | 4 |
| Sentential grammar 1 | `grammar-form` | 9 | 13 |
| Sentential grammar 2 (composition) | `composition` | 4 | 4 |
| Text grammar | `text-grammar` | 4 | 4 |
| Short passages | `reading-short` | 2 | 3 |
| Mid-size passages | `reading-mid` | 2 | 3 |
| Information retrieval | `info-search` | 1 | 2 |
| Task-based comprehension | `task` | 7 | 8 |
| Point comprehension | `point` | 6 | 7 |
| Utterance expressions | `utterance` | 5 | 5 |
| Quick response | `response` | 6 | 8 |
| **Total** | | **67** | **85** |

The official figures are approximate. The number of options per task type (4, or 3 for utterance
and quick response) follows the real test as generally known; the pages below do not state it.

## Sources

Read on 2026-12-30, for structure and counts only; no question text was taken from them.

- [Changes in test time and number of test items, N4 and N5](https://www.jlpt.jp/e/topics/202009091599642827.html); the counts are in its two tables, [N5](http://www.jlpt.jp/userdata/image/N5eng.jpg) and [N4](http://www.jlpt.jp/userdata/image/N4eng.jpg).
- Purposes of test items: [N5](https://www.jlpt.jp/e/guideline/pdf/n5_e.pdf), [N4](https://www.jlpt.jp/e/guideline/pdf/n4_e.pdf) (what each task type tests, approximate text lengths).
- [Guidebook, executive summary](https://www.jlpt.jp/e/reference/pdf/guidebook_s_e.pdf) (task types; its counts and times are older).

The current [test sections page](https://www.jlpt.jp/e/guideline/testsections.html) showed a
maintenance notice, so a change after 2020 could not be ruled out.

## Checking

```
python android/tools/validate_exams.py <kanjidic2.xml.gz>
```
