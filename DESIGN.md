---
name: LearnNihongo
description: "Karuta and the cat: a card-based Japanese study app for one Vietnamese learner"
colors:
  cta: "#C4311C"
  deep-green: "#12663F"
  ink: "#23304D"
  ink-2: "#3F4C6B"
  white: "#FFFFFF"
  ground-today: "#FFC93C"
  ground-path: "#9ADCF7"
  ground-exam: "#2E3A8C"
  ground-hanviet: "#FFA08A"
  ground-me: "#BDEBD3"
  vocab: "#1FA36B"
  vocab-tint: "#E2F6EC"
  vocab-text: "#12663F"
  grammar: "#2B6FE0"
  grammar-tint: "#E4EEFD"
  grammar-text: "#1B4FA8"
  kanji: "#E8452F"
  kanji-tint: "#FDE7E3"
  kanji-text: "#AE2D19"
  exercise: "#4B4FC4"
  exercise-tint: "#E8E9FA"
  exercise-text: "#3A3DA3"
  reading: "#8A4FD0"
  reading-tint: "#F1E8FC"
  reading-text: "#6A34AD"
  listening: "#E57A00"
  listening-kana: "#C76A00"
  listening-tint: "#FFEFD6"
  listening-text: "#8A4700"
  speaking: "#D93A7C"
  speaking-tint: "#FCE6F0"
  speaking-text: "#A81F5D"
  writing: "#0B8C93"
  writing-tint: "#DFF4F5"
  writing-text: "#06666B"
  correct: "#12663F"
  correct-ground: "#DDF4E8"
  wrong: "#AE2D19"
  wrong-ground: "#FDE7E3"
  warning: "#FFC93C"
  selected-ground: "#EEF1F8"
  disabled: "#D9DEE8"
  outline-idle: "#C3CADB"
  outline-strong: "#6B7690"
  mint-fold: "#C9F0DD"
  exam-panel: "#EEF0FB"
  path-edge: "#2D6F8E"
  cat-orange: "#F28C28"
typography:
  display:
    fontFamily: "Baloo 2, sans-serif"
    fontSize: "38px"
    fontWeight: 800
    lineHeight: 1.15
  headline:
    fontFamily: "Baloo 2, sans-serif"
    fontSize: "30px"
    fontWeight: 800
    lineHeight: 1.25
  title:
    fontFamily: "Baloo 2, sans-serif"
    fontSize: "19px"
    fontWeight: 700
    lineHeight: 1.3
  button:
    fontFamily: "Baloo 2, sans-serif"
    fontSize: "19px"
    fontWeight: 800
    lineHeight: 1.2
  body:
    fontFamily: "Be Vietnam Pro, sans-serif"
    fontSize: "15px"
    fontWeight: 500
    lineHeight: 1.45
  choice:
    fontFamily: "Be Vietnam Pro, sans-serif"
    fontSize: "16px"
    fontWeight: 600
    lineHeight: 1.4
  small:
    fontFamily: "Be Vietnam Pro, sans-serif"
    fontSize: "13px"
    fontWeight: 500
    lineHeight: 1.45
  nav:
    fontFamily: "Be Vietnam Pro, sans-serif"
    fontSize: "11.5px"
    fontWeight: 500
  hanviet:
    fontFamily: "Be Vietnam Pro, sans-serif"
    fontSize: "12px"
    fontWeight: 700
    lineHeight: 1.33
  hanviet-hero:
    fontFamily: "Baloo 2, sans-serif"
    fontSize: "19px"
    fontWeight: 800
    lineHeight: 1.4
    letterSpacing: "0.02em"
  japanese-sentence:
    fontFamily: "Klee One, serif"
    fontSize: "22px"
    fontWeight: 600
  japanese-hero:
    fontFamily: "Klee One, serif"
    fontSize: "88px"
    fontWeight: 600
    lineHeight: 1.2
  furigana:
    fontFamily: "Klee One, serif"
    fontSize: "12px"
    fontWeight: 600
    lineHeight: 1.17
rounded:
  small: "14px"
  row: "16px"
  medium: "18px"
  hero: "22px"
  pill: "28px"
spacing:
  xs: "4px"
  s: "8px"
  m: "12px"
  l: "16px"
  xl: "20px"
  xxl: "28px"
