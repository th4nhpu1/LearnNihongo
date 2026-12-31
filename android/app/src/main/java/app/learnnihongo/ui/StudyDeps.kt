package app.learnnihongo.ui

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.Settings
import app.learnnihongo.data.StudyRepository
import app.learnnihongo.device.Availability
import app.learnnihongo.device.SoundEffects
import app.learnnihongo.device.Speaker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** What the lesson screens need from [AppContainer], so that a test can build each piece itself. */
class StudyDeps(
    val content: ContentRepository,
    val study: StudyRepository,
    val settings: Flow<Settings>,
    val speaker: Speaker,
    val availability: Availability,
    val sfx: SoundEffects = SoundEffects.Silent,
) {
    suspend fun shape(content: Content, lessonId: String): LessonShape = LessonShape.of(
        hasKanji = content.lesson(lessonId)?.kanji?.isNotEmpty() == true,
        unavailable = availability.unavailable.first(),
    )
}

fun AppContainer.studyDeps() = StudyDeps(content, study, settings.settings, speaker, availability, sfx)
