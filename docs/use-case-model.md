# LearnNihongo: Use Case Model

## 1. Scope and actors

A native Android app (Kotlin, Jetpack Compose; Android 13+; phone) that teaches Japanese to one Vietnamese-speaking learner who already knows hiragana, katakana and a few kanji. It is offline and free, with no account and no paid AI. UI, explanations and meanings are in Vietnamese.

Content is one merged N5 path (roughly Genki I and Minna no Nihongo Shokyuu I). Each lesson is tagged with the matching chapters in both books. All text is original, never copied from the books. Each lesson has eight parts: Từ vựng, Ngữ pháp (with example sentences), Kanji, Bài tập ngữ pháp, Đọc, Nghe, Nói and Viết. Grammar exercises, reading and listening are separate activities, in addition to speaking and writing.

An exam room (Phòng thi) offers original mock exams in JLPT style at N5 and N4. Lessons cover N5 only; N4 exists only as exam content.

Top-level (bottom navigation) destinations are S02, S03, S11 (Hán Việt), S16 (Phòng thi) and S12.

Out of scope: pitch accent assessment, multiple users, cloud sync, lessons beyond N5 (but see Q2 and Q7), official JLPT scoring.

| Actor | Type | Role |
|---|---|---|
| Learner | Primary | Studies, practises, reviews |
| Android text-to-speech (TTS) | Supporting | Reads Japanese aloud, including exam listening |
| On-device speech recognizer | Supporting | Turns the learner's speech into Japanese text |
| Android notification/scheduling service | Supporting | Fires and shows the daily reminder |
| Android file picker/storage | Supporting | Saves and opens backup files |

**Assumptions (not explicitly confirmed by the user):** furigana hidden until tapped; progress stored on the device, with export/restore through a backup file; optional daily reminder; optional kana refresher.

Offline exception: installing the Japanese speech pack or TTS voice is done once through Android and needs a network connection. Everything else works without one.

## 2. Use case diagram

```mermaid
flowchart LR
    L["Actor: Learner"]

    subgraph APP["LearnNihongo"]
        UC01(["UC01 First-time setup"])
        UC02(["UC02 Browse learning path"])
        UC03(["UC03 Study a lesson"])
        UC04(["UC04 View vocabulary/kanji detail with Hán Việt"])
        UC05(["UC05 Practise writing a character"])
        UC06(["UC06 Practise speaking a phrase"])
        UC07(["UC07 Record and compare"])
        UC08(["UC08 Do grammar exercises"])
        UC09(["UC09 Do the daily review"])
        UC10(["UC10 Study Hán Việt sound patterns"])
        UC11(["UC11 Refresh kana"])
        UC12(["UC12 View progress"])
        UC13(["UC13 Back up and restore progress"])
        UC14(["UC14 Change settings"])
        UC15(["UC15 Receive a daily reminder"])
        UC16(["UC16 Practise reading"])
        UC17(["UC17 Practise listening"])
        UC18(["UC18 Take a mock exam"])
        UC19(["UC19 Review exam results"])
    end

    TTS["Actor: Android text-to-speech"]
    ASR["Actor: On-device speech recognizer"]
    NS["Actor: Android notification/scheduling service"]
    FS["Actor: Android file picker/storage"]

    L --- UC01
    L --- UC02
    L --- UC03
    L --- UC04
    L --- UC05
    L --- UC06
    L --- UC08
    L --- UC09
    L --- UC10
    L --- UC11
    L --- UC12
    L --- UC13
    L --- UC14
    L --- UC15
    L --- UC16
    L --- UC17
    L --- UC18
    L --- UC19

    UC03 -. "«extend»" .-> UC02
    UC04 -. "«extend»" .-> UC03
    UC04 -. "«extend»" .-> UC09
    UC05 -. "«extend»" .-> UC04
    UC05 -. "«extend»" .-> UC11
    UC06 -. "«extend»" .-> UC03
    UC07 -. "«extend»" .-> UC06
    UC08 -. "«extend»" .-> UC03
    UC09 -. "«extend»" .-> UC15
    UC10 -. "«extend»" .-> UC04
    UC11 -. "«extend»" .-> UC01
    UC13 -. "«extend»" .-> UC01
    UC05 -. "«extend»" .-> UC03
    UC16 -. "«extend»" .-> UC03
    UC17 -. "«extend»" .-> UC03
    UC04 -. "«extend»" .-> UC16
    UC04 -. "«extend»" .-> UC17
    UC18 -. "«include»" .-> UC19
    UC04 -. "«extend»" .-> UC19

    UC01 --- TTS
    UC01 --- ASR
    UC03 --- TTS
    UC04 --- TTS
    UC06 --- TTS
    UC06 --- ASR
    UC07 --- TTS
    UC09 --- TTS
    UC13 --- FS
    UC14 --- NS
    UC15 --- NS
    UC17 --- TTS
    UC18 --- TTS
    UC19 --- TTS
```

## 3. Summary