components:
  button-primary:
    backgroundColor: "{colors.cta}"
    textColor: "{colors.white}"
    typography: "{typography.button}"
    rounded: "{rounded.pill}"
    padding: "8px 22px"
    height: "56px"
  button-primary-exam:
    backgroundColor: "{colors.ground-exam}"
    textColor: "{colors.white}"
    typography: "{typography.button}"
    rounded: "{rounded.pill}"
  button-secondary:
    backgroundColor: "{colors.white}"
    textColor: "{colors.ink}"
    typography: "{typography.button}"
    rounded: "{rounded.pill}"
    height: "56px"
  button-disabled:
    backgroundColor: "{colors.disabled}"
    textColor: "{colors.ink-2}"
    rounded: "{rounded.pill}"
  icon-button:
    backgroundColor: "{colors.white}"
    textColor: "{colors.ink}"
    size: "48px"
  card-hero:
    backgroundColor: "{colors.white}"
    textColor: "{colors.ink}"
    rounded: "{rounded.hero}"
    padding: "20px 12px"
  card-medium:
    backgroundColor: "{colors.white}"
    textColor: "{colors.ink}"
    rounded: "{rounded.medium}"
    padding: "14px 10px"
  card-small:
    backgroundColor: "{colors.white}"
    textColor: "{colors.ink}"
    rounded: "{rounded.small}"
    padding: "10px 8px"
  choice-idle:
    backgroundColor: "{colors.white}"
    textColor: "{colors.ink}"
    typography: "{typography.choice}"
    rounded: "{rounded.medium}"
    padding: "8px 14px"
  choice-selected:
    backgroundColor: "{colors.selected-ground}"
    textColor: "{colors.ink}"
  choice-correct:
    backgroundColor: "{colors.correct-ground}"
    textColor: "{colors.ink}"
  choice-wrong:
    backgroundColor: "{colors.wrong-ground}"
    textColor: "{colors.ink}"
  notice-warning:
    backgroundColor: "{colors.warning}"
    textColor: "{colors.ink}"
    rounded: "{rounded.row}"
    padding: "12px 14px"
  nav-bar:
    backgroundColor: "{colors.white}"
    textColor: "{colors.ink}"
    typography: "{typography.nav}"
    height: "74px"
  dialog:
    backgroundColor: "{colors.white}"
    textColor: "{colors.ink}"
    rounded: "{rounded.hero}"
    padding: "22px 20px 16px"
---

# Design System: LearnNihongo

Written from the finished design canvas: 18 screens and 108 states in `design/karuta/`. The finish review's verdict is "ship" **as a design canvas**. No Android build exists. What the app must still decide is listed under Layout, "Open for Android".

Values are CSS px on a 390px wide board. When building in Compose, read them as dp, and as sp for text; that conversion has not been checked on a phone.

## Overview

**Creative North Star: "Karuta and the cat"**

Anything to remember is a karuta card that you flip and grab. Saturated flat grounds own the whole screen, and white cards with thick coloured borders lie on them. This is a deliberate refusal of the white list-of-rows study app.

A white cat with one dark ear patch and an orange flank belongs to the app. It reaches for the next card, sleeps when nothing is due and celebrates finished work. Personality comes from colour, picture and motion. The words stay concise and neutral, and follow `design/karuta/kit/COPY.md`.

The energy supports the task. A review shows one card and one row of grades, and the exam question screen drops the cat, the tilt and all motion.

**Key Characteristics:**
- One saturated ground per tab, and a light skill tint per practice screen.
- White cards with 12, 8 or 5px borders and a kana circle in the top right corner.
- Eight skill colours, each with its own kana and name.
- Hán Việt under its own kanji; furigana hidden until tapped.
- One 844px frame: content scrolls, the bar with the main action stays.
- No state is shown by colour alone.

## Colors

Bright, flat and full: the ground carries the mood, white cards carry the content, ink carries the text.

### Primary
- **Card Red** (`#C4311C`): the main action, white text (5.5:1). Also the record button and the current lesson's card on Lộ trình.
- **Deep Green** (`#12663F`): dark panels with white text ("Học tiếp" on Hôm nay, backup on Cá nhân, "đã học" confirmation), a switch that is on, and everything correct or done.

### Secondary: skills
The border names the skill. "Text" is the only skill colour used for words: at least 5.5:1 on its own tint and 6.5:1 on white.

