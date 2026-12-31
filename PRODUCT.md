# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Kotlin and Jetpack Compose, Android 13+, phone. The app is in `android/`; it runs on an emulator and has not been tried on a phone yet. The design canvas: https://claude.ai/artifact/K6aLqfZCMCJJrxZDNG4bNX

## Users

One Vietnamese-speaking learner, for personal use. They know hiragana, katakana and a few kanji. They study in two situations: a few spare minutes during the day (mostly reviews) and longer sittings (new lesson parts).

## Product Purpose

Teach Japanese through one merged N5 path, roughly Genki I and Minna no Nihongo Shokyuu I, covering grammar, reading, listening, speaking and writing. Success is that the learner keeps coming back, remembers what they studied, and can test themselves at N5 and N4 level.

## Positioning

It uses what a Vietnamese speaker already knows: Hán Việt readings sit under kanji, sound patterns help guess on'yomi, and false friends are flagged.

## Operating Context

- Works offline, free, with no account. Progress stays on the phone.
- Voice and speech recognition come from the phone and may be missing.
- Behaviour is specified in `docs/use-case-model.md` (approved by the user on 2026-12-29).

## Capabilities and Constraints

- Lesson parts, in order: Từ vựng, Ngữ pháp, Kanji, Bài tập ngữ pháp, Đọc, Nghe, Nói, Viết.
- Daily spaced repetition that grades itself: words by four choices in both directions, kanji by writing from memory.
- Exam room (Phòng thi) for N5 and N4. Lessons stop at N5. Results are estimates, always labelled "ước tính".
- Speaking feedback covers recognized words only, never pitch accent.
- During an exam there is no furigana, Hán Việt, translation, hint or feedback.
- Furigana is hidden until tapped.
- All content is original, never copied from the textbooks or past JLPT papers.

## Brand Commitments

- Interface language: Vietnamese. Voice: concise and neutral ("Gọn, trung tính"), chosen by the user. Personality comes from visuals and motion, not from jokes or chatty copy.
- The user found the first design too serious and asked for brighter colour, motion, and illustration with a character that belongs to the app.
- Name: LearnNihongo is a working name; no final name or logo exists.

## Evidence on Hand

No real usage data, scores or testimonials. All figures on the design canvas are sample data. Section times and pass marks in the use case model come from jlpt.jp.

## Product Principles

1. The next useful thing to study is always one tap away.
2. Use Hán Việt wherever it truly helps, and say so where it misleads.
3. Be honest about limits: estimates, missing voice features, content not covered.
4. Missing a day or a feature never blocks or punishes the learner.
5. Energy supports the task and never slows down a review.

## Accessibility & Inclusion

Meaning never depends on colour alone. Motion respects the system's reduced-motion setting. No other specific need has been established.