| ID | Name | Goal | Priority | Screens |
|---|---|---|---|---|
| UC01 | First-time setup | Get the app ready and know which voice features work | Should | S01 |
| UC02 | Browse learning path | See all lessons and pick one | Must | S02, S03 |
| UC03 | Study a lesson | Learn a lesson's content | Must | S04, S05, S15 |
| UC04 | View vocabulary/kanji detail with Hán Việt | Understand a word or kanji using Hán Việt | Must | S06 |
| UC05 | Practise writing a character | Write a character with correct strokes | Must | S07 |
| UC06 | Practise speaking a phrase | Repeat a phrase and see what was recognized | Must | S08 |
| UC07 | Record and compare | Compare own voice with the model by ear | Should | S08 |
| UC08 | Do grammar exercises | Practise a lesson's grammar | Must | S09 |
| UC09 | Do the daily review | Retain vocabulary and kanji by spaced repetition | Must | S02, S10 |
| UC10 | Study Hán Việt sound patterns | Guess on'yomi from Hán Việt | Should | S11 |
| UC11 | Refresh kana | Revisit hiragana and katakana | Could | S07, S09 |
| UC12 | View progress | See what has been learned | Should | S12 |
| UC13 | Back up and restore progress | Not lose progress | Should | S01, S12 |
| UC14 | Change settings | Adjust the app | Should | S12 |
| UC15 | Receive a daily reminder | Be prompted to review | Could | S02, S12 |
| UC16 | Practise reading | Understand a short text or dialogue | Must | S13 |
| UC17 | Practise listening | Understand spoken Japanese | Must | S14 |
| UC18 | Take a mock exam | Test N5 or N4 level under exam conditions | Must | S16, S17 |
| UC19 | Review exam results | Learn from an exam attempt | Must | S12, S16, S18 |

**Screens:** S01 Onboarding; S02 Home (Hôm nay); S03 Learning path (Lộ trình); S04 Lesson overview; S05 Grammar; S06 Vocabulary/kanji detail; S07 Writing; S08 Speaking (includes record and compare); S09 Exercise; S10 Review; S11 Hán Việt patterns; S12 Progress and settings (includes backup); S13 Reading; S14 Listening; S15 Word list (Danh sách từ); S16 Exam room (Phòng thi); S17 Exam question; S18 Exam result.

## 4. Specifications

### UC01 First-time setup (brief)

**Goal:** Start studying with a clear view of which features are available.

**Main flow**
1. On first launch, S01 introduces the app in Vietnamese.
2. The app checks for a Japanese TTS voice and the Japanese on-device speech pack.
3. For each missing item, it explains what stops working and offers to open the Android install/settings step.
4. The learner optionally opens the kana refresher (UC11) or restores a backup (UC13).
5. The learner finishes and lands on S02.

**Key exceptions**
- Voice or pack missing and not installed (skipped, or no network): setup still completes; the affected features show how to install later.
- Setup can be skipped. Microphone and notification permissions are requested only when first needed.
- App closed during setup: setup starts again on the next launch.

### UC02 Browse learning path (brief)

**Goal:** Find a lesson and see where the learner stands.

**Main flow**
1. The learner opens S03 (directly or through the "continue lesson" shortcut on S02).
2. The path lists lessons in order, each with title, Genki and Minna no Nihongo chapter tags, and state: not started, in progress or completed.
3. The learner selects a lesson and S04 opens (UC03).

**Key exceptions**
- No lesson is locked; any can be opened in any order (proposed).
- A lesson with no matching chapter in one book shows only the other tag.

### UC03 Study a lesson (full)

**Trigger:** The learner selects a lesson on S03, or "continue" on S02.

**Preconditions:** Lesson content is bundled with the app.

**Main flow**
1. S04 shows the lesson's parts (Từ vựng, Ngữ pháp, Kanji, Bài tập ngữ pháp, Đọc, Nghe, Nói, Viết), each with its completion state.
2. The learner opens a part.
3. S15 (Danh sách từ) lists the lesson's vocabulary and kanji with reading and Vietnamese meaning; grammar (S05) shows each point with a Vietnamese explanation and its example sentences.
4. The learner taps a word to reveal furigana, a speaker button to hear it, or an item to see its detail (UC04).
5. On S15 the learner taps "Đánh dấu đã học" to mark Từ vựng or Kanji done, whichever was opened (proposed). On S05 they tap "Đã hiểu, làm bài tập", which marks Ngữ pháp done and opens UC08.
6. The app records completion and, for vocabulary and kanji, adds the items to the review queue.
7. The learner continues with another part: Bài tập ngữ pháp (UC08), Đọc (UC16), Nghe (UC17), Nói (UC06) or Viết (UC05).
8. When all parts that count are done, the lesson is marked completed.