| Skill | Kana | Border | Tint (ground) | Text |
|---|---|---|---|---|
| Từ vựng | ご | `#1FA36B` | `#E2F6EC` | `#12663F` |
| Ngữ pháp | ぶ | `#2B6FE0` | `#E4EEFD` | `#1B4FA8` |
| Kanji | じ | `#E8452F` | `#FDE7E3` | `#AE2D19` |
| Bài tập ngữ pháp | れ | `#4B4FC4` | `#E8E9FA` | `#3A3DA3` |
| Đọc | よ | `#8A4FD0` | `#F1E8FC` | `#6A34AD` |
| Nghe | き | `#E57A00` | `#FFEFD6` | `#8A4700` |
| Nói | は | `#D93A7C` | `#FCE6F0` | `#A81F5D` |
| Viết | か | `#0B8C93` | `#DFF4F5` | `#06666B` |

The kana circle is filled with the border colour and has a white kana. Nghe is the exception: its circle is `#C76A00`, because white on `#E57A00` is only 2.95:1. The circle is decorative to a screen reader; the skill's name says the same thing.

### Tertiary: grounds

| Where | Ground |
|---|---|
| Hôm nay (S02), Chuẩn bị (S01) | `#FFC93C` |
| Lộ trình (S03), Bài 1 (S04) | `#9ADCF7` |
| Phòng thi (S16), Kết quả (S18) | `#2E3A8C`, white text; cards stay ink on white |
| Hán Việt (S11) | `#FFA08A` |
| Cá nhân (S12) | `#BDEBD3` |
| Ngữ pháp (S05), Bài tập (S09), Đọc (S13), Nghe (S14), Nói (S08), Viết (S07) | That skill's tint |
| Ôn tập (S10), Chi tiết từ (S06) | Từ vựng tint |
| Danh sách từ (S15) | Kanji or Từ vựng tint, following the selected tab |
| Làm bài thi (S17) | White, with an indigo bar and an `#EEF0FB` question list |

### Neutral
- **Ink** (`#23304D`): text, icons, the outline of the cat, secondary buttons, selected segments.
- **Ink 2** (`#3F4C6B`): secondary text. At least 4.5:1 on white, all skill tints and the yellow, sky and mint grounds. It is 4.33:1 on the Hán Việt ground and unreadable on indigo, so use ink and white there.
- **Fold Mint** (`#C9F0DD`): the flap that hides a reading, the active tab's pill, the sound button on a review card.
- **Outline Grey** (`#C3CADB`): idle choice borders and dashed dividers. **Strong Outline** (`#6B7690`): the idle radio ring, the dotted line under tappable words, dashed "not yet" borders.
- **Path Blue** (`#2D6F8E`): the trail and unstarted lessons on Lộ trình.

### Named Rules
**The Skill Trio Rule.** A skill colour never works alone: border, kana and name appear together.

**The Word Beside Colour Rule.** Correct, wrong, missing and flagged always carry a word and an icon. Selected has at least a filled mark.

**The Flat Ground Rule.** Grounds are one flat colour. No gradients.

## Typography

**Display Font:** Baloo 2 (700, 800)
**Body Font:** Be Vietnam Pro (400 to 700)
**Japanese Font:** Klee One 600

**Character:** Round, heavy Baloo 2 matches the thick card borders. Be Vietnam Pro keeps Vietnamese diacritics clear at small sizes. Klee One looks handwritten, so printed kanji resemble what the learner writes.

### Hierarchy
- **Display** (800, 38, 1.1 to 1.15): Hôm nay, Phòng thi, Cá nhân, Chuẩn bị.
- **Headline** (800, 30, 1.25): the base size for a screen heading. Built screens use 32 to 34 on wide tab headings and 21 to 28 on practice screens.
- **Title** (700, 19, 1.3): section headings; 21 to 22 above a quiz, settings or results.
- **Button** (800, 19, 1.2): the main action. Compact buttons use 15 to 17.
- **Number** (Baloo 2 800, 26 to 68): scores, counts and minutes. Digits have equal width.
- **Body** (500, 15, 1.45); **Choice** (600, 16, 1.4); **Small** (500, 13, 1.45) for notes; 12 only for short captions, 11.5 for tab labels.
- **Japanese sentence** (Klee One 600): 21 to 22 in reading and dialogue, 28 when speaking, 30 in the exercise, 23 in the exam.
- **Japanese on cards** (Klee One 600): 30 small, 48 to 52 medium, 86 to 92 hero, 112 on the front of a review card.
- **Hán Việt**: always upper case. 11 or 12 in sentences (Be Vietnam Pro 700), 12 to 13 on small and medium cards, 19 on hero cards (Baloo 2 800).
- **Furigana** (Klee One 600, 12): `#1B4FA8`, on one line.

