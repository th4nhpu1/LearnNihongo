---
version: 1
slug: "app-screens"
primary_target: "app-screens"
related_targets: []
---

# App screens (S01-S18)

Mode: Operate. Learner: one Vietnamese speaker, short reviews during the day and longer lesson sittings. Behaviour: docs/use-case-model.md. The user picked this direction on 2026-12-29 from four sketches; .impeccable/mocks/decision/karuta.html is the composition they chose.

## Direction contract

THESIS: Anything to remember is a karuta card you flip and grab. Refuses the white list-of-rows study app.

OWN-WORLD: Saturated flat grounds that own the whole screen. White cards with thick coloured borders (10-12px on hero cards, 4-6px on small ones), large radius, and a solid circle carrying one kana in the top right corner. Border colour names the skill, always with its kana and label:
Từ vựng ご green #1FA36B; Ngữ pháp ぶ blue #2B6FE0; Kanji じ red #E8452F; Bài tập ngữ pháp れ indigo #4B4FC4; Đọc よ purple #8A4FD0; Nghe き orange #E57A00; Nói は pink #D93A7C; Viết か teal #0B8C93.
Ink #23304D. Primary button #C4311C with white text. Dark panel green #12663F. Tab grounds: Hôm nay yellow #FFC93C; Lộ trình sky #9ADCF7; Phòng thi indigo #2E3A8C (white text); Hán Việt coral #FFA08A; Cá nhân mint #BDEBD3. A focused practice screen uses a light tint of its skill colour as ground.
Type: Baloo 2 for headings, numbers and buttons; Be Vietnam Pro for body; Klee One 600 for Japanese.
Character: the white cat with one dark ear patch and an orange flank, drawn in SVG, ink outline.

STORY: The learner opens the app, sees which card is next, grabs it, and sees the pile change.

FIRST VIEWPORT: "Hôm nay" and the due count top left on yellow; fanned pile of three large cards filling the middle, 学生 on top, reading hidden behind a fold; the cat bottom right reaching for the top card; full-width "Ôn 18 thẻ" below; green lesson panel with "Học tiếp"; five-tab navigation on white.

SIGNATURE INTERACTION: a card flips in 3D on its vertical axis when tapped, and lands with a short settle. A correct answer makes the chosen card tilt and land. Finishing a part does not add a card to a fan: that was not built, and the user approved Lesson1 without it. Motion: exponential ease-out, 150-300ms for state, up to 700ms for the flip; still under reduced motion.

QUIET ZONES: S17 (exam question) has no cat, no card tilt and no motion. Error, permission and data-loss moments have no cat jokes.

VOICE: concise and neutral. Personality comes from picture and motion only.

FORM: Karuta deck, first on the ordered list; user pick over the assigned direction. seed:6004470c53030b65

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
