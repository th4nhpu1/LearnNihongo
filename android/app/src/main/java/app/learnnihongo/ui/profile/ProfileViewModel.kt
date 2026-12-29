package app.learnnihongo.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.ExamCatalog
import app.learnnihongo.data.Settings
import app.learnnihongo.data.SettingsStore
import app.learnnihongo.data.backup.BackupData
import app.learnnihongo.data.backup.BackupDocument
import app.learnnihongo.data.backup.BackupStore
import app.learnnihongo.data.backup.ReadResult
import app.learnnihongo.data.currentLesson
import app.learnnihongo.device.Recognizer
import app.learnnihongo.device.Speaker
import app.learnnihongo.device.Speed
import app.learnnihongo.ui.UiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** S12 (UC12 to UC15). */
class ProfileViewModel(
    private val content: ContentRepository,
    private val backup: BackupStore,
    private val settings: SettingsStore,
    private val exams: ExamCatalog,
    private val speaker: Speaker,
    private val recognizer: Recognizer,
    private val calendar: StudyCalendar,
    today: Flow<LocalDate>,
    private val phoneStatus: () -> PhoneStatus,
    /** A restore discards a running exam; the question says so. */
    private val examRunning: suspend () -> Boolean,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : ViewModel() {
    private data class Local(
        val phone: PhoneStatus,
        val reminderRefused: Boolean = false,
        val notice: Notice? = null,
        val dialog: ProfileDialog? = null,
        val busy: Boolean = false,
        val allHistory: Boolean = false,
    )

    private val local = MutableStateFlow(Local(phoneStatus()))

    /** The file that was read, while its dialog is open. */
    private var pending: BackupDocument? = null

    private data class Saved(val data: BackupData, val settings: Settings, val today: LocalDate, val undo: Long?)

    private data class Device(
        val voice: app.learnnihongo.device.VoiceState,
        val recognition: app.learnnihongo.device.RecognizerStatus,
    )

    val state: StateFlow<UiState<ProfileUi>> =
        combine(
            flow { emit(content.content() to exams.exams().map { it.id }.toSet()) },
            combine(backup.data, settings.settings, today, backup.canUndo, ::Saved),
            combine(speaker.voice, recognizer.status, ::Device),
            local,
        ) { (loaded, examIds), saved, device, local ->
            loaded.fold(
                onSuccess = { UiState.Ready(ui(it, examIds, saved, device, local)) },
                onFailure = { UiState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private fun ui(content: Content, examIds: Set<String>, saved: Saved, device: Device, local: Local): ProfileUi {
        val last = saved.settings.lastBackup
        val lessons = saved.data.lessons.associate {
            it.lessonId to app.learnnihongo.core.lesson.LessonProgress(completed = it.completed)
        }
        return ProfileUi(
            progress = progressUi(content, saved.data, examIds, saved.today, zone()),
            settings = saved.settings,
            lessonId = currentLesson(content.lessons, lessons).lesson.id,
            lastBackup = last?.let(::dayText),
            backupOld = backupOld(last, saved.today),
            undoDate = saved.undo?.let(::timeDay),
            voice = device.voice,
            recognition = device.recognition,
            phone = local.phone,
            reminderRefused = local.reminderRefused && !local.phone.notifications,
            notice = local.notice,
            dialog = local.dialog,
            busy = local.busy,
            allHistory = local.allHistory,
        )
    }

    private fun timeDay(millis: Long) =
        Instant.ofEpochMilli(millis).atZone(zone()).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

    /** On entering and on coming back, for example from the system's settings. */
    fun resumed() {
        speaker.refresh()
        recognizer.check()
        local.update { it.copy(phone = phoneStatus()) }
    }

    fun leave() = recognizer.release()

    override fun onCleared() = recognizer.release()

    // Settings (UC14): each takes effect as soon as it is written.

    fun setFurigana(on: Boolean) = change { settings.setAlwaysShowFurigana(on) }

    fun setSpeed(speed: Speed) = change { settings.setSpeechSpeed(speed) }

    fun stepCards(by: Int) = change { settings.addCardsPerSession(by * Settings.CARDS_STEP) }

    fun setReminderTime(hour: Int, minute: Int) = change { settings.setReminderMinutes(hour * 60 + minute) }

    /** Call once the notification permission is known. */
    fun setReminder(on: Boolean) {
        local.update { it.copy(reminderRefused = false, phone = phoneStatus()) }
        change { settings.setReminderOn(on) }
    }

    /** The permission was refused: the reminder stays off and the screen says why (UC15). */
    fun reminderRefused() {
        local.update { it.copy(reminderRefused = true, phone = phoneStatus()) }
        change { settings.setReminderOn(false) }
    }

    private fun change(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    fun showAllHistory() = local.update { it.copy(allHistory = true) }

    // Backup (UC13)

    /** The name the picker suggests. */
    fun fileName(): String = "LearnNihongo-sao-luu-${calendar.today()}.json"

    /** [target] is null when the picker was cancelled. */
    fun export(target: Uri?) {
        if (target == null) return
        work { if (backup.export(target)) Notice.EXPORTED else Notice.EXPORT_FAILED }
    }

    /** Reads the picked file and asks before anything is replaced. */
    fun pick(source: Uri?) {
        if (source == null) return
        work {
            when (val result = backup.read(source)) {
                is ReadResult.Rejected -> result.reason.notice
                is ReadResult.Ready -> {
                    val document = result.document
                    pending = document
                    val dialog = ProfileDialog.Restore(
                        timeDay(document.createdAt),
                        document.data.summary(zone()),
                        backup.snapshot().summary(zone()),
                        examRunning(),
                    )
                    local.update { it.copy(dialog = dialog) }
                    null
                }
            }
        }
    }

    fun dismiss() {
        pending = null
        local.update { it.copy(dialog = null) }
    }

    fun confirmRestore() {
        val document = pending ?: return
        dismiss()
        work { if (backup.restore(document)) Notice.RESTORED else Notice.RESTORE_FAILED }
    }

    fun askUndo() {
        val date = (state.value as? UiState.Ready)?.data?.undoDate ?: return
        local.update { it.copy(dialog = ProfileDialog.Undo(date)) }
    }

    fun confirmUndo() {
        dismiss()
        work { if (backup.undo()) Notice.UNDONE else Notice.UNDO_FAILED }
    }

    /** One file operation at a time. */
    private fun work(block: suspend () -> Notice?) {
        if (local.value.busy) return
        local.update { it.copy(busy = true, notice = null) }
        viewModelScope.launch {
            var notice: Notice? = null
            try {
                notice = block()
            } finally {
                local.update { it.copy(busy = false, notice = notice) }
            }
        }
    }
}