### Hán Việt and furigana placement
Each kanji is its own column with its Hán Việt centred underneath. The column is at least as wide as the label. When a neighbouring kanji in the word also has a label, add 2px. Measure the label in the real font (`TextMeasurer` in Compose; the canvas uses `kit/hvwidth.py`), so the labels read "HỌC SINH", never "HỌCSINH".

| Where | Kanji | Label size/line | Label top from column top | Column height |
|---|---|---|---|---|
| Ngữ pháp, Chi tiết từ | 22 | 12/16 | 44 | 62, with 5px each side of a kanji |
| Bài tập | 30 | 12/16 | 44 | 62, with 5px each side of a kanji |
| Nói | 28 | 12/16 | 53 | 72, with 3px each side of a kanji |
| Đọc | 22 | 11/14 | 44 | 48; the highlight of a selected word reaches 16 lower, behind its label |
| Nghe | 21 | 11/14 | 44 | 48 |

These offsets belong to the web font's metrics. In the app, keep the clearances and measure the offsets again.

- **Furigana** is centred above the word and hidden until the word is tapped; tapping again hides it. Its room is reserved, so showing it moves nothing. "Luôn hiện furigana" in Cá nhân turns it on everywhere except the exam.
- **Tappable words** have a 2px dotted underline in `#6B7690` and a touch area at least 48px wide and high.
- **Room around a paragraph:** 8px or more above the first line for furigana (16 under a heading), and 8px or more below the last line for Hán Việt (14 in the Nghe dialogue).
- **On a review card** the reading is a normal line above the kanji on the back, with Hán Việt under each kanji. The front shows neither.

### Named Rules
**The Own Kanji Rule.** A Hán Việt label sits under its own kanji and never drifts to a neighbour.

**The 2px Rule.** Labels stay at least 2px from other labels, other text and card borders. Keep more where there is room.

## Layout

Every board is 390 by 844. A practice screen has a pinned top bar, scrolling content and a pinned bar with the main action. A tab screen has scrolling content above the pinned tab bar.

