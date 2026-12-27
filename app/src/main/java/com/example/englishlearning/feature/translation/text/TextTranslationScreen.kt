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
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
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
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import java.io.File
import java.util.Locale

@Composable
internal fun OfflineTranslatorPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("首次使用机器翻译需要通过 Wi-Fi 下载模型；下载后可在设备本地翻译。") }
    var isTranslating by remember { mutableStateOf(false) }
    val requestTracker = remember { TranslationRequestTracker() }
    DisposableEffect(requestTracker) { onDispose { requestTracker.close() } }
    var isDownloadingModel by remember { mutableStateOf(false) }
    var poweredByGoogle by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var modelReady by remember(context) {
        mutableStateOf(isOfflineTranslationReady(context))
    }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            if (!requestTracker.isActive()) return@TextToSpeech
            ttsReady = isTtsInitializationSuccessful(status)
            if (!ttsReady && note == "首次使用机器翻译需要通过 Wi-Fi 下载模型；下载后可在设备本地翻译。") {
                note = "设备语音朗读服务初始化失败，仍可查看和复制翻译文字。"
            }
        }
    }
    DisposableEffect(tts) {
        onDispose {
            runCatching { tts.stop() }
            runCatching { tts.shutdown() }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp)) {
        Text("‹  返回", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("文字翻译", fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { runTtsSafely(TextToSpeech.ERROR) { tts.stop() }; requestTracker.invalidate(); isTranslating = false; input = ""; output = ""; poweredByGoogle = false; note = "输入内容已清空。" }) {
                Text("清空")
            }
        }
        Text("中英文自动识别 · 设备端翻译", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (modelReady) "中英双向离线模型已准备" else "中英双向离线模型尚未全部准备", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(if (modelReady) "中文和英文均可离线翻译" else "下载双向模型后可断网翻译，建议使用 Wi-Fi", color = Muted, fontSize = 11.sp)
            }
            OutlinedButton(onClick = {
                isDownloadingModel = true
                note = "正在检查并下载翻译模型，请保持 Wi-Fi 连接…"
                prepareOfflineTranslation(context) { success, _ ->
                    if (!requestTracker.isActive()) return@prepareOfflineTranslation
                    isDownloadingModel = false
                    modelReady = success
                    note = if (success) "离线翻译模型已准备完成。" else "模型下载失败；请检查网络后重试，常用短语词库仍可使用。"
                }
            }, enabled = !isDownloadingModel) {
                Text(if (isDownloadingModel) "下载中…" else if (modelReady) "检查模型" else "下载模型")
            }
        }
        Text("输入内容", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp))
        OutlinedTextField(value = input, onValueChange = { value -> runTtsSafely(TextToSpeech.ERROR) { tts.stop() }; requestTracker.invalidate(); isTranslating = false; input = value; output = ""; poweredByGoogle = false }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            minLines = 4, placeholder = { Text("输入中文或英文…") }, shape = RoundedCornerShape(16.dp))
        Button(onClick = {
            runTtsSafely(TextToSpeech.ERROR) { tts.stop() }
            val request = requestTracker.begin()
            isTranslating = true
            poweredByGoogle = false
            note = "正在使用设备端翻译模型…首次使用可能需要下载模型。"
            translateOnDevice(context, input) { translated, error ->
                if (!requestTracker.isCurrent(request)) return@translateOnDevice
                isTranslating = false
                val usableTranslation = normalizeOnlineTranslationResult(translated)
                if (usableTranslation != null) {
                    output = usableTranslation
                    modelReady = isOfflineTranslationReady(context)
                    poweredByGoogle = true
                    note = "设备端自动翻译 · 模型下载后可离线使用"
                } else {
                    val fallback = translateOffline(input)
                    output = fallback.first
                    poweredByGoogle = false
                    note = fallback.second + if (error != null || translated != null) "；设备端未返回有效译文，已回退到本地短语词库。" else "；设备端模型暂不可用，已回退到本地短语词库。"
                }
            }
        }, enabled = input.isNotBlank() && !isTranslating, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), shape = RoundedCornerShape(14.dp)) {
            Text(if (isTranslating) "正在翻译…" else "开始翻译")
        }
        if (output.isNotBlank()) {
            Column(Modifier.fillMaxWidth().padding(top = 22.dp).background(Color(0xFFF7F8FA), RoundedCornerShape(16.dp)).padding(16.dp)) {
                Text("翻译结果", color = Muted, fontSize = 13.sp)
                Text(output, fontSize = 21.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 9.dp))
                if (poweredByGoogle) Text("Powered by Google Translate", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
                Text(note, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    IconButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("翻译结果", output))
                        Toast.makeText(context, "已复制翻译结果", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "复制翻译结果", tint = Accent)
                    }
                    Text("复制", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.width(18.dp))
                    IconButton(onClick = {
                        if (ttsReady && output.isNotBlank() && !output.startsWith("暂未")) {
                            val chinese = output.any { it.code in 0x4E00..0x9FFF }
                            val language = if (chinese) Locale.SIMPLIFIED_CHINESE else Locale.US
                            val result = runTtsSafely(TextToSpeech.ERROR) { tts.setLanguage(language) }
                            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED &&
                                result != TextToSpeech.ERROR) {
                                val speakResult = runTtsSafely(TextToSpeech.ERROR) { tts.speak(output, TextToSpeech.QUEUE_FLUSH, null, "translation-result") }
                                if (!isTtsSpeakAccepted(speakResult)) {
                                    Toast.makeText(context, "设备朗读服务未能开始播放，翻译文字仍可查看。", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "手机没有安装对应语音数据", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }, enabled = ttsReady && isUsableVoiceTranslation(output)) {
                        Icon(Icons.Outlined.VolumeUp, contentDescription = "朗读翻译结果", tint = Accent)
                    }
                    Text("朗读结果", color = Muted, fontSize = 12.sp)
                }
            }
        }
        Text("离线词库说明", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 24.dp))
        Text("设备端模型由 Google 翻译技术提供支持。首次下载模型需要联网，建议使用 Wi-Fi；下载完成后，翻译在本机运行。若模型无法下载，会回退到本地常用短语词库。", color = Muted, fontSize = 12.sp,
            modifier = Modifier.padding(top = 7.dp, bottom = 8.dp))
        Text("本服务可能包含由 Google 提供支持的翻译。Google 不对翻译的准确性、可靠性、适销性、特定用途适用性或不侵权作任何明示或暗示保证。", color = Muted, fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 24.dp))
    }
}
