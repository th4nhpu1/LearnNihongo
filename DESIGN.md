# Design: LearnNihongo ("Karuta and the cat")

Status: draft, 2026-12-29. Written from the code in `design/karuta/` and the direction contract in `.impeccable/surfaces/app-screens.md`. The finish review has not run yet: 3 of 18 screens are approved (Main, Lesson1, Review); the other 15 are drafts waiting for the user's review. Section 9 lists what is still unverified.

## 1. Idea

Anything to remember is a karuta card that you flip and grab. The app refuses the white list-of-rows look of most study apps: saturated flat grounds fill the screen, the cards are white with thick coloured borders, and a white cat with one dark ear patch belongs to the app.

Story of the first screen: the learner opens the app, sees which card is next, grabs it, and sees the pile change.

Voice: Vietnamese, concise and neutral ("gọn, trung tính"). Personality comes from colour, picture and motion, never from jokes or chatty copy. Copy rules: `design/karuta/kit/COPY.md`.

## 2. Colour

| Role | Value | Notes |
|---|---|---|
| Ink (text) | `#23304D` | All body text on white and light grounds |
| Ink, secondary | `#3F4C6B` | ≥4.5:1 on white and every skill tint |
| Primary button | `#C4311C`, white text | One primary per screen state |
| Dark panel | `#12663F`, white text | "Học tiếp" panel on Hôm nay |
| Correct / wrong | `#12663F` / `#AE2D19` | Always with a word ("Đúng", "Chưa đúng") and an icon |

Tab grounds: Hôm nay `#FFC93C`, Lộ trình `#9ADCF7`, Phòng thi `#2E3A8C` (white text, cards stay ink on white), Hán Việt `#FFA08A`, Cá nhân `#BDEBD3`.

Skills. The border colour names the skill and always comes with its kana and its name, never colour alone. A focused practice screen uses the skill's tint as its ground.

| Skill | Kana | Border | Tint (ground) | Text on tint |
|---|---|---|---|---|
| Từ vựng | ご | `#1FA36B` | `#E2F6EC` | `#12663F` |
| Ngữ pháp | ぶ | `#2B6FE0` | `#E4EEFD` | `#1B4FA8` |
| Kanji | じ | `#E8452F` | `#FDE7E3` | `#AE2D19` |
| Bài tập ngữ pháp | れ | `#4B4FC4` | `#E8E9FA` | `#3A3DA3` |
| Đọc | よ | `#8A4FD0` | `#F1E8FC` | `#6A34AD` |
| Nghe | き | `#E57A00` | `#FFEFD6` | `#8A4700` |
| Nói | は | `#D93A7C` | `#FCE6F0` | `#A81F5D` |
| Viết | か | `#0B8C93` | `#DFF4F5` | `#06666B` |

Every "text on tint" colour is ≥4.5:1 on its tint and on white. The kana circle is decorative (`aria-hidden`) and repeats the skill name next to it; on Nghe it is filled `#C76A00` because white on `#E57A00` is only 2.95:1.

No gradients, no coloured side borders, no emoji or glyph icons.

## 3. Type

| Use | Font | Size |
|---|---|---|
| Headings, numbers, buttons | Baloo 2, 700/800 | display 38, title 26-30, section 19 |
| Body | Be Vietnam Pro, 400-700 | 15 body, 13 small |
| Japanese | Klee One 600 | 22 in sentences, 30-88 on cards |
| Hán Việt under kanji | Be Vietnam Pro 700, upper case | 10-12 in sentences, 12-19 on cards |

Furigana is hidden until the kanji is tapped. Hán Việt sits under its own kanji. In sentences each kanji gets a column at least as wide as its label plus 2px when a neighbouring kanji also has a label; widths come from the font's own advance widths (`kit/hvwidth.py`), so labels never run together ("HỌC SINH", not "HỌCSINH").

## 4. Shape and space

- Cards: white, border 12px (hero), 8px (medium), 5px (small), 4px (rows); radius 22 / 18 / 14 / 16. A solid circle with the skill's kana sits in the top right corner.
- Buttons: radius 28, at least 56px high (quiet buttons 48px). Every tap target is at least 48×48.
- Spacing steps: 4, 8, 12, 16, 20, 28. Screens are 390px wide; boards are at least 844px high and as tall as their tallest state.

## 5. The cat

Drawn in SVG with an ink outline (`kit/cat.py`). Eight poses: reach, peek, sleep, happy, headphones, brush, read, headband. It reaches for the next card on Hôm nay, peeks over cards, wears headphones on Nghe and a headband in Phòng thi.

Quiet zones: no cat on the exam question screen (S17), and no cat jokes at errors, permission requests or data-loss moments (restore dialog, missing voice).

## 6. Motion

- Signature: a card flips in 3D on its vertical axis when tapped (up to 700ms) and lands with a short settle. A correct answer makes the chosen card tilt and land. Finishing a part adds its card to the lesson's fan.
- Easing: exponential ease-out `cubic-bezier(.16,1,.3,1)`, 150-300ms for state changes.
- Classes: `.flip`, `.land`, `.deal`, `.tilt`, `.fly-left|right|up|down` (graded review cards fly off).
- Reduced motion: every animation and transition is off (`prefers-reduced-motion: reduce`); state changes are instant.
- S17 has no motion at all, whatever the system setting.

## 7. Components

Built by `design/karuta/kit/kit.py`, one helper each (examples in `kit/README.md`): card, word, kana, row, btn, icbtn, icon, choice (idle, selected, correct, wrong), segmented, switch, pips (eight mini cards for the eight lesson parts), topbar, nav (five tabs), dialog, cat, and `Ja.jp` for Japanese sentences with tappable furigana and optional Hán Việt.

## 8. Screens

| Id | File | Status |
|---|---|---|
| S01 Chuẩn bị | Artboard-m7k4 | draft |
| S02 Hôm nay | Main | approved |
| S03 Lộ trình | Path | draft |
| S04 Bài 1 | Lesson1 | approved |
| S05 Ngữ pháp | Grammar | draft |
| S06 Chi tiết từ | Detail | draft |
| S07 Viết | Write | draft |
| S08 Nói | Speak | draft |
| S09 Bài tập | Exercise | draft |
| S10 Ôn tập | Review | approved |
| S11 Hán Việt | HanViet | draft |
| S12 Cá nhân | Profile | draft |
| S13 Đọc | Reading | draft |
| S14 Nghe | Listening | draft |
| S15 Danh sách từ | WordList | draft |
| S16 Phòng thi | ExamRoom | draft |
| S17 Làm bài thi | ExamQuestion | draft |
| S18 Kết quả | ExamResult | draft |

Behaviour of each screen: `docs/use-case-model.md`. Each screen file lists its states in `STATES` (87 states in all); `python build.py` renders and checks every one.

## 9. Not verified yet

- All 87 states were rendered with Edge with a 4px Hán Việt gap; that broke Grammar, so the gap is now 2px and the 32 states of the six screens with these labels were rendered again without new problems. Still open: Listening "wrong" clipped 19px, ExamResult "added" clipped 6px, Path clipped 6px, the number 18 on Profile touches the kana circle.
- Interactions have only run in the local preview, not on the canvas: flip, grading, undo, motion, reduced motion. On Ôn tập, check that the next card's back is not visible.
- Number figures on the screens are sample data.
- The polish pass and the finish review (impeccable `reference/polish.md`, `reference/new-work.md` §7) are not done yet.