**Alternate and exception flows**
- 2a. Lesson has no kanji: Kanji and Viết are not shown and do not count toward completion.
- 4a. No Japanese TTS voice: speaker buttons are disabled with an explanation and an install link; all text remains usable.
- 4b. Word is normally written in kana (これ, とても, パン): no furigana and no kanji section.
- 5a. Learner leaves without marking done: the part stays unfinished and its items do not enter the queue.
- 5b. App closed or killed mid-lesson: on return, S02 offers to continue at the same lesson, part and position.
- 6a. An item already in the queue (from an earlier lesson or added by hand): no duplicate, and its schedule is unchanged.
- 8a. Nghe unavailable (no Japanese voice): it does not block completion.
- 8b. Nói impossible (microphone permission denied, so neither recognition nor recording works): it does not block completion (proposed).
- 8c. A part that was skipped as unavailable becomes available later: it can be done, and the lesson stays completed (proposed).

**Postconditions:** Part states and position are saved; new items are due from the next study day.

**Business rules**
- An item enters the review queue when its vocabulary or kanji part is marked done (proposed), or when the learner adds it manually on S06 (proposed). Its first review is due the next study day (proposed).
- Completion rule for each part:

| Part | Done when |
|---|---|
| Từ vựng, Kanji | The learner taps "Đánh dấu đã học" on S15 |
| Ngữ pháp | The learner taps "Đã hiểu, làm bài tập" on S05 |
| Bài tập ngữ pháp (UC08) | Score of 70% or more (proposed) |
| Đọc (UC16) | Comprehension score of 70% or more (proposed) |
| Nghe (UC17) | Comprehension score of 70% or more (proposed) |
| Nói (UC06, UC07) | Each phrase attempted once, whatever the result (proposed) |
| Viết (UC05) | Each lesson kanji with stroke data written to the last stroke once from memory; a traced kanji does not count; skipped strokes allowed (proposed) |
- Furigana is hidden until tapped (assumption); a setting can always show it (proposed).

### UC04 View vocabulary/kanji detail with Hán Việt (full)

**Trigger:** The learner taps a word or kanji in a lesson, review, exam result or another detail screen.

**Preconditions:** The item exists in the bundled content.

**Main flow**
1. S06 shows the item, reading, Vietnamese meaning, audio button and the lessons where it appears.
2. For a kanji: Hán Việt reading, on'yomi, kun'yomi, and example words.
3. For a Sino-Japanese compound: the word's Hán Việt reading and that of each kanji, for example 大学 (だいがく) = đại học, 電話 (でんわ) = điện thoại.
4. If it is a false friend, a warning states the Hán Việt reading, what a Vietnamese reader would assume, and the real Japanese meaning.
5. Where a sound pattern applies, a link to it is shown (UC10).
6. The learner may practise writing a kanji (UC05), play audio, add the item to review, or go back.

**Alternate and exception flows**
- 2a. Kanji has several Hán Việt readings (行: hành, hàng; 楽: lạc, nhạc): the reading matching the current word or meaning is shown first, the others below.
- 2b. No Hán Việt reading available: the line is omitted and an ordinary memory hint is shown. No reading is invented.
- 3a. Native Japanese word written with kanji (手紙, てがみ): no word-level Hán Việt as if it were a Vietnamese word; per-kanji Hán Việt (thủ, chỉ) is shown as a memory aid with an ordinary memory hint.
- 3b. Word with no kanji (とても): no Hán Việt section; an ordinary memory hint is shown.
- 3c. Irregular whole-word reading (今日, きょう): marked as a special reading that cannot be derived from the individual kanji.
- 6a. No TTS voice: audio disabled, as in UC03 4a.
- 6b. No stroke data for the character: the writing button is hidden.

**Postconditions:** None, unless the item is added to review.

**Business rules**
- False-friend examples: 勉強 (べんきょう) = miễn cưỡng, but means "học tập"; 大丈夫 (だいじょうぶ) = đại trượng phu, but means "ổn, không sao".
- Hán Việt readings come from KANJIDIC2 and are checked by hand for all lesson kanji and compounds before release (proposed).

### UC05 Practise writing a character (full)