- **Margins:** 20px at the sides; content padding 16 top and 20 bottom, 16 between blocks. Practice screens tighten to 8 to 14.
- **Steps:** 4, 8, 12, 16, 20, 28. Card grids use two or three columns with 8 to 12px gaps.
- **Pinned action bar:** padding 12, 20, 20; 8px between buttons; the ground's own colour and a soft shadow on its top edge. The last content must be able to scroll fully above it.
- **Pinned action bar on 13 screens:** S01, S04 to S09, S11, S13 to S15, S17, S18. Viết holds its three tools there while writing; Nói shows "Tiếp tục" as a secondary button until there is a result.
- **No scrolling:** Hôm nay and Ôn tập fit the frame; their actions sit at fixed places.
- **Action inside the scrolling content:** Lộ trình (the current lesson's card), Phòng thi (inside "Đề 1") and Cá nhân.
- **Touch:** every target is at least 48 by 48. The main action is 56 high.
- **Nothing jumps:** the exercise reserves room for its answer panel, so checking does not move the choices.

### Open for Android
None of this is designed or built. Decide it before or during the first Kotlin screen, and do not read the canvas as an answer.

- **Status bar and gesture bar insets.** Boards start at the very top and end at the very bottom, with no system bars drawn. Decide how the ground runs behind them and add the bottom inset to the action bar and the tab bar.
- **Bundled fonts.** The canvas loads Baloo 2, Be Vietnam Pro and Klee One from Google Fonts. The app works offline, so it needs its own copies: check licences, weights and size, then measure the Hán Việt offsets again.
- **One rule for progress pips.** The canvas has several (see Components). Choose what one pip counts, which colour it takes and how it rounds.
- **Dark theme.** Only the light design exists. Phòng thi is a dark ground, not a dark theme.
- **Large system font.** All boards use the default size. Fixed heights (Hôm nay, the Lộ trình trail, review card, exercise choices, tab bar) need a layout that grows.

### Named Rules
**The Pinned Action Rule.** In a lesson, practice or exam screen the next step is always visible at the bottom, whatever the scroll position.

**The One Primary Rule.** One filled main action per screen state. An open dialog has its own, over the dimmed screen.

## Elevation & Depth

Cards look like cards on a table: a thick border and one soft shadow close underneath. Grounds, tinted panels and choices are flat. Depth in a pile comes from white cards behind, rotated 2 to 3 degrees on Ôn tập and Phòng thi, and up to 17 degrees in the fan on Hôm nay.

### Shadow Vocabulary
- **Card** (`box-shadow: 0 8px 18px -8px rgba(35,48,77,.45)`): every karuta card and large white panel.
- **Icon button** (`box-shadow: 0 4px 10px -6px rgba(35,48,77,.5)`): round white buttons on a ground. Tinted ones inside a card have none.
- **Pinned edge** (`box-shadow: 0 -10px 14px -10px rgba(35,48,77,.45)`): the top edge of the action bar or tab bar; `rgba(8,12,32,.8)` on indigo. When both are present only the upper one has it.
- **Scrim** (`rgba(21,28,48,.62)`): behind a dialog.

### Named Rules
**The Soft Shadow Rule.** Shadows are blurred and tucked under the card. No hard offset shadows.

## Shapes

Large radii and thick, even borders. A border goes all the way round; never colour one side only.

| Card | Border | Radius | Kana circle |
|---|---|---|---|
| Hero | 12 | 22 | 54 |
| Medium | 8 | 18 | 40 |
| Small | 5 | 14 | 30 |

Screens adjust the circle between 28 and 54 to fit the content, and use a 10px border on wide cards (Đọc, Phòng thi, Kết quả). The circle sits 8px from the inner top right corner, and no text runs under it.

- Buttons are pills (radius 28), notices 16, tinted boxes inside cards 12 to 14.
- **Solid border:** something real. **Dashed border:** an empty place, something not available yet, or the line that contains the answer.
- Icons: 24 grid, 2px stroke, round ends, drawn as SVG paths. No emoji and no font glyphs as icons.

## Components

### Buttons
Heavy, round and easy to hit.
- **Primary:** Card Red, white text, at least 56 high, padding 8 by 22. On S17 it is indigo `#2E3A8C`.
- **Secondary:** white, 3px ink border, ink text.
- **Quiet:** no fill, underlined, 16px, at least 48 high.
- **Pressed:** scales to 0.97; round buttons to 0.95; small sound buttons to 0.9.
- **Disabled:** ground `#D9DEE8`, text `#3F4C6B`, no scaling. On S17: white with a `#C3CADB` border.
- **Focus:** 3px ink outline, 3px away; yellow on dark grounds, white in the exam bar.

### Cards
- **Karuta card:** white, skill border, kana circle, word with Hán Việt. Sizes are in Shapes.
- **Fold:** a mint flap with a curved top edge covers the bottom of a hidden card and invites the flip.
- **Lesson part cards (S04):** done is a medium card with a check and "Đã xong"; next is a full-width hero card with the reading cat; not started is a small card with "Chưa học".
- **Rule card (S05):** the one card filled with its skill colour, with white text and white slots for A and B.
- **Grade buttons (S10):** Quên `#E8452F`, Khó `#E57A00`, Được `#1FA36B`, Dễ `#2B6FE0`; 4px border, 76 high, each with its next interval. These colours mean a grade here, not a skill.

### Choices and answer states
Used in Đọc, Nghe and the exam: at least 52 high, 3px border, radius 18.

| State | Border | Ground | Mark | Word |
|---|---|---|---|---|
| Idle | `#C3CADB` | white | empty ring `#6B7690` | none |
| Selected | `#23304D` | `#EEF1F8` | ink disc with dot | "Đã chọn" on S09 and S17 |
| Correct | `#12663F` | `#DDF4E8` | green disc, check | "Đáp án đúng" or "Bạn chọn" |
| Wrong | `#AE2D19` | `#FDE7E3` | red disc, cross | "Bạn chọn" |

After checking, a panel says "Đúng" or "Chưa đúng" with an icon and one reason. In the exercise, the choices are standing cards 172 high and the chosen one lands in the blank; the unused ones fade to a grey border. S17 shows only idle and selected, never right or wrong.

### Warnings and missing features
- **Notice:** yellow `#FFC93C`, ink text, triangle icon, radius 16. For limits, missing voice and estimates.
- **On a yellow ground or white card:** a yellow disc with a 3px ink ring and the triangle.
- **Missing or failed:** the sentence says what still works and offers "Mở cài đặt". A missing voice locks Nghe only.
- **Not available yet:** dashed `#6B7690` border, no fill, `#3F4C6B` text.

### Navigation
- **Tab bar:** white, 74 high, five tabs with a 23px icon and an 11.5px label. The active tab has a mint pill (56 by 30) and a bold label.
- **Top bar:** 48px round close or back button on the left, pips in the middle, count on the right.
- **Exam bar:** indigo, with close, section name and a 28px clock.

### Progress pips
Small upright cards, 2px ink border, radius 4 to 5, filled when done. They are 22 by 28 in the top bar, 16 by 22 by default. **The rule is open.** The canvas counts lesson parts (S04, S05, S15), questions (S09), sentences (S08, five pips), strokes (S07, three pips) and a share of 18 cards (S10, rounded down to eight pips); its colours also differ. Hôm nay uses flat yellow bars instead. Always show the figure next to them.

### Segmented control and switch
- **Segmented:** white pill track with 4px padding; the selected part is ink with white text, at least 48 high. On S15 it takes the skill's text colour.
- **Switch:** 56 by 34, 3px border; off is white with an ink 2 knob, on is Deep Green with a white knob.

### Dialog
White, radius 22, inside 24px margins over the scrim. Title, one or two sentences, then stacked full-width actions with the primary first. Focus starts on the safe action: "Làm tiếp" when leaving the exam, "Hủy" when restoring a backup. No cat.

### The cat
Drawn in `kit/cat.py`: ink outline 3.5, white coat, dark left ear patch, orange flank and tail. Export it as vector drawables and keep the poses.

| Pose | Where |
|---|---|
| reach | Hôm nay with cards due; Lộ trình, beside the current lesson |
| sleep | Hôm nay with nothing due; Cá nhân without progress |
| peek | Over a card edge on Chuẩn bị, Ngữ pháp, Cá nhân |
| read | The next part on Bài 1; Hán Việt with all rules closed |
| headphones | Nghe, before the answer is checked |
| brush | Viết, while writing |
| happy | Review finished, correct exercise, part learned, character written, exam passed |
| headband | Phòng thi |

It is at least 44 wide, covers no text and blocks no touch. It repeats what the text says, so small ones are hidden from screen readers.

**Where it must not appear:** the exam question screen (S17); inside any dialog, warning, permission request or missing-feature message; next to a wrong answer. A cat already in a screen's header may stay when a notice appears below it. A failed exam result is not drawn; do not reuse the happy cat for it.

### Motion

Main easing: `cubic-bezier(.16,1,.3,1)`.

| Motion | Value |
|---|---|
| Card flip | 700ms on the vertical axis, perspective 1200px. Faces swap at 200ms; the card lifts 6px late in the turn, then settles |
| Land (correct choice, panel, dialog) | 300ms from 8px above and -3 degrees |
| Deal (next review card, exercise panel) | 300ms from 16px below, scale 0.95, opacity 0.4 |
| Graded card leaves | 260ms, ease-in: Quên left, Khó down, Được up, Dễ right |
| Correct particle lands in the blank | 550ms from 90px below, comes to rest at -6 degrees |
| Selection, arrow | 200 to 250ms |
| Press | 150ms |
| Words marked as learned | 450ms hop, 40ms between cards |
| Stroke order | 600 to 950ms per stroke, ease-in-out |
| Sound bars | 500 to 700ms loop, only while playing or recording |
| Hôm nay | the cat reaches and the top card tilts once, 1.6s after a 300ms delay |

**Reduced motion:** every animation and transition is off and every change is instant, including the flip, the graded card and automatic scrolling. Nothing is lost: sound and recording also have words ("Đang phát", "Đang ghi"). In the app, follow Android's "Remove animations" setting.

**The Quiet Exam Rule.** S17 has no cat, tilt or motion whatever the system setting, and no furigana, Hán Việt, translation, hint or feedback.

## Do's and Don'ts

### Do:
- **Do** give each tab its own ground and each practice screen its skill's tint.
- **Do** show border colour, kana and name together whenever a card stands for a skill.
- **Do** use the skill's text colour for words; the border colour is too light for small text.
- **Do** keep the next step pinned at the bottom of lesson, practice and exam screens.
- **Do** reserve room for furigana, Hán Việt and answer panels before they appear.
- **Do** put "ước tính" next to every exam result.
- **Do** say what still works when a voice or recognition pack is missing.

### Don't:
- **Don't** build plain white screens of list rows; S17 is the only white ground.
- **Don't** use gradients, borders on one side only, hard offset shadows, emoji or font glyphs as icons.
- **Don't** put a small label above a heading.
- **Don't** show meaning by colour alone.
- **Don't** place the cat in S17, in dialogs, in warnings or beside a wrong answer.
- **Don't** let text run under the kana circle or Hán Việt labels touch.
- **Don't** use ink 2 on the Hán Việt ground or on indigo.
- **Don't** copy the canvas's missing system bars or its different pip rules into the app.
