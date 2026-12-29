package app.learnnihongo.core.content

/** A small but complete content set, in the JSON shape of docs/android-architecture.md. */
object Fixtures {
    val lesson = """
    {
      "id": "l01", "number": 1, "title": "Giới thiệu bản thân", "genki": [1], "minna": [1],
      "vocab": ["v-gakusei"], "kanji": ["k-学"],
      "grammar": [{
        "id": "g-wa-desu", "title": "A は B です", "meaning": "A là B",
        "pattern": [{ "text": "A", "role": "chủ đề", "slot": true }, { "text": "は", "role": "đọc “wa”" }],
        "explanation": "…", "extension": false,
        "examples": [{ "ja": [{ "t": "学生", "vocab": "v-gakusei" }, { "t": "です" }], "vi": "Là sinh viên." }]
      }],
      "exercises": [
        { "id": "e01", "type": "particle", "grammar": "g-wa-desu", "vi": "Tôi là sinh viên.",
          "ja": [{ "t": "リン", "kind": "name", "role": "tên người" }, { "t": "は", "kind": "particle", "blank": true }],
          "options": ["は", "の"], "answers": ["は"], "explanation": "…" },
        { "id": "e02", "type": "order", "grammar": "g-wa-desu", "vi": "…",
          "tiles": [{ "t": "です" }, { "t": "名前", "kana": "なまえ", "vi": "tên" }], "answers": [[1, 0]], "explanation": "…" },
        { "id": "e03", "type": "choice", "grammar": "g-wa-desu", "vi": "…",
          "options": [[{ "t": "です" }], [{ "t": "は" }]], "answers": [1], "explanation": "…" }
      ],
      "reading": { "id": "r01", "title": "Linh tự giới thiệu",
        "sentences": [{ "id": "s1", "ja": [{ "t": "です" }], "vi": "…" }],
        "questions": [{ "id": "q1", "vi": "Linh là ai?", "options": ["a", "b"], "answer": 0, "evidence": "s1", "explanation": "…" }] },
      "listening": { "id": "h01", "title": "Chào hỏi", "situation": "…", "speakers": ["Tanaka", "Linh"],
        "lines": [{ "id": "l1", "speaker": 0, "ja": [{ "t": "です" }], "vi": "…" }],
        "questions": [{ "id": "q1", "vi": "?", "options": ["a"], "answer": 0, "evidence": "l1", "explanation": "…" }] },
      "speaking": [{ "id": "p1", "ja": [{ "t": "です" }], "vi": "…" }]
    }
    """.trimIndent()

    val vocab = """
    [{ "id": "v-gakusei", "ja": "学生", "kana": "がくせい", "vi": "sinh viên, học sinh", "hanviet": "học sinh",
       "kanji": [{ "char": "学", "kana": "がく", "hv": "học" }, { "char": "生", "kana": "せい", "hv": "sinh" }],
       "note": null, "falseFriend": null }]
    """.trimIndent()

    val kanji = """
    [{ "id": "k-学", "char": "学", "hv": ["học"], "vi": "học", "on": ["がく"], "kun": ["まなぶ"], "strokes": 2,
       "words": ["v-gakusei"] }]
    """.trimIndent()

    val strokes = """{ "学": ["M1,1L2,2", "M3,3L4,4"] }"""

    val files = mapOf(
        "lesson01.json" to lesson,
        "vocab.json" to vocab,
        "kanji.json" to kanji,
        "strokes.json" to strokes,
    )

    fun load(files: Map<String, String> = this.files): Content = ContentLoader { files[it] }.load()
}
