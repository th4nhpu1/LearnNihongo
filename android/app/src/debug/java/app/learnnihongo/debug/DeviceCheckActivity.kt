package app.learnnihongo.debug

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

private const val SAMPLE = "はじめまして。私は学生です。よろしくお願いします。"
private const val LANG = "ja-JP"

/** Debug only. Shows what this phone can do offline: Japanese voices and on-device recognition. */
class DeviceCheckActivity : ComponentActivity() {
    private lateinit var check: DeviceCheck

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        check = DeviceCheck(this)
        check.refresh()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF23304D))) { Page(check) }
        }
    }

    override fun onDestroy() {
        check.close()
        super.onDestroy()
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun Page(check: DeviceCheck) {
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) check.listenOnce() else check.log("Quyền micro bị từ chối")
        }
        Column(
            Modifier
                .fillMaxSize()
                .background(Color.White)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Kiểm tra máy", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(onClick = ::copy, modifier = Modifier.fillMaxWidth()) { Text("Sao chép kết quả") }
            OutlinedButton(onClick = check::refresh, modifier = Modifier.fillMaxWidth()) { Text("Kiểm tra lại") }

            Section("Máy", check.device)
            Section("Giọng đọc (TTS)", check.ttsSummary)
            check.engines.forEach { engine ->
                Section(engine.label, engine.report)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { check.speak(engine, 1.0f) }) { Text("Đọc mẫu") }
                    OutlinedButton(onClick = { check.speak(engine, 0.6f) }) { Text("Đọc chậm") }
                    OutlinedButton(onClick = { check.installVoices(engine) }) { Text("Cài giọng đọc") }
                }
            }
            HorizontalDivider()
            Section("Nhận dạng giọng nói", check.recognition)
            Section("Hỗ trợ ja-JP trên máy", check.support)
            Button(onClick = check::downloadModel, modifier = Modifier.fillMaxWidth()) {
                Text("Tải gói nhận dạng tiếng Nhật")
            }
            Button(
                onClick = {
                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        check.listenOnce()
                    } else {
                        permission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Nghe thử một câu (trên máy)") }
            Text("Câu mẫu: $SAMPLE")
            Section("Nhật ký", check.events.joinToString("\n").ifEmpty { "(chưa có)" })
        }
    }

    @Composable
    private fun Section(title: String, body: String) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        SelectionContainer { Text(body, style = MaterialTheme.typography.bodyMedium) }
    }

    private fun copy() {
        val result = runCatching {
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText("Kiểm tra máy", check.report()))
        }
        result.exceptionOrNull()?.let { check.log("Không sao chép được: $it") }
    }
}

private class Engine(val name: String, val label: String) {
    var report by mutableStateOf("Đang khởi động…")
    var tts: TextToSpeech? = null
    var voice: Voice? = null
    var ready = false
}

private class DeviceCheck(private val activity: ComponentActivity) {
    var device by mutableStateOf("")
    var ttsSummary by mutableStateOf("Đang kiểm tra…")
    val engines = mutableStateListOf<Engine>()
    var recognition by mutableStateOf("")
    var support by mutableStateOf("Đang kiểm tra…")
    val events = mutableStateListOf<String>()

    private val context: Context = activity
    private var supportRecognizer: SpeechRecognizer? = null
    private var listener: SpeechRecognizer? = null
    private var probe: TextToSpeech? = null

    fun log(message: String) {
        events.add("${SystemClock.elapsedRealtime() / 1000 % 100000}s  $message")
    }

    fun report(): String = buildString {
        appendLine("== Máy ==").appendLine(device)
        appendLine("== TTS ==").appendLine(ttsSummary)
        engines.forEach { appendLine("-- ${it.label} --").appendLine(it.report) }
        appendLine("== Nhận dạng ==").appendLine(recognition)
        appendLine("== Hỗ trợ ja-JP trên máy ==").appendLine(support)
        appendLine("== Nhật ký ==")
        events.forEach { appendLine(it) }
    }

    fun refresh() {
        close()
        device = attempt { deviceInfo() }
        ttsSummary = "Đang kiểm tra…"
        attempt { startTts(); "" }.takeIf { it.isNotEmpty() }?.let { ttsSummary = it }
        recognition = recognitionInfo()
        checkSupport()
    }

    fun close() {
        runCatching { probe?.shutdown() }
        engines.forEach { e -> runCatching { e.tts?.shutdown() } }
        engines.clear()
        runCatching { supportRecognizer?.destroy() }
        runCatching { listener?.destroy() }
        probe = null
        supportRecognizer = null
        listener = null
    }

    private fun attempt(block: () -> String): String =
        try {
            block()
        } catch (e: Throwable) {
            "Lỗi: ${e.javaClass.simpleName}: ${e.message}"
        }