**Trigger:** The learner opens the Viết part on S04 (S07 then goes through the lesson's kanji), taps "write" on a word's S06, or picks a kana in UC11. A kanji's own S06 has a box to trace it in.

**Preconditions:** KanjiVG stroke data exists for the character.

**Main flow**
1. S07 shows an empty writing box, the meaning and reading, and the stroke count. The lesson's Viết part is memory mode only (empty box). For a single character the learner chooses trace mode (faint outline) or memory mode.
2. The learner draws one stroke.
3. The app checks order, direction and shape against the expected stroke.
4. A correct stroke is accepted and replaced by a clean version; the counter advances.
5. Steps 2 to 4 repeat until the last stroke.
6. The app shows the completed character, the number of mistakes and hints used, and the stroke-order animation.
7. The learner retries, goes to the next character or returns.

**Alternate and exception flows**
- 1a. At any time, except before the last stroke in the Viết part, the learner can replay the stroke order: the animation plays over the box, then drawing resumes with accepted strokes kept (proposed).
- 2a. Accidental tap or very short mark: ignored, not counted as a mistake. A genuine short stroke (dot) is still accepted.
- 2b. A second finger or palm touches the box: only the first touch is drawn.
- 2c. The learner asks for a hint: the next stroke's start point and direction are shown.
- 2d. At any time, the learner can restart the character: the box is cleared.
- 3a. Wrong order (the drawn stroke matches a later one): rejected with "sai thứ tự nét"; the expected stroke is not yet revealed.
- 3b. Wrong direction: rejected with "sai hướng nét" and an arrow showing the direction.
- 3c. Wrong shape or position: rejected with "nét chưa đúng".
- 3d. Second failure on the same stroke: the start point and direction are shown (proposed).
- 3e. Third failure: the stroke is animated over the box for the learner to trace (proposed).
- 3f. Fifth failure: the learner may skip the stroke; the app fills it in and counts it as missed (proposed).
- 5a. App closed or screen left mid-character: the drawing is discarded and the character restarts next time.

**Postconditions:** The attempt's result (date, mistakes, hints) is saved for progress. The Viết part is marked done when its rule in UC03 is met; leaving midway keeps the kanji already finished.

**Business rules**
- A rejected stroke stays visible in red until the learner next touches the box, then clears.
- Shape tolerance is lenient about size and small offsets and strict about order and direction (proposed).
- "Clean" means no mistakes and no hints, in memory mode (proposed).
- Writing results do not change the review schedule (proposed, see Q4).

### UC06 Practise speaking a phrase (full)

**Trigger:** The learner opens speaking practice from a lesson (S04) and S08 opens.

**Preconditions:** For recognition: microphone permission and the Japanese on-device speech pack.

**Main flow**
1. S08 shows a phrase with its Vietnamese meaning (furigana on tap).
2. The learner listens to it (normal or slow) as often as wanted.
3. The learner taps the microphone and repeats the phrase.
4. The recognizer returns the text it heard.
5. The app marks which words of the target were recognized and which were not, and shows the recognized text.
6. The learner retries or moves to the next phrase.
7. After the last phrase, a summary lists phrases with unrecognized parts.

**Alternate and exception flows**
- 1a. Speech pack missing or on-device recognition unsupported: the app explains, offers installation and switches to record-and-compare (UC07).
- 2a. No TTS voice: listening is disabled with an install link; the learner can still read and speak.
- 3a. Microphone permission not yet granted: the app explains why and requests it.
- 3b. Permission denied: the phrase can still be read and heard; recording and recognition are disabled, with a link to app settings (needed once Android stops showing the prompt).
- 4a. No speech, too much noise or nothing recognized: "không nghe rõ", retry; the attempt is not scored.
- 4b. Recognizer error or microphone in use by another app: show a retry option and UC07 as an alternative.
- 4c. Interrupted (call, app in background): listening stops, nothing is scored.
- 6a. Repeated mismatch: after three attempts, suggest record-and-compare (proposed). The learner can always move on.

**Postconditions:** Phrases attempted are saved. Audio used for recognition is not kept.

**Business rules**
- The result reports recognized words only. It never rates pronunciation or pitch accent, and the screen says so.
- A word counts as matched whether the recognizer writes it in kanji or kana; punctuation and spacing are ignored (proposed).
- Nothing is sent off the device; no online recognition is used as a fallback.

### UC07 Record and compare (full)

Extends UC06 at steps 1a, 4b and 6a, and on the learner's request.

**Trigger:** The learner chooses "ghi âm và so sánh" on S08, or recognition is unavailable.

**Preconditions:** Microphone permission.

**Main flow**
1. S08 shows the current phrase with model audio.
2. The learner records themselves repeating it and stops.
3. The learner plays the model and their recording, one after the other or separately.
4. The learner marks the phrase "ổn" or "cần luyện thêm" (proposed).
5. The learner re-records or continues with the next phrase.

**Alternate and exception flows**
- 1a. No TTS voice: only the learner's recording can be played; the screen says comparison is not possible without a voice.
- 2a. Permission missing or denied: as UC06 3a and 3b.
- 2b. Recording reaches 15 seconds: it stops automatically (proposed).
- 2c. Silent or failed recording, or interruption: discard it and ask to record again.

**Postconditions:** The self-assessment is saved; the phrase counts as attempted.

**Business rules**
- Recordings are temporary: replaced on re-record, deleted on leaving S08, and not included in backups (proposed).
- No automatic score is given.

### UC08 Do grammar exercises (full)

**Trigger:** The learner opens Bài tập ngữ pháp on S04, or taps "Đã hiểu, làm bài tập" on S05.

**Preconditions:** The lesson has grammar exercises.

**Main flow**
1. S09 shows the number of questions and starts.
2. A question appears: particle fill-in, word-tile sentence ordering, conjugation or form change (where the lesson has them), or choosing the right sentence.
3. The learner answers and taps "Kiểm tra", which is disabled until an answer is chosen.
4. The app shows right or wrong, the correct answer and a short Vietnamese explanation.
5. Steps 2 to 4 repeat.
6. Wrong questions are asked once more at the end (proposed).
7. The app shows the score and the grammar points to revisit.

**Alternate and exception flows**
- 2a. The learner wants to check the rule: the grammar point opens on S05 and they return to the same question (proposed).
- 3a. Several answers are valid (for example word order): every listed valid answer is accepted.
- 5a. Learner leaves or the app is closed: answered questions are saved and the set can be resumed or restarted.
- 7a. Score below 70%: the part stays unfinished; offer retry (proposed).

**Postconditions:** Score and date saved; part marked done if the pass mark is reached.

**Business rules**
- The score uses first answers only (proposed).
- Answers need no Japanese keyboard: tap options or tiles (proposed).
- A retry never removes a completion already earned (proposed).
- Exercise results do not change the review schedule (proposed).

### UC09 Do the daily review (full)

**Trigger:** The learner taps the review button on S02 or a reminder (UC15).

**Preconditions:** None. An empty queue is handled in 1a.

**Main flow**
1. S02 shows the number of due cards; the learner starts and S10 opens.
2. A card asks: a Japanese word (recognition), or a Vietnamese meaning (recall, and every kanji).
3. The learner answers. A word: taps one of four choices. A kanji, shown by its meaning and readings: writes it from memory, or taps "Không nhớ".
4. The app grades the answer itself, saves the grade immediately and schedules the next review.
5. The result shows right or wrong, the reading and meaning, audio, and when the card comes back.
6. The learner goes on with "Tiếp tục".
7. Steps 2 to 6 repeat until the session is finished.
8. A summary shows cards reviewed, forgotten, and still due.

**Alternate and exception flows**
- 1a. Nothing due: S02 says so, shows when the next cards are due and suggests continuing the path. With no items at all, it suggests starting a lesson.
- 1b. Large overdue backlog: a session holds at most 50 cards, most overdue first (proposed); the learner may start another. The remaining count is shown without penalty.
- 1c. More than 100 cards overdue: suggest clearing reviews before finishing new vocabulary or kanji parts; nothing is blocked (proposed).
- 3a. A kanji without stroke data is shown, and the learner says "Nhớ" or "Không nhớ".
- 5a. The learner undoes the last answer, and the card is asked again.
- 5b. The learner opens full detail (UC04) and returns to the same card.
- 5c. No TTS voice: the button is omitted.
- 7a. App closed mid-review: graded cards stay saved; ungraded ones are still due.

**Postconditions:** Each graded card has a new due date; the day's activity is recorded.

**Business rules**
- Only vocabulary and kanji are in the queue (entry rule in UC03). Kana are not (proposed).
- Interval ladder: 1, 3, 7, 14, 30, 90, 180 days; 180 days is the maximum (proposed).
- A right choice counts as "Được" and a wrong one as "Quên". A kanji written without a slip is "Được", with up to two mistakes and hints together "Khó", with more or a skipped stroke "Quên"; starting the character again does not clear the slips.
- "Được" moves the card one step up the ladder; "Dễ" moves it two steps; "Khó" repeats the current interval (proposed).
- "Quên" returns the card later in the same session and resets its interval to 1 day (proposed).
- A brand-new card counts as being on the 1-day step: "Khó" gives 1 day, "Được" 3 days, "Dễ" 7 days; "Quên" repeats it in the session, then 1 day (proposed).
- Each word has a recognition and a recall card, never both in one session; recall starts once the recognition interval reaches or passes 7 days (proposed, see Q3). Kanji have recognition cards only (proposed).
- A study day starts at 04:00 local time (proposed). Missed days only leave cards overdue; nothing is lost.

### UC10 Study Hán Việt sound patterns (brief)

**Goal:** Guess on'yomi from Hán Việt.

**Main flow**
1. The learner opens S11 from the bottom navigation or from S06.
2. Patterns are listed with a Vietnamese explanation and examples. They are tendencies, for example:
   - Ending -n or -m often gives ん: 山 sơn → さん, 三 tam → さん.
   - Ending -c or -ch often gives く or き: 学 học → がく, 石 thạch → せき.
   - Ending -t often gives つ or ち: 出 xuất → しゅつ, 一 nhất → いち.
   - Ending -ng or -nh often gives a long vowel: 東 đông → とう, 生 sinh → せい.
3. The learner tries to guess the on'yomi of example kanji, then reveals the answer.

**Key exceptions**
- Each pattern shows known counterexamples where the lesson content has them, and states that kun'yomi cannot be predicted this way.

### UC11 Refresh kana (brief)

**Goal:** Revisit hiragana and katakana; optional (assumption).

**Main flow**
1. The learner opens the refresher from S01 or S03.
2. The learner chooses hiragana or katakana and a group.
3. A kana quiz runs on S09, reusing the question format of UC08.
4. Optionally, the learner practises writing any kana on S07 (UC05).

**Key exceptions**
- It never affects lesson completion or the review queue (proposed).

### UC12 View progress (brief)

**Goal:** See how far the learner has got.

**Main flow**
1. The learner opens S12.
2. It shows lessons completed, cards due, number of days studied and date of last backup.
3. It shows progress by skill: vocabulary and kanji (new, learning, well known), grammar, reading and listening (parts done and latest scores), speaking (phrases attempted) and writing (kanji written, and written clean).
4. It shows exam history (date, level, full or section, estimate); an attempt opens on S18 (UC19).

**Key exceptions**
- No data yet: show an empty state that points to the first lesson.
- "Well known" means the interval has reached or passed 30 days (proposed).

### UC13 Back up and restore progress (full)

**Trigger:** The learner chooses export or restore on S12, or restore on S01.

**Preconditions:** None for export. Restore needs a backup file.

**Main flow (export)**
1. The learner chooses export.
2. The Android file picker opens with a suggested name containing the date (proposed).
3. The learner picks a location.
4. The app writes the file, confirms success and records the backup date.

**Main flow (restore)**

5. The learner chooses restore and picks a file.
6. The app checks that it is a LearnNihongo backup, intact and of a supported version.
7. The app shows the backup's date and summary next to the current progress.
8. The learner confirms that current progress will be replaced.
9. The app replaces progress and settings and reports success.

**Alternate and exception flows**
- 3a, 5a. Picker cancelled: nothing changes.
- 4a. Write fails (no space, location unavailable): report it, do not record a backup date, remove the partial file if possible.
- 6a. Not a backup file, or corrupt or incomplete: reject with the reason; existing progress is untouched.
- 6b. Made by a newer app version: reject and ask to update the app; existing progress is untouched.
- 6c. Older version: convert it, then continue; if conversion fails, treat as 6a.
- 8a. Learner does not confirm: nothing changes.
- 9a. Restore fails or the app is closed partway: the previous progress remains complete. A half-restored state is never visible.

**Postconditions:** Export: a file exists at the chosen location. Restore: progress equals the backup, or is exactly as before.

**Business rules**
- Restore replaces; it does not merge (proposed).
- Before replacing, the app keeps one automatic safety copy of the current progress and offers to undo the restore (proposed).
- A backup holds lesson states, review schedule, practice results (including grammar, reading, listening, speaking and writing), finished exam attempts and settings, not lesson content, exam sets or recordings. An unfinished exam is not included, and restore discards it (proposed).
- If the last backup is over 30 days old, S12 shows a reminder to export (proposed).

### UC14 Change settings (brief)

**Goal:** Adjust behaviour.

**Main flow**
1. The learner opens S12.
2. They change: furigana default, speech speed, daily reminder on/off and time, or cards per session (items proposed).
3. They can check the status of the TTS voice, speech pack and microphone/notification permissions, and open the matching Android settings.
4. Changes apply immediately.

**Key exceptions**
- Turning the reminder on without notification permission follows UC15's permission handling.
- Lowering cards per session does not remove any due cards.

### UC15 Receive a daily reminder (brief)

**Goal:** Remember to review; optional (assumption).

**Main flow**
1. The learner enables the reminder and picks a time on S12.
2. The app requests notification permission and schedules the reminder.
3. At about that time Android shows a notification with the number of due cards.
4. Tapping it opens S02, from which review starts (UC09).

**Key exceptions**
- Permission denied: the reminder stays off, the reason is shown with a link to settings; all other features work.
- Permission revoked later: the setting shows as not working.
- Nothing due, or already reviewed today: no notification (proposed).
- Delivery may be delayed by battery saving; exact timing is not promised (proposed).
- The reminder survives a phone restart and follows local time after a time-zone change.

### UC16 Practise reading (full)

**Trigger:** The learner opens Đọc on S04.

**Preconditions:** The lesson has a reading text.

**Main flow**
1. S13 shows a short original passage or dialogue, a gloss list for any new word, and the comprehension questions. The translation is hidden.
2. The learner reads. Tapping a word shows its furigana, Vietnamese meaning and Hán Việt, with a link to full detail (UC04).
3. The learner answers the questions, asked in Vietnamese or simple Japanese, by tapping an option.
4. The learner taps "Kiểm tra", which is disabled until an answer is chosen for every question shown.
5. The app shows right or wrong for each question, with a Vietnamese explanation that highlights the sentence holding the answer.
6. The Vietnamese translation becomes available and the score is shown.
7. The part is marked done if the pass mark is reached.

**Alternate and exception flows**
- 2a. Many words tapped: one popup at a time, the next tap replaces it; no limit and no penalty. The tapped words are listed with the results and can be added to review (proposed).
- 2b. Tapped item is a particle or a name: its role or reading is shown, with no Hán Việt. Words with no Hán Việt omit that line (UC04 rules).
- 2c. The learner asks for the translation before tapping "Kiểm tra": it is shown straight away, and the attempt is noted "đã xem bản dịch" but still counts (proposed).
- 4a. Some questions unanswered: "Kiểm tra" stays disabled.
- 4b. Screen left or app closed midway: chosen answers and reading position are saved; the learner can resume or restart.
- 7a. Score below 70%: offer to re-read and retry (proposed).

**Postconditions:** Score and date saved; part completion updated.

**Business rules**
- The text uses only vocabulary and grammar from this and earlier lessons in path order; anything else is glossed. Kanji not yet taught are written in kana or carry a gloss (proposed).
- Re-reading is always available. It opens with answers cleared and translation hidden; an earned completion is never removed, and the latest and best scores are kept (proposed).
- Results do not change the review schedule (proposed).

### UC17 Practise listening (full)

**Trigger:** The learner opens Nghe on S04.

**Preconditions:** The lesson has a listening item and a Japanese TTS voice is installed.

**Main flow**
1. S14 shows the situation in Vietnamese, the speaker names and the comprehension questions. The transcript is hidden.
2. The learner plays the dialogue or sentence, at normal or slow speed, and replays it as often as wanted.
3. The learner answers the questions by tapping an option.
4. The learner taps "Kiểm tra", which is disabled until an answer is chosen for every question shown.
5. The app shows right or wrong with a Vietnamese explanation that points to the line holding the answer.
6. The transcript appears with speaker names; each line can be replayed and words tapped for detail (UC04).
7. The score is shown and the part is marked done if the pass mark is reached.

**Alternate and exception flows**
- 1a. No Japanese voice: S14 says why the activity is unavailable and offers to install the voice. The transcript is not offered as a substitute (proposed). Lesson completion is not blocked.
- 2a. Media volume is zero or muted: the app says so and lets the learner raise it; it never changes the volume by itself.
- 2b. Call, headphones unplugged, another app taking audio, or app sent to the background: playback stops and does not restart by itself; playing again starts from the interrupted line (proposed).
- 2c. Two speakers but only one Japanese voice: the current speaker's name is shown during playback, with a short pause between lines and a different pitch per speaker (proposed).
- 2d. The voice fails during playback: stop, offer retry, then treat as 1a.
- 4a. Some questions unanswered: "Kiểm tra" stays disabled.
- 4b. Screen left or app closed midway: chosen answers are saved; the audio starts from the beginning on return.
- 7a. Score below 70%: offer to retry (proposed).

**Postconditions:** Score and date saved; part completion updated.

**Business rules**
- All audio is generated by Android TTS on the device; no network is needed once the voice is installed.
- Dialogues are original and use only vocabulary and grammar from this and earlier lessons; new words are glossed after "Kiểm tra" (proposed).
- The transcript stays hidden until "Kiểm tra" is tapped. Replay count and speed do not affect the score (proposed).
- A retry never removes an earned completion (proposed). Results do not change the review schedule (proposed).

### UC18 Take a mock exam (full)

**Trigger:** The learner opens the exam room (S16) from the bottom navigation.

**Preconditions:** Exam sets are bundled with the app. Listening needs a Japanese TTS voice.

**Exam structure (from jlpt.jp)**

| Section | N5 time | N4 time | Scoring section |
|---|---|---|---|
| 1. Vocabulary/kanji (Language Knowledge: Vocabulary) | 20 min | 25 min | Language Knowledge + Reading, 0-120 |
| 2. Grammar and reading | 40 min | 55 min | (same as above) |
| 3. Listening | 30 min | 35 min | Listening, 0-60 |

| Pass marks | N5 | N4 |
|---|---|---|
| Overall (of 180) | 80 | 90 |
| Language Knowledge + Reading (of 120) | 38 | 38 |
| Listening (of 60) | 19 | 19 |

A pass needs the overall mark and both sectional minimums.

Sources, checked on 2026-12-29:
- [Changes in test time for N4 and N5](https://www.jlpt.jp/e/topics/202009091599642827.html) (times in force since December 2020).
- [Pass marks for N4 and N5](https://www.jlpt.jp/e/topics/201101311296451824.html).
- [Scaled scores](https://www.jlpt.jp/e/about/pdf/scaledscore_e.pdf) (score ranges; scores are calculated with Item Response Theory from answering patterns).

The current test-section and results pages on jlpt.jp were under maintenance, so later changes to times or pass marks could not be ruled out.

**Main flow**
1. On S16 the learner chooses N5 or N4, then a full exam or a single section, then a set.
2. S16 shows the sections, times, rules and whether this set was taken before. For a single section, the learner may turn the timer off (proposed).
3. The learner starts the section; S17 shows the first question and a visible countdown.
4. The learner answers, moves between questions, changes answers and flags questions within the section. No feedback is given.
5. In listening, each item plays once and cannot be replayed; its answer can still be changed until the section ends.
6. The learner taps "Nộp phần thi" and confirms. The section is closed and cannot be reopened.
7. In a full exam, a break screen appears; the next section and its countdown start when the learner taps start (proposed). Steps 3 to 6 repeat.
8. After the last section, the attempt is saved and S18 shows the result (UC19).

**Alternate and exception flows**
- 1a. N4 chosen: a notice says the lessons cover N5 only, so much may be unfamiliar. The exam is still allowed.
- 2a. Set already taken or started: it is allowed, and the result is labelled "lần làm lại".
- 3a. No Japanese voice: listening single-section practice is unavailable, with an install link. A full exam can be started after a warning; listening is left out, the result is marked "chưa đầy đủ" and has no overall pass/fail estimate.
- 3b. Media volume is zero before listening: ask the learner to raise it before the countdown starts.
- 4a. Time runs out: the answers so far are submitted automatically, unanswered questions count as wrong, and the app moves to step 7 or 8.
- 5a. Call, headphones unplugged or other audio interruption during an item: playback stops; the item may be played once more from its start (proposed). The countdown keeps running. The result notes the replay.
- 5b. Voice fails during listening: offer retry; if it still fails, leave the listening section out as in 3a.
- 6a. Unanswered questions: the confirmation shows how many and lets the learner go back or submit anyway.
- 6b. The learner leaves through Back: choose to continue, submit the section now, or abandon the exam. An abandoned exam is discarded and not added to history, but its set counts as taken (proposed).
- 6c. App left, killed or phone restarted during a timed section: see the clock rule below.

**Postconditions:** A finished attempt is in the history. Lessons, completion and the review schedule are unchanged.

**Business rules**
- Questions are original, written in JLPT style, never copied from past papers or textbooks. They come as fixed sets bundled offline. Question counts per section follow the real test approximately (proposed).
- No furigana taps, translations, Hán Việt or dictionary help during an exam, whatever the settings say. Listening uses normal speed (proposed) and shows no transcript.
- Clock rule (proposed): a section's countdown runs in real time from its start and never pauses. Reopening the app, including from a reminder, returns straight to the exam with the remaining time and saved answers; if time has expired, rule 4a applies. An accidental kill therefore costs only the time away, and leaving to look things up uses exam time. A listening item that was playing is treated as in 5a. Changing the phone's clock gives no extra time.
- While a timed section runs, the rest of the app is not reachable except by 6b.
- A full exam closed on a break screen stays there and can be resumed or abandoned (proposed).
- With the timer off, practice can be left and resumed, and the result is marked "không tính giờ" (proposed).

### UC19 Review exam results (full)

**Trigger:** An exam is submitted (UC18), or the learner opens a past attempt from S16 or S12.

**Preconditions:** A finished attempt exists.

**Main flow**
1. S18 shows the level, date, labels, each section's correct answers and time used, and the estimated result, clearly marked "ước tính".
2. The learner opens the question list and can filter to wrong, unanswered or flagged questions.
3. Each question shows the learner's answer, the correct answer, a Vietnamese explanation and Hán Việt where available.
4. Listening questions show the transcript, and lines can now be replayed.
5. The learner adds wrong words to review through their detail screen (UC04).
6. Where a related lesson exists, a link opens it (S04).

**Alternate and exception flows**
- 1a. Listening left out: marked "chưa đầy đủ"; the finished sections are shown, with no overall pass/fail.
- 1b. Single-section practice: show the section result only, with no pass/fail estimate (proposed).
- 4a. No Japanese voice: the transcript is shown without replay.
- 5a. Word already in the review queue: no duplicate; its schedule is unchanged.
- 6a. No related lesson (common for N4): no link is shown.
- 6b. No history yet: S16 shows an empty state.

**Postconditions:** Words added by the learner enter the queue, due the next study day.

**Business rules**
- The real JLPT uses scaled scores that the app cannot reproduce. Estimate (proposed): the share of correct answers over sections 1 and 2 together is multiplied by 120, and the share in listening by 60; both and their total are compared with the pass marks above. S18 states that this may differ considerably from a real result.
- All finished attempts are kept (proposed). A repeat is always labelled, since remembered questions raise the score.
- Words tested in exams have their own reading, meaning and Hán Việt entry, so that N4 words can also be added to review (proposed).

## 5. Open questions

| # | Decision | Recommended default |
|---|---|---|
| Q1 | Should lessons unlock in order? | No, all open; the path suggests the next one. |
| Q2 | Minna no Nihongo I has some points usually counted above N5. Include them? | Yes, labelled as extension, not required for lesson completion. |
| Q3 | Review words Japanese to Vietnamese only, or also Vietnamese to Japanese? | Both, with recall starting later (UC09); it roughly increases word cards to two per word. |
| Q4 | Should kanji review require writing the character? | No; writing stays separate practice so reviews remain quick. |
| Q5 | Self-grade with four buttons (Quên / Khó / Được / Dễ) or two? | Changed: the app grades the answers itself (see UC09). Earlier: four: it matches the Anki-like spaced repetition chosen and lets easy cards move faster. Simpler alternative: two (Quên / Được), with fewer decisions per card. |
| Q6 | How many full exam sets per level in the first version? | One for N5 and one for N4; add more later. |
| Q7 | Should N4 lessons follow later? | Yes, after the N5 path has been used; for now N4 is exam content only. |
