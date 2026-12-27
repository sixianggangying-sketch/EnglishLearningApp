package com.example.englishlearning

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import java.io.File
import java.util.Locale

private fun createRecognitionIntent(autoDetect: Boolean, englishInput: Boolean): Intent =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        if (!autoDetect) {
            val languageTag = if (englishInput) "en-US" else "zh-CN"
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
        } else if (shouldEnableAutomaticLanguageSwitch(Build.VERSION.SDK_INT, autoDetect)) {
            // Android 14+ recognizers can switch between the two supported languages mid-session.
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (englishInput) "en-US" else "zh-CN")
            putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH, RecognizerIntent.LANGUAGE_SWITCH_BALANCED)
            putStringArrayListExtra(
                RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES,
                arrayListOf("en-US", "zh-CN")
            )
        }
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
    }

private data class ConversationTurn(
    val source: String,
    val translated: String,
    val englishInput: Boolean
)

@Composable
internal fun LiveVoiceTranslatorPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isListening by remember { mutableStateOf(false) }
    var isTranslating by remember { mutableStateOf(false) }
    var activeEnglishInput by remember { mutableStateOf(true) }
    var pendingEnglishInput by remember { mutableStateOf(true) }
    var autoDetectLanguage by remember { mutableStateOf(true) }
    var pendingAutoDetect by remember { mutableStateOf(true) }
    var continuousListening by remember { mutableStateOf(false) }
    var faceToFaceMode by remember { mutableStateOf(true) }
    var pendingContinuous by remember { mutableStateOf(false) }
    var isPermissionPending by remember { mutableStateOf(false) }
    var partialText by remember { mutableStateOf("") }
    var sourceText by remember { mutableStateOf("") }
    var translatedText by remember { mutableStateOf("") }
    var poweredByGoogle by remember { mutableStateOf(false) }
    var translationRequest by remember { mutableStateOf(0) }
    var voiceSessionGeneration by remember { mutableStateOf(0) }
    var pendingPermissionGeneration by remember { mutableStateOf(0) }
    var permissionRequestGeneration by remember { mutableStateOf(0) }
    var recognitionGeneration by remember { mutableStateOf(0) }
    var recognitionCycleGeneration by remember { mutableStateOf(0) }
    var status by remember { mutableStateOf("选择语言方向，点击麦克风开始说话。") }
    val conversationTurns = remember { mutableStateListOf<ConversationTurn>() }
    var conversationHistoryGeneration by remember { mutableStateOf(0) }
    var ttsReady by remember { mutableStateOf(false) }
    var activeTtsUtteranceId by remember { mutableStateOf<String?>(null) }
    var ttsUtteranceSequence by remember { mutableStateOf(0) }
    val ttsInitializationActive = remember(context) { mutableStateOf(true) }
    val recognizerState = remember { mutableStateOf<SpeechRecognizer?>(null) }
    val recognitionCompletionGate = remember { RecognitionCompletionGate() }
    val recognitionDelegateState = remember { mutableStateOf<RecognitionListener?>(null) }
    val ttsState = remember { mutableStateOf<TextToSpeech?>(null) }

    val tts = remember(context) {
        TextToSpeech(context) { result ->
            if (ttsInitializationActive.value) {
                ttsReady = isTtsInitializationSuccessful(result)
                if (!ttsReady && shouldShowTtsInitializationFailure(status, "选择语言方向，点击麦克风开始说话。")) {
                    status = "设备语音朗读服务初始化失败，仍可查看和复制翻译文字。"
                }
            }
        }
    }
    DisposableEffect(tts) {
        ttsState.value = tts
        val mainHandler = Handler(Looper.getMainLooper())
        runTtsSafely(false) { tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    if (ttsInitializationActive.value && isCurrentTtsUtterance(utteranceId, activeTtsUtteranceId)) {
                        status = "正在朗读译文…"
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    if (ttsInitializationActive.value && isCurrentTtsUtterance(utteranceId, activeTtsUtteranceId)) {
                        activeTtsUtteranceId = null
                        status = "朗读完成。"
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    if (ttsInitializationActive.value && isCurrentTtsUtterance(utteranceId, activeTtsUtteranceId)) {
                        activeTtsUtteranceId = null
                        status = "语音朗读过程中出现问题，翻译文字仍可查看。"
                    }
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                onError(utteranceId)
            }
        }) }
        onDispose {
            ttsInitializationActive.value = false
            ttsReady = false
            activeTtsUtteranceId = null
            runCatching { tts.stop() }
            runCatching { tts.shutdown() }
            ttsState.value = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val hadActiveWork = hadActiveVoiceWork(
                    isListening, isTranslating, continuousListening, isPermissionPending, activeTtsUtteranceId != null
                )
                continuousListening = false
                voiceSessionGeneration++
                recognitionCycleGeneration++
                recognitionGeneration = recognitionCycleGeneration
                permissionRequestGeneration++
                isPermissionPending = false
                translationRequest++
                isListening = false
                isTranslating = false
                partialText = ""
                activeTtsUtteranceId = null
                if (hadActiveWork) status = "应用进入后台，已停止语音聆听。"
                recognitionCompletionGate.close()
                runCatching { recognizerState.value?.cancel() }
                runCatching { ttsState.value?.stop() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(context) {
        val mainHandler = Handler(Looper.getMainLooper())
        val recognizer = try {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                null
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
                try {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } catch (_: Exception) {
                    // An advertised on-device service can still fail during creation; retain the
                    // standard system recognizer as a fallback instead of disabling voice input.
                    SpeechRecognizer.createSpeechRecognizer(context)
                }
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        } catch (_: Exception) {
            null
        }
        recognizerState.value = recognizer
        val recognitionDelegate = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (!isCurrentVoiceCallback(recognitionGeneration, recognitionCycleGeneration)) return
                if (recognitionCompletionGate.isCompleted()) return
                isListening = true
                partialText = ""
                status = if (activeEnglishInput) "正在聆听英语…" else "正在聆听中文…"
            }
            override fun onBeginningOfSpeech() {
                if (!isCurrentVoiceCallback(recognitionGeneration, recognitionCycleGeneration)) return
                if (recognitionCompletionGate.isCompleted()) return
                status = "正在识别，请继续说话…"
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (!isCurrentVoiceCallback(recognitionGeneration, recognitionCycleGeneration)) return
                if (recognitionCompletionGate.isCompleted()) return
                status = "语音输入结束，正在处理…"
            }
            override fun onError(error: Int) {
                if (!isCurrentVoiceCallback(recognitionGeneration, recognitionCycleGeneration)) return
                if (!recognitionCompletionGate.tryComplete()) return
                isListening = false
                isTranslating = false
                partialText = ""
                val recoverable = shouldAutoResumeListening(error, continuousListening)
                status = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "麦克风音频出现问题，请重试。"
                    SpeechRecognizer.ERROR_CLIENT -> "语音识别服务已停止，请重新开始。"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "没有麦克风权限。"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "系统语音服务网络不可用；可检查网络或尝试设备离线识别。"
                    SpeechRecognizer.ERROR_NO_MATCH -> "没有听清内容，请靠近麦克风再说一次。"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "语音服务正忙，请稍后重试。"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "没有检测到语音，请点击麦克风重新开始。"
                    else -> "语音识别失败（$error），请重试。"
                }
                if (continuousListening && recoverable) {
                    status = "没有听清，正在重新聆听…"
                    val expectedGeneration = voiceSessionGeneration
                    mainHandler.postDelayed({
                        if (shouldRestartVoiceSession(
                            continuousListening,
                            voiceSessionGeneration == expectedGeneration,
                            recognizer != null && recognizerState.value === recognizer
                        )) {
                            // Keep the current-turn panel from presenting the previous turn as the new one.
                            sourceText = ""
                            translatedText = ""
                            poweredByGoogle = false
                            partialText = ""
                            try {
                                recognitionCompletionGate.reset()
                                recognitionCycleGeneration++
                                recognitionGeneration = recognitionCycleGeneration
                                recognitionDelegateState.value?.let { delegate ->
                                    recognizer?.setRecognitionListener(
                                        GenerationGuardedRecognitionListener(recognitionGeneration, { recognitionCycleGeneration }, delegate)
                                    )
                                }
                                recognizer?.startListening(createRecognitionIntent(autoDetectLanguage, activeEnglishInput))
                                isListening = true
                            } catch (_: Exception) {
                                recognitionCompletionGate.close()
                                recognitionCycleGeneration++
                                recognitionGeneration = recognitionCycleGeneration
                                isListening = false
                                status = "自动恢复失败，请点击重新开始。"
                                continuousListening = false
                            }
                        }
                    }, 700L)
                } else if (!recoverable) {
                    continuousListening = false
                }
            }
            override fun onResults(results: Bundle?) {
                if (!isCurrentVoiceCallback(recognitionGeneration, recognitionCycleGeneration)) return
                if (!recognitionCompletionGate.tryComplete()) return
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val recognized = matches?.firstOrNull().orEmpty().trim()
                partialText = ""
                if (recognized.isBlank()) {
                    status = if (continuousListening) "没有听清，正在重新聆听…" else "没有识别到清晰内容，请重试。"
                    if (continuousListening) {
                        val expectedGeneration = voiceSessionGeneration
                        mainHandler.postDelayed({
                            if (shouldRestartVoiceSession(
                            continuousListening,
                            voiceSessionGeneration == expectedGeneration,
                            recognizer != null && recognizerState.value === recognizer
                        )) {
                                // Keep the current-turn panel from presenting the previous turn as the new one.
                                sourceText = ""
                                translatedText = ""
                                poweredByGoogle = false
                                partialText = ""
                                try {
                                    recognitionCompletionGate.reset()
                                recognitionCycleGeneration++
                                recognitionGeneration = recognitionCycleGeneration
                                recognitionDelegateState.value?.let { delegate ->
                                    recognizer?.setRecognitionListener(
                                        GenerationGuardedRecognitionListener(recognitionGeneration, { recognitionCycleGeneration }, delegate)
                                    )
                                }
                                recognizer?.startListening(createRecognitionIntent(autoDetectLanguage, activeEnglishInput))
                                    isListening = true
                                } catch (_: Exception) {
                                recognitionCompletionGate.close()
                                recognitionCycleGeneration++
                                recognitionGeneration = recognitionCycleGeneration
                                    isListening = false
                                    continuousListening = false
                                    status = "无法自动继续聆听，请重新启动。"
                                }
                            }
                        }, 700L)
                    }
                    return
                }
                val englishDirection = if (autoDetectLanguage) detectEnglishInputLanguage(recognized, activeEnglishInput) else activeEnglishInput
                activeEnglishInput = englishDirection
                sourceText = recognized
                poweredByGoogle = false
                isTranslating = true
                translationRequest++
                val request = translationRequest
                val historyGeneration = conversationHistoryGeneration
                status = "语音识别完成，正在翻译…"
                translateOnDevice(context, recognized) { translatedTextResult, error ->
                    if (!isCurrentTranslationRequest(request, translationRequest)) return@translateOnDevice
                    isTranslating = false
                    val resolution = resolveVoiceTranslation(translatedTextResult, translateOffline(recognized))
                    val finalText = resolution.text
                    translatedText = finalText
                    if (resolution.usableForHistory &&
                        isCurrentConversationHistoryGeneration(historyGeneration, conversationHistoryGeneration)) {
                        conversationTurns.add(ConversationTurn(recognized, finalText, englishDirection))
                    }
                    poweredByGoogle = resolution.poweredByGoogle
                    status = if (resolution.poweredByGoogle) resolution.sourceDescription
                        else resolution.sourceDescription + if (error != null) "；设备端模型不可用，已回退到本地词库。" else ""
                    val targetLanguage = if (englishDirection) Locale.SIMPLIFIED_CHINESE else Locale.US
                    val spoken = ttsState.value
                    if (!continuousListening && ttsReady && isUsableVoiceTranslation(finalText)) {
                        val languageResult = runTtsSafely(TextToSpeech.ERROR) { spoken?.setLanguage(targetLanguage) ?: TextToSpeech.ERROR }
                        if (isTtsPlaybackAvailable(ttsReady, languageResult)) {
                            ttsUtteranceSequence++
                            val utteranceId = createTtsUtteranceId("live-translation", ttsUtteranceSequence)
                            activeTtsUtteranceId = utteranceId
                            val speakResult = runTtsSafely(TextToSpeech.ERROR) { spoken?.speak(finalText, TextToSpeech.QUEUE_FLUSH, null, utteranceId) ?: TextToSpeech.ERROR }
                            if (!isTtsSpeakAccepted(speakResult ?: TextToSpeech.ERROR)) {
                                activeTtsUtteranceId = null
                                status = "设备朗读服务未能开始播放，翻译文字仍可查看。"
                            }
                        } else {
                            runCatching { spoken?.stop() }
                            activeTtsUtteranceId = null
                            status = "当前设备没有可用的目标语言语音包，翻译文字仍可查看。"
                        }
                    }
                    if (continuousListening) {
                        status = "本句翻译完成，准备继续聆听…"
                        val expectedGeneration = voiceSessionGeneration
                        mainHandler.postDelayed({
                            if (shouldRestartVoiceSession(
                            continuousListening,
                            voiceSessionGeneration == expectedGeneration,
                            recognizer != null && recognizerState.value === recognizer
                        )) {
                                // Keep the current-turn panel from presenting the previous turn as the new one.
                                sourceText = ""
                                translatedText = ""
                                poweredByGoogle = false
                                partialText = ""
                                try {
                                    recognitionCompletionGate.reset()
                                recognitionCycleGeneration++
                                recognitionGeneration = recognitionCycleGeneration
                                recognitionDelegateState.value?.let { delegate ->
                                    recognizer?.setRecognitionListener(
                                        GenerationGuardedRecognitionListener(recognitionGeneration, { recognitionCycleGeneration }, delegate)
                                    )
                                }
                                recognizer?.startListening(createRecognitionIntent(autoDetectLanguage, activeEnglishInput))
                                    isListening = true
                                } catch (_: Exception) {
                                recognitionCompletionGate.close()
                                recognitionCycleGeneration++
                                recognitionGeneration = recognitionCycleGeneration
                                    isListening = false
                                    continuousListening = false
                                    status = "无法自动继续聆听，请重新启动。"
                                }
                            }
                        }, 650L)
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                if (!isCurrentVoiceCallback(recognitionGeneration, recognitionCycleGeneration)) return
                if (recognitionCompletionGate.isCompleted()) return
                partialText = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        recognitionDelegateState.value = recognitionDelegate
        onDispose {
            // Ignore any translation callback that completes after this screen leaves composition.
            translationRequest++
            voiceSessionGeneration++
            recognitionCycleGeneration++
            permissionRequestGeneration++
            continuousListening = false
            // A failure in cancel must not prevent destroy during disposal.
            runCatching { recognizer?.cancel() }
            runCatching { recognizer?.destroy() }
            recognizerState.value = null
            recognitionDelegateState.value = null
        }
    }

    fun beginListening(englishInput: Boolean, autoDetect: Boolean = autoDetectLanguage) {
        val recognizer = recognizerState.value
        val delegate = recognitionDelegateState.value
        val startFailure = voiceRecognitionStartFailureMessage(recognizer != null, delegate != null)
        if (startFailure != null) {
            continuousListening = false
            status = startFailure
            return
        }
        // The readiness helper validates both references; retain non-null local values for Kotlin.
        val activeRecognizer = checkNotNull(recognizer)
        val activeDelegate = checkNotNull(delegate)
        // Do not let the microphone capture the app's previous translated speech.
        runCatching { ttsState.value?.stop() }
        activeTtsUtteranceId = null
        translationRequest++
        voiceSessionGeneration++
        recognitionCycleGeneration++
        recognitionGeneration = recognitionCycleGeneration
        recognitionCompletionGate.reset()
        activeEnglishInput = englishInput
        pendingEnglishInput = englishInput
        autoDetectLanguage = autoDetect
        pendingAutoDetect = autoDetect
        sourceText = ""
        translatedText = ""
        isTranslating = false
        poweredByGoogle = false
        partialText = ""
        val intent = createRecognitionIntent(autoDetect, englishInput)
        try {
            activeRecognizer.setRecognitionListener(
                GenerationGuardedRecognitionListener(recognitionGeneration, { recognitionCycleGeneration }, activeDelegate)
            )
            activeRecognizer.startListening(intent)
            isListening = true
            status = "正在启动语音识别…"
        } catch (_: Exception) {
            recognitionCompletionGate.close()
            recognitionCycleGeneration++
            recognitionGeneration = recognitionCycleGeneration
            isListening = false
            continuousListening = false
            status = "无法启动语音识别，请稍后重试。"
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!isCurrentVoiceCallback(pendingPermissionGeneration, permissionRequestGeneration)) return@rememberLauncherForActivityResult
        isPermissionPending = false
        if (granted) {
            continuousListening = pendingContinuous
            beginListening(pendingEnglishInput, pendingAutoDetect)
        } else {
            continuousListening = false
            status = "需要麦克风权限才能进行语音翻译。"
        }
    }

    fun requestAndListen(englishInput: Boolean, autoDetect: Boolean = false, continuous: Boolean = false) {
        pendingEnglishInput = englishInput
        pendingAutoDetect = autoDetect
        pendingContinuous = continuous
        continuousListening = continuous
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            beginListening(englishInput, autoDetect)
        } else {
            permissionRequestGeneration++
            pendingPermissionGeneration = permissionRequestGeneration
            isPermissionPending = true
            status = "正在等待麦克风权限…"
            try {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            } catch (_: Exception) {
                permissionRequestGeneration++
                isPermissionPending = false
                continuousListening = false
                status = "无法请求麦克风权限，请检查系统设置后重试。"
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp)) {
        Text("‹  返回", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text("实时语音对话", fontSize = 25.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp))
        Text("自动判断中英输入方向；也可使用下方按钮固定语言", color = Muted, fontSize = 13.sp,
            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
        Row(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("自动识别中英", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text("根据识别文字自动切换翻译方向", color = Muted, fontSize = 12.sp)
            }
            Switch(checked = autoDetectLanguage, onCheckedChange = { autoDetectLanguage = it })
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { requestAndListen(true, autoDetectLanguage) }, enabled = canStartVoiceRequest(isListening, isTranslating, isPermissionPending),
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Outlined.Mic, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("听英语 → 中文")
            }
            Button(onClick = { requestAndListen(false, autoDetectLanguage) }, enabled = canStartVoiceRequest(isListening, isTranslating, isPermissionPending),
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333))) {
                Icon(Icons.Outlined.Mic, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("听中文 → 英语")
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    requestAndListen(activeEnglishInput, autoDetectLanguage, true)
                },
                enabled = canStartVoiceRequest(isListening, isTranslating, isPermissionPending),
                modifier = Modifier.weight(1f)
            ) { Text("连续聆听") }
            OutlinedButton(
                onClick = {
                    continuousListening = false
                    voiceSessionGeneration++
                    recognitionCycleGeneration++
                    permissionRequestGeneration++
                    isPermissionPending = false
                    // Commit the UI/session cancellation first so even a broken platform
                    // service cannot leave the screen appearing active.
                    isListening = false
                    isTranslating = false
                    partialText = ""
                    translationRequest++
                    activeTtsUtteranceId = null
                    status = "已停止连续聆听。"
                    runCatching { recognizerState.value?.cancel() }
                    runCatching { ttsState.value?.stop() }
                },
                enabled = continuousListening || isListening || isTranslating || isPermissionPending,
                modifier = Modifier.weight(1f)
            ) { Text("停止") }
        }
        Text(status, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        if (partialText.isNotBlank()) {
            Text("实时识别：$partialText", color = Accent, fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().background(PaleBlue, RoundedCornerShape(12.dp)).padding(12.dp))
        }
        if (sourceText.isNotBlank()) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)
                .background(Color(0xFFF7F8FA), RoundedCornerShape(16.dp)).padding(16.dp)) {
                Text(if (activeEnglishInput) "识别到的英语" else "识别到的中文", color = Muted, fontSize = 12.sp)
                Text(sourceText, fontSize = 18.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)
                .background(PaleBlue, RoundedCornerShape(16.dp)).padding(16.dp)) {
                Text("翻译结果", color = Muted, fontSize = 12.sp)
                Text(translatedText, fontSize = 21.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("语音翻译", translatedText))
                        Toast.makeText(context, "已复制翻译结果", Toast.LENGTH_SHORT).show()
                    }, enabled = canCopyVoiceTranslation(translatedText, isTranslating)) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null); Text("复制")
                    }
                    TextButton(onClick = {
                        val language = if (activeEnglishInput) Locale.SIMPLIFIED_CHINESE else Locale.US
                        val result = runTtsSafely(TextToSpeech.ERROR) { tts.setLanguage(language) }
                        if (isTtsPlaybackAvailable(ttsReady, result)) {
                            ttsUtteranceSequence++
                            val utteranceId = createTtsUtteranceId("live-replay", ttsUtteranceSequence)
                            activeTtsUtteranceId = utteranceId
                            val speakResult = runTtsSafely(TextToSpeech.ERROR) { tts.speak(translatedText, TextToSpeech.QUEUE_FLUSH, null, utteranceId) }
                            if (!isTtsSpeakAccepted(speakResult)) {
                                activeTtsUtteranceId = null
                                status = "设备朗读服务未能开始播放，翻译文字仍可查看。"
                            }
                        } else {
                            runCatching { tts.stop() }
                            activeTtsUtteranceId = null
                            status = "当前设备没有可用的目标语言语音包，无法朗读译文。"
                        }
                    }, enabled = canReplayVoiceTranslation(ttsReady, translatedText, isListening || continuousListening)) {
                        Icon(Icons.Outlined.VolumeUp, contentDescription = null); Text("再听一次")
                    }
                }
            }
        }

        if (conversationTurns.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("双人对话布局", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text("按中英文方向区分双方发言", color = Muted, fontSize = 12.sp)
                }
                Switch(checked = faceToFaceMode, onCheckedChange = { faceToFaceMode = it })
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("本次对话", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                TextButton(onClick = { conversationHistoryGeneration++; conversationTurns.clear() }) { Text("清空记录") }
            }
            conversationTurns.forEachIndexed { index, turn ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    horizontalArrangement = if (faceToFaceMode && !turn.englishInput) Arrangement.End else Arrangement.Start
                ) {
                    Column(
                        Modifier.fillMaxWidth(if (faceToFaceMode) 0.88f else 1f)
                            .background(
                                if (faceToFaceMode && turn.englishInput) Color(0xFFEAF2FF) else Color(0xFFF2F5F7),
                                RoundedCornerShape(16.dp)
                            ).padding(14.dp)
                    ) {
                        Text(
                            if (turn.englishInput) "对方 · 英语 · ${index + 1}" else "我方 · 中文 · ${index + 1}",
                            color = Muted, fontSize = 12.sp
                        )
                        Text(turn.source, fontSize = 16.sp, modifier = Modifier.padding(top = 5.dp))
                        Text(
                            turn.translated,
                            color = Accent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 7.dp)
                        )
                        TextButton(onClick = {
                            val language = if (turn.englishInput) Locale.SIMPLIFIED_CHINESE else Locale.US
                            val result = runTtsSafely(TextToSpeech.ERROR) { tts.setLanguage(language) }
                            if (isTtsPlaybackAvailable(ttsReady, result)) {
                                ttsUtteranceSequence++
                                val utteranceId = createTtsUtteranceId("conversation-${index}", ttsUtteranceSequence)
                                activeTtsUtteranceId = utteranceId
                                val speakResult = runTtsSafely(TextToSpeech.ERROR) { tts.speak(turn.translated, TextToSpeech.QUEUE_FLUSH, null, utteranceId) }
                                if (!isTtsSpeakAccepted(speakResult)) {
                                    activeTtsUtteranceId = null
                                    status = "设备朗读服务未能开始播放，翻译文字仍可查看。"
                                }
                            } else {
                                runCatching { tts.stop() }
                                activeTtsUtteranceId = null
                                status = "当前设备没有可用的目标语言语音包，无法朗读译文。"
                            }
                        }, enabled = canReplayVoiceTranslation(ttsReady, turn.translated, isListening || continuousListening)) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null)
                            Text("重播译文")
                        }
                    }
                }
            }
        }
        Text("连续聆听时会暂停朗读和重播，避免手机把自己的声音再次识别；停止聆听后可手动重播译文。", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp))
        Text("识别能力说明", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 22.dp))
        Text("Android 14 及以上且语音识别服务支持时，会请求中英自动切换；较旧系统依赖系统识别服务的默认语言，建议关闭自动识别并手动选择方向。会优先请求设备离线语音识别，但是否真正离线取决于手机上的识别服务及语言包。翻译目前使用内置短语词库，未收录的完整句子会明确提示，不会冒充准确译文。", color = Muted,
            fontSize = 12.sp, modifier = Modifier.padding(top = 7.dp, bottom = 24.dp))
    }
}
