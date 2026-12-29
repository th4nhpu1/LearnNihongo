package app.learnnihongo.ui

import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.ui.theme.Skill

/** A lesson part and a skill are the same eight things, in the same order. */
val LessonPart.skill: Skill
    get() = Skill.entries[ordinal]
