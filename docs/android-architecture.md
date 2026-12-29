# Android architecture, first version (Bài 1)

Behaviour: [use-case-model.md](use-case-model.md). Look: [DESIGN.md](../DESIGN.md), with the finished screens in `design/karuta/`. Wording: `design/karuta/kit/COPY.md`. If they disagree, the use case decides behaviour and COPY.md decides wording.

## Scope

| In the first version | Later |
|---|---|
| S01 Chuẩn bị, S02 Hôm nay, S03 Lộ trình, S04 Bài 1, S05 Ngữ pháp, S06 Chi tiết từ, S07 Viết, S08 Nói, S09 Bài tập, S10 Ôn tập, S13 Đọc, S14 Nghe, S15 Danh sách từ | S11 Hán Việt, S12 Cá nhân and backup, S16-S18 exam room, reminders, kana refresher, lessons 2 and up |

- The tab bar shows only tabs that work: Hôm nay and Lộ trình for now.
- S03 lists lessons 2-5 as "Sắp có", not tappable. A link to a screen that does not exist is left out, never shown dead.

## Stack

- Project in `android/`, opened as its own Gradle project. Kotlin, Jetpack Compose, Material 3 as a base layer only (our own theme on top), Navigation Compose, Room, DataStore, kotlinx.serialization, coroutines. Manual dependency container, no DI framework.
- `minSdk 33`, `compileSdk` and `targetSdk` 36, Java 17 bytecode, built with the JDK bundled in Android Studio. Stable library versions only, in a version catalog.
- `applicationId` and package root: `app.learnnihongo`.
- **No `INTERNET` permission.** Everything is bundled: content, stroke data, fonts. Only `RECORD_AUDIO` is requested, when first needed.
- Portrait phone. Edge to edge: the ground colour runs behind the system bars, content and pinned bars respect the insets.

## Modules

| Module | Holds | Android code |
|---|---|---|
| `:core` | Content model and validation, review scheduler, stroke checker, speech comparison, scoring | None: plain Kotlin/JVM, unit tested |
| `:app` | Theme, components, screens, Room, DataStore, TTS, speech recognition, recorder | Yes |

Packages in `:app`: `ui.theme`, `ui.components`, `ui.<screen>`, `data`, `device`. A screen is a stateless composable taking a state object and callbacks, plus a view model. Every screen state in `design/karuta/screens/` gets a Compose preview.

## Content

Bundled as JSON in `android/app/src/main/assets/content/`. Ids are stable: saved progress refers to them. All text is original; Vietnamese explanations, NFC, UTF-8.

```jsonc
// lesson01.json
{
  "id": "l01", "number": 1, "title": "Giới thiệu bản thân",
  "genki": [1], "minna": [1],
  "vocab": ["v-gakusei"], "kanji": ["k-学"],
  "grammar": [{
    "id": "g-wa-desu", "title": "A は B です", "meaning": "A là B",
    "pattern": [{ "text": "A", "role": "chủ đề", "slot": true }, { "text": "は", "role": "đọc “wa”" }],
    "explanation": "…", "extension": false,
    "examples": [{ "ja": [/* tokens */], "vi": "Tôi là sinh viên." }]
  }],
  "exercises": [
    { "id": "e01", "type": "particle", "grammar": "g-wa-desu", "vi": "Tôi là sinh viên.",
      "ja": [/* tokens, one with "blank": true */], "options": ["は","の","も","を"], "answers": ["は"], "explanation": "…" },
    { "id": "e02", "type": "order", "grammar": "…", "vi": "…", "tiles": [/* tokens */], "answers": [[0,2,1]], "explanation": "…" },
    { "id": "e03", "type": "choice", "grammar": "…", "vi": "…", "options": [/* token lists */], "answers": [1], "explanation": "…" }
  ],
  "reading": { "id": "r01", "title": "Linh tự giới thiệu", "sentences": [{ "id": "s1", "ja": [], "vi": "…" }],
    "questions": [{ "id": "q1", "vi": "Linh là ai?", "options": ["…"], "answer": 0, "evidence": "s3", "explanation": "…" }] },
  "listening": { "id": "h01", "title": "Chào hỏi", "situation": "…", "speakers": ["Tanaka", "Linh"],
    "lines": [{ "id": "l1", "speaker": 0, "ja": [], "vi": "…" }], "questions": [/* as reading */] },
  "speaking": [{ "id": "p1", "ja": [], "vi": "…" }]
}
```

```jsonc
// vocab.json: list of
{ "id": "v-gakusei", "ja": "学生", "kana": "がくせい", "vi": "sinh viên, học sinh",
  "hanviet": "học sinh",            // whole word, only for Sino-Japanese compounds that read as one
  "kanji": [{ "char": "学", "kana": "がく", "hv": "học" }, { "char": "生", "kana": "せい", "hv": "sinh" }],
  "note": null, "falseFriend": null,  // falseFriend: { "assumed": "…", "actual": "…" }
  "spellings": ["…"] }              // optional: see below

// kanji.json: list of
{ "id": "k-学", "char": "学", "hv": ["học"], "vi": "học", "on": ["がく"], "kun": ["まなぶ"], "strokes": 8, "words": ["v-gakusei"] }

// strokes.json: map from character to KanjiVG paths on its 109x109 box, in stroke order
{ "学": ["M…", "M…"] }

// A token, used in every "ja" list. Spoken text is all tokens joined; punctuation is its own token.
{ "t": "学生", "vocab": "v-gakusei" }                       // word from vocab.json
{ "t": "は", "kind": "particle", "role": "chủ đề, đọc “wa”" }
{ "t": "リン", "kind": "name", "role": "tên người" }
{ "t": "です" }                                              // plain
{ "t": "名前", "kana": "なまえ", "vi": "tên" }                // glossed, not taught yet
{ "t": "リン", "kind": "name", "spellings": ["凛", "鈴"] }    // as a recogniser may write it
```

`spellings`, on a vocabulary entry or a token, lists other ways the speech recogniser may write it (はじめまして as 初めまして). It is optional, only used to compare what was heard and never shown, so it may hold kanji that are not taught. `speechTokens(tokens, vocabById)` in `:core` turns a phrase into the comparison's input, with each word's reading and spellings.

`:core` validates all of it in a unit test: ids resolve, answers exist, every kanji shown is taught or glossed, each lesson kanji has strokes and the count matches, evidence ids exist.

## Saved on the phone (Room)

`review_card` (item id, direction, step, due day, last reviewed), `review_log` (with what undo needs), `part_progress` (lesson, part, state, last and best score), `exercise_session` (resumable answers), `writing_result`, `speaking_result`. Settings in DataStore. The study day starts at 04:00 local time; the clock is injected so tests can set it.

## Device services

Interfaces in `device/`, with fakes for previews and tests:

- `Speaker`: Android TTS, offline Japanese voice only; normal and slow; reports "no voice".
- `Recognizer`: `SpeechRecognizer.createOnDeviceSpeechRecognizer` only, never the online one; reports "unsupported" and "pack missing", can request the download.
- `Recorder`: temporary file in the cache, 15 seconds at most, deleted on leaving.

## Data sources

| Data | Source | Licence |
|---|---|---|
| Stroke paths | KanjiVG | CC BY-SA 3.0 |
| Kanji readings, Vietnamese readings | KANJIDIC2 | CC BY-SA 4.0 |
| Fonts | Baloo 2, Be Vietnam Pro, Klee One | SIL OFL 1.1 |

Attribution goes in `android/NOTICE.md` and on a "Nguồn dữ liệu" screen or dialog in the app.