    private fun deviceInfo(): String {
        val metrics = activity.windowManager.currentWindowMetrics
        val res = activity.resources
        val density = res.displayMetrics.density
        val bounds = metrics.bounds
        val insets = metrics.windowInsets.getInsets(
            android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout(),
        )
        fun dp(px: Int) = (px / density).toInt()
        return listOf(
            "Model: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})",
            "Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT}",
            "Bản dựng: ${Build.DISPLAY}",
            "Mật độ: $density (${res.displayMetrics.densityDpi} dpi)",
            "Cửa sổ: ${bounds.width()}x${bounds.height()} px = ${dp(bounds.width())}x${dp(bounds.height())} dp",
            "Thanh hệ thống: trên ${dp(insets.top)} dp, dưới ${dp(insets.bottom)} dp",
            "Cỡ chữ: ${res.configuration.fontScale}",
            "Tỉ lệ hoạt ảnh: " +
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f),
        ).joinToString("\n")
    }

    private fun startTts() {
        var first: TextToSpeech? = null
        first = TextToSpeech(context) { status ->
            val summary = attempt {
                val tts = first ?: probe ?: error("TTS chưa sẵn sàng")
                val installed = tts.engines
                val default = tts.defaultEngine
                installed.forEach { info ->
                    val engine = Engine(info.name, "${info.label} (${info.name})")
                    engines.add(engine)
                    startEngine(engine)
                }
                buildString {
                    appendLine("Khởi tạo mặc định: ${if (status == TextToSpeech.SUCCESS) "được" else "lỗi $status"}")
                    appendLine("Engine mặc định: ${default ?: "không có"}")
                    append("Đã cài: ${installed.joinToString { it.name }.ifEmpty { "không có" }}")
                }
            }
            ttsSummary = summary
        }
        probe = first
    }

    private fun startEngine(engine: Engine) {
        val result = attempt {
            engine.tts = TextToSpeech(context, { status ->
                engine.report = attempt { describe(engine, status) }
            }, engine.name)
            ""
        }
        if (result.isNotEmpty()) engine.report = result
    }

    private fun describe(engine: Engine, status: Int): String {
        if (status != TextToSpeech.SUCCESS) return "Không khởi tạo được (mã $status)"
        val tts = engine.tts ?: return "Không khởi tạo được"
        engine.ready = true
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = post("${engine.name}: bắt đầu đọc")
            override fun onDone(utteranceId: String?) = post("${engine.name}: đọc xong")

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = post("${engine.name}: lỗi khi đọc")
            override fun onError(utteranceId: String?, errorCode: Int) = post("${engine.name}: lỗi đọc mã $errorCode")
        })
        val available = attempt { availability(tts.isLanguageAvailable(Locale.JAPAN)) }
        val voices = tts.voices.orEmpty().filter { it.locale.language == "ja" }.sortedBy { it.name }
        // An offline voice that is installed; failing that an offline one anyway, to see what the engine does.
        val offline = voices.filterNot { it.isNetworkConnectionRequired }
        engine.voice = offline.firstOrNull { !it.notInstalled() } ?: offline.firstOrNull()
        return buildString {
            appendLine("Tiếng Nhật: $available")
            appendLine("Số giọng tiếng Nhật: ${voices.size}")
            voices.forEach {
                appendLine(
                    "- ${it.name} [${it.locale}] chất lượng ${it.quality}, " +
                        "cần mạng: ${yesNo(it.isNetworkConnectionRequired)}, " +
                        "chưa cài: ${yesNo(it.notInstalled())}",
                )
            }
            val note = if (engine.voice?.notInstalled() == true) " (đánh dấu chưa cài)" else ""
            append("Giọng ngoại tuyến để đọc thử: ${engine.voice?.name ?: "không có"}$note")
        }
    }

    private fun Voice.notInstalled() = features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)

    private fun yesNo(value: Boolean) = if (value) "có" else "không"

    private fun availability(code: Int) = when (code) {
        TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE, TextToSpeech.LANG_COUNTRY_AVAILABLE, TextToSpeech.LANG_AVAILABLE -> "có"
        TextToSpeech.LANG_MISSING_DATA -> "thiếu dữ liệu"
        TextToSpeech.LANG_NOT_SUPPORTED -> "không hỗ trợ"
        else -> "mã $code"
    }

    fun speak(engine: Engine, rate: Float) {
        val result = attempt {
            val tts = engine.tts
            if (tts == null || !engine.ready) return@attempt "engine chưa sẵn sàng"
            val voice = engine.voice ?: return@attempt "không có giọng tiếng Nhật ngoại tuyến để đọc"
            tts.voice = voice
            tts.setSpeechRate(rate)
            val code = tts.speak(SAMPLE, TextToSpeech.QUEUE_FLUSH, null, "sample")
            if (code == TextToSpeech.SUCCESS) "yêu cầu đọc, tốc độ $rate" else "speak trả về $code"
        }
        log("${engine.name}: $result")
    }

    fun installVoices(engine: Engine) {
        val result = attempt {
            activity.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(engine.name))
            "đã mở màn hình cài giọng, xong thì bấm Kiểm tra lại"
        }
        log("${engine.name}: $result")
    }

    private fun post(message: String) = activity.runOnUiThread { log(message) }

    private fun recognitionInfo(): String = listOf(
        "isRecognitionAvailable: " + attempt { yesNo(SpeechRecognizer.isRecognitionAvailable(context)) },
        "isOnDeviceRecognitionAvailable: " +
            attempt { yesNo(SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) },
        "Dịch vụ mặc định: " + attempt {
            Settings.Secure.getString(context.contentResolver, "voice_recognition_service") ?: "không rõ"
        },
        "RecognitionService đã cài:\n" + attempt {
            context.packageManager
                .queryIntentServices(Intent(RecognitionService.SERVICE_INTERFACE), PackageManager.ResolveInfoFlags.of(0))
                .joinToString("\n") { "- ${it.serviceInfo.packageName}/${it.serviceInfo.name}" }
                .ifEmpty { "(không có)" }
        },
    ).joinToString("\n")

    private fun intent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANG)

    private fun checkSupport() {
        support = "Đang kiểm tra…"
        val failure = attempt {
            val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            supportRecognizer = recognizer
            recognizer.checkRecognitionSupport(
                intent(),
                context.mainExecutor,
                object : RecognitionSupportCallback {
                    override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                        support = attempt { describe(recognitionSupport) }
                    }

                    override fun onError(error: Int) {
                        support = "checkRecognitionSupport lỗi: ${errorName(error)}"
                    }
                },
            )
            ""
        }
        if (failure.isNotEmpty()) support = failure
    }

    private fun describe(s: RecognitionSupport): String {
        fun line(title: String, list: List<String>): String {
            val ja = list.filter { it.startsWith("ja", ignoreCase = true) }
            return "$title: ja ${if (ja.isEmpty()) "không" else ja.joinToString()} | tất cả: " +
                list.joinToString().ifEmpty { "(trống)" }
        }
        return listOf(
            line("Đã cài", s.installedOnDeviceLanguages),
            line("Đang chờ tải", s.pendingOnDeviceLanguages),
            line("Hỗ trợ trên máy", s.supportedOnDeviceLanguages),
            line("Trực tuyến (app không dùng)", s.onlineLanguages),
        ).joinToString("\n")
    }

    fun downloadModel() {
        val result = attempt {
            val recognizer = supportRecognizer
                ?: SpeechRecognizer.createOnDeviceSpeechRecognizer(context).also { supportRecognizer = it }
            if (Build.VERSION.SDK_INT >= 34) {
                recognizer.triggerModelDownload(
                    intent(),
                    context.mainExecutor,
                    object : ModelDownloadListener {
                        override fun onProgress(completedPercent: Int) = log("Tải gói: $completedPercent%")
                        override fun onSuccess() {
                            log("Tải gói: xong")
                            checkSupport()
                        }

                        override fun onScheduled() = log("Tải gói: đã xếp lịch, bấm Kiểm tra lại sau")
                        override fun onError(error: Int) = log("Tải gói lỗi: ${errorName(error)}")
                    },
                )
            } else {
                recognizer.triggerModelDownload(intent())
            }
            "đã gọi triggerModelDownload"
        }
        log(result)
    }

    fun listenOnce() {
        val result = attempt {
            listener?.destroy()
            val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            listener = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = log("Đang nghe, hãy nói")
                override fun onBeginningOfSpeech() = log("Bắt đầu có tiếng")
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = log("Hết tiếng")
                override fun onError(error: Int) = log("Lỗi: ${errorName(error)}")
                override fun onResults(results: Bundle?) {
                    val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    log("Kết quả: ${heard?.joinToString(" | ") ?: "(trống)"}")
                }

                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            recognizer.startListening(intent())
            "startListening trên máy ($LANG)"
        }
        log(result)
    }

    private fun errorName(code: Int): String {
        val name = when (code) {
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ERROR_NETWORK_TIMEOUT"
            SpeechRecognizer.ERROR_NETWORK -> "ERROR_NETWORK"
            SpeechRecognizer.ERROR_AUDIO -> "ERROR_AUDIO"
            SpeechRecognizer.ERROR_SERVER -> "ERROR_SERVER"
            SpeechRecognizer.ERROR_CLIENT -> "ERROR_CLIENT"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "ERROR_SPEECH_TIMEOUT"
            SpeechRecognizer.ERROR_NO_MATCH -> "ERROR_NO_MATCH"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "ERROR_RECOGNIZER_BUSY"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "ERROR_INSUFFICIENT_PERMISSIONS"
            SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> "ERROR_TOO_MANY_REQUESTS"
            SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> "ERROR_SERVER_DISCONNECTED"
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "ERROR_LANGUAGE_NOT_SUPPORTED"
            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "ERROR_LANGUAGE_UNAVAILABLE"
            SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT -> "ERROR_CANNOT_CHECK_SUPPORT"
            SpeechRecognizer.ERROR_CANNOT_LISTEN_TO_DOWNLOAD_EVENTS -> "ERROR_CANNOT_LISTEN_TO_DOWNLOAD_EVENTS"
            else -> "UNKNOWN"
        }
        return "$name ($code)"
    }
}
