package app.learnnihongo.ui.profile

import android.Manifest
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.learnnihongo.data.AppContainer
import app.learnnihongo.device.DeviceAvailability
import app.learnnihongo.ui.Routes
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.TabItem
import app.learnnihongo.ui.exam.ExamRoutes
import app.learnnihongo.ui.exam.ExamTabs
import app.learnnihongo.ui.theme.Palette
import kotlinx.coroutines.flow.first

object ProfileRoutes {
    /** S12, the "Cá nhân" tab. */
    const val PROFILE = "profile"
}

/** The tabs as S12 shows them until MainTabs has them all. */
val ProfileTabs = ExamTabs + TabItem("Cá nhân", AppIcon.USER)

/**
 * S12. Needs the routes of [Routes] and S18 of the exam room in the same graph. [onTab] is called with the
 * index in [tabs] of another tab.
 */
fun NavGraphBuilder.profileScreens(
    container: AppContainer,
    nav: NavHostController,
    onTab: (Int) -> Unit,
    tabs: List<TabItem> = ProfileTabs,
    selectedTab: Int = tabs.lastIndex,
) {
    composable(ProfileRoutes.PROFILE) {
        ProfileRoute(container, nav, tabs, selectedTab) { if (it != selectedTab) onTab(it) }
    }
}

fun phoneStatus(context: Context) = PhoneStatus(
    microphone = DeviceAvailability.microphoneGranted(context),
    notifications = notificationsAllowed(context),
)

private fun notificationsAllowed(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
        context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // A phone without that settings page.
    }
}

@Composable
private fun ProfileRoute(
    container: AppContainer,
    nav: NavHostController,
    tabs: List<TabItem>,
    selectedTab: Int,
    onTab: (Int) -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext
    val model: ProfileViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    container.content, container.backup, container.settings, container.exams, container.speaker,
                    container.newRecognizer(), container.calendar, container.study.today,
                    phoneStatus = { phoneStatus(app) },
                    examRunning = { container.examStore.session.first() != null },
                )
            }
        },
    )
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.resumed() }
    DisposableEffect(model) { onDispose { model.leave() } }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        model.export(it)
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { model.pick(it) }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) model.setReminder(true) else model.reminderRefused()
    }

    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Palette.GroundMe) { ui ->
        ProfileScreen(
            ui,
            ProfileActions(
                onTab = onTab,
                onReview = { nav.navigate(Routes.review(ui.lessonId)) },
                onFirstLesson = { nav.navigate(Routes.lesson(ui.lessonId)) },
                onExam = { nav.navigate(ExamRoutes.result(it)) },
                onAllHistory = model::showAllHistory,
                onReminder = { on ->
                    val permission = Manifest.permission.POST_NOTIFICATIONS
                    when {
                        !on -> model.setReminder(false)
                        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED ->
                            model.setReminder(true)
                        else -> notify.launch(permission)
                    }
                },
                onTime = {
                    val minutes = ui.settings.reminderMinutes
                    TimePickerDialog(
                        context, { _, hour, minute -> model.setReminderTime(hour, minute) },
                        minutes / 60, minutes % 60, true,
                    ).show()
                },
                onFurigana = model::setFurigana,
                onSpeed = model::setSpeed,
                onCards = model::stepCards,
                onSetup = { nav.navigate(Routes.setup(ui.lessonId)) },
                onNotificationSettings = {
                    context.open(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                },
                onSystemSettings = {
                    context.open(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
                onExport = { export.launch(model.fileName()) },
                // Some file providers do not call a .json file by that type.
                onRestore = { restore.launch(arrayOf("*/*")) },
                onConfirmRestore = model::confirmRestore,
                onUndo = model::askUndo,
                onConfirmUndo = model::confirmUndo,
                onDismiss = model::dismiss,
            ),
            tabs,
            selectedTab,
        )
    }
}
