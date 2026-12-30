package app.learnnihongo.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.backup.BackupDocument
import app.learnnihongo.data.backup.BackupStore
import app.learnnihongo.data.backup.ReadResult
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.ButtonKind
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The two steps of a restore (UC13), for S12 and S01. */
class Restorer(
    private val backup: BackupStore,
    /** A restore discards a running exam; the question says so. */
    private val examRunning: suspend () -> Boolean,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    /** The file that was read, while its dialog is open. */
    private var pending: BackupDocument? = null

    /** Reads and checks the file: a notice says why it is refused, otherwise the question to ask. */
    suspend fun pick(source: Uri): Pair<Notice?, ProfileDialog.Restore?> =
        when (val result = backup.read(source)) {
            is ReadResult.Rejected -> result.reason.notice to null
            is ReadResult.Ready -> {
                val document = result.document
                pending = document
                null to ProfileDialog.Restore(
                    Instant.ofEpochMilli(document.createdAt).atZone(zone())
                        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    document.data.summary(zone()),
                    backup.snapshot().summary(zone()),
                    examRunning(),
                )
            }
        }

    /** The replacement the learner agreed to, or null when there is nothing to restore. */
    fun confirm(): (suspend () -> Notice)? {
        val document = pending ?: return null
        pending = null
        return { if (backup.restore(document)) Notice.RESTORED else Notice.RESTORE_FAILED }
    }

    fun forget() {
        pending = null
    }
}

data class RestoreUi(val busy: Boolean = false, val notice: Notice? = null, val dialog: ProfileDialog.Restore? = null)

class RestoreViewModel(private val restorer: Restorer) : ViewModel() {
    private val ui = MutableStateFlow(RestoreUi())
    val state: StateFlow<RestoreUi> = ui

    /** [source] is null when the picker was cancelled. */
    fun pick(source: Uri?) {
        if (source == null || ui.value.busy) return
        ui.update { RestoreUi(busy = true) }
        viewModelScope.launch {
            val (notice, dialog) = restorer.pick(source)
            ui.update { RestoreUi(notice = notice, dialog = dialog) }
        }
    }

    fun dismiss() {
        restorer.forget()
        ui.update { it.copy(dialog = null) }
    }

    fun confirm() {
        val restore = restorer.confirm() ?: return
        ui.update { RestoreUi(busy = true) }
        viewModelScope.launch {
            val notice = restore()
            ui.update { RestoreUi(notice = notice) }
        }
    }
}

/** S01: "Khôi phục từ bản sao lưu", with the same question and messages as S12. */
@Composable
fun RestoreFromBackup(container: AppContainer) {
    val model: RestoreViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                RestoreViewModel(Restorer(container.backup, { container.examStore.session.first() != null }))
            }
        },
    )
    // Some file providers do not call a .json file by that type.
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { model.pick(it) }
    val ui by model.state.collectAsStateWithLifecycle()
    ui.notice?.let { Message(it) }
    AppButton(
        "Khôi phục từ bản sao lưu",
        { open.launch(arrayOf("*/*")) },
        Modifier.fillMaxWidth(),
        kind = ButtonKind.QUIET,
        enabled = !ui.busy,
    )
    ui.dialog?.let { RestoreDialog(it, model::confirm, model::dismiss) }
}
