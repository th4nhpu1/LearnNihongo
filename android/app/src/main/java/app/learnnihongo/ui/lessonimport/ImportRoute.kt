package app.learnnihongo.ui.lessonimport

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.learnnihongo.data.lessonpack.LessonImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ImportRoute(importer: LessonImporter, onClose: () -> Unit) {
    val context = LocalContext.current
    val model: ImportViewModel = viewModel(
        factory = viewModelFactory { initializer { ImportViewModel(importer, createSavedStateHandle()) } },
    )
    val ui by model.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                model.picked(withContext(Dispatchers.IO) { readLessonText { context.contentResolver.openInputStream(uri) } })
            }
        }
    }
    LaunchedEffect(ui.toCopy) {
        val prompt = ui.toCopy ?: return@LaunchedEffect
        context.getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("Yêu cầu soạn bài", prompt))
        model.promptCopied()
    }
    // Back from the preview keeps the text.
    BackHandler(ui.preview != null) { model.correct() }
    ImportScreen(
        ui,
        ImportActions(
            onClose = onClose,
            onText = model::edit,
            // Some file apps give a .txt no type of its own.
            onPickFile = {
                try {
                    picker.launch(arrayOf("text/*", "application/octet-stream"))
                } catch (_: ActivityNotFoundException) {
                    model.picked(null)
                }
            },
            onPreview = model::preview,
            onCorrect = model::correct,
            onInstall = model::install,
            onRemove = model::askRemove,
            onConfirmRemove = model::remove,
            onKeep = model::keep,
            onCopyPrompt = model::copyPrompt,
        ),
    )
}
