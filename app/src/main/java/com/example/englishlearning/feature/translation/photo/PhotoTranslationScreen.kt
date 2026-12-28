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
import android.speech.tts.TextToSpeech
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Translate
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
internal fun PhotoTranslatorPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var recognizedText by remember { mutableStateOf("") }
    var translatedText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("拍摄照片或从相册选择图片，自动识别其中的中英文。") }
    var isRecognizing by remember { mutableStateOf(false) }
    var isTranslating by remember { mutableStateOf(false) }
    val translationTracker = remember { TranslationRequestTracker() }
    val recognitionTracker = remember { TranslationRequestTracker() }
    var poweredByGoogle by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        TextToSpeech(context) { result ->
            if (!translationTracker.isActive()) return@TextToSpeech
            ttsReady = isTtsInitializationSuccessful(result)
            if (!ttsReady && status == "拍摄照片或从相册选择图片，自动识别其中的中英文。") {
                status = "设备语音朗读服务初始化失败，仍可查看和复制识别、翻译文字。"
            }
        }
    }
    DisposableEffect(tts) {
        onDispose {
            runCatching { tts.stop() }
            runCatching { tts.shutdown() }
        }
    }

    val latinRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val chineseRecognizer = remember { TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build()) }

    DisposableEffect(latinRecognizer, chineseRecognizer, translationTracker, recognitionTracker) {
        onDispose {
            translationTracker.close()
            recognitionTracker.close()
            latinRecognizer.close()
            chineseRecognizer.close()
        }
    }

    fun recognize(uri: Uri) {
        val request = recognitionTracker.begin()
        translationTracker.invalidate()
        isTranslating = false
        isRecognizing = true
        recognizedText = ""
        translatedText = ""
        poweredByGoogle = false
        status = "正在识别图片文字…"
        val image = try {
            InputImage.fromFilePath(context, uri)
        } catch (_: Exception) {
            isRecognizing = false
            recognizedText = ""
            translatedText = ""
            poweredByGoogle = false
            status = "无法读取图片方向或文件信息，请换一张图片重试。"
            return
        }
        fun finishWithLatinFallback(latinText: String) {
            if (!recognitionTracker.isCurrent(request)) return
            recognizedText = resolveOcrFallback(latinText, null).orEmpty()
            translatedText = ""
            poweredByGoogle = false
            status = if (recognizedText.isBlank()) "识别失败，请重试或选择更清晰的图片。"
                else "英文识别完成；中文识别暂不可用。"
            isRecognizing = false
        }

        fun finishWithChineseFallback() {
            if (!recognitionTracker.isCurrent(request)) return
            try {
                chineseRecognizer.process(image)
                    .addOnSuccessListener { chinese ->
                        if (!recognitionTracker.isCurrent(request)) return@addOnSuccessListener
                        recognizedText = resolveOcrFallback(null, chinese.text).orEmpty()
                        translatedText = ""
                        poweredByGoogle = false
                        status = if (recognizedText.isBlank()) "图片文字识别失败，请换一张更清晰的图片。"
                            else "中文识别完成；英文识别暂不可用。"
                        isRecognizing = false
                    }
                    .addOnFailureListener {
                        if (!recognitionTracker.isCurrent(request)) return@addOnFailureListener
                        recognizedText = ""
                        translatedText = ""
                        poweredByGoogle = false
                        isRecognizing = false
                        status = "图片文字识别失败，请换一张图片重试。"
                    }
            } catch (_: Exception) {
                if (!recognitionTracker.isCurrent(request)) return
                recognizedText = ""
                translatedText = ""
                poweredByGoogle = false
                isRecognizing = false
                status = "图片文字识别暂不可用，请换一张图片重试。"
            }
        }

        try {
            latinRecognizer.process(image)
                .addOnSuccessListener { latin ->
                    if (!recognitionTracker.isCurrent(request)) return@addOnSuccessListener
                    try {
                        chineseRecognizer.process(image)
                            .addOnSuccessListener { chinese ->
                                if (!recognitionTracker.isCurrent(request)) return@addOnSuccessListener
                                recognizedText = mergeBilingualOcr(latin, chinese)
                                translatedText = ""
                                poweredByGoogle = false
                                status = if (recognizedText.isBlank()) "没有识别到文字，请换一张更清晰的照片。"
                                    else "识别完成，可以修改文字后再翻译。"
                                isRecognizing = false
                            }
                            .addOnFailureListener {
                                finishWithLatinFallback(latin.text)
                            }
                    } catch (_: Exception) {
                        finishWithLatinFallback(latin.text)
                    }
                }
                .addOnFailureListener {
                    finishWithChineseFallback()
                }
        } catch (_: Exception) {
            finishWithChineseFallback()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val bitmap = runCatching {
                decodePhotoPreview(context, uri)
            }.getOrNull()
            if (bitmap == null) {
                recognitionTracker.invalidate()
                translationTracker.invalidate()
                isRecognizing = false
                isTranslating = false
                preview = null
                recognizedText = ""
                translatedText = ""
                poweredByGoogle = false
                status = "无法读取这张图片，请重新选择。"
            } else {
                preview = bitmap
                recognize(uri)
            }
        }
    }

    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingPhotoUri
        val file = pendingPhotoFile
        pendingPhotoUri = null
        pendingPhotoFile = null
        if (success && uri != null) {
            val bitmap = runCatching {
                decodePhotoPreview(context, uri)
            }.getOrNull()
            if (bitmap == null) {
                recognitionTracker.invalidate()
                translationTracker.invalidate()
                isRecognizing = false
                isTranslating = false
                preview = null
                recognizedText = ""
                translatedText = ""
                poweredByGoogle = false
                status = "无法读取拍摄的照片，请重试。"
            } else {
                preview = bitmap
                recognize(uri)
            }
        } else {
            discardCancelledCameraPhoto(success = false, file = file)
            status = "没有获取到照片，请重试。"
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text("‹  返回", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text("拍照翻译", fontSize = 25.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp))
        Text("识别图片文字，并翻译成另一种语言", color = Muted, fontSize = 13.sp,
            modifier = Modifier.padding(top = 5.dp, bottom = 18.dp))

        Row(
            Modifier.fillMaxWidth().background(Color(0xFFF3F5F7), RoundedCornerShape(18.dp)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("自动识别", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text("中文 / English", color = Muted, fontSize = 11.sp)
            }
            Text("⇄", color = Accent, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 10.dp))
            Column(Modifier.weight(1f)) {
                Text("翻译结果", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text("中英互译", color = Muted, fontSize = 11.sp)
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    runCatching {
                        val imageDir = File(context.cacheDir, "images").apply { mkdirs() }
                        val imageFile = File.createTempFile("photo_", ".jpg", imageDir)
                        val imageUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
                        imageFile to imageUri
                    }.onSuccess { (imageFile, uri) ->
                        runTtsSafely(TextToSpeech.ERROR) { tts.stop() }
                        invalidatePhotoTranslationWork(recognitionTracker, translationTracker)
                        isRecognizing = false
                        isTranslating = false
                        pendingPhotoFile = imageFile
                        pendingPhotoUri = uri
                        runCatching { cameraLauncher.launch(uri) }.onFailure {
                            discardCancelledCameraPhoto(success = false, file = imageFile)
                            pendingPhotoFile = null
                            pendingPhotoUri = null
                            status = "无法启动相机，请检查设备相机应用。"
                        }
                    }.onFailure { status = "无法启动相机，请检查设备相机应用。" }
                },
                modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(15.dp)
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text("拍照")
            }
            OutlinedButton(
                onClick = { galleryLauncher.launch("image/*") },
                modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(15.dp)
            ) {
                Icon(Icons.Outlined.Translate, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text("从相册选择")
            }
        }

        if (preview != null) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp)
                .background(Color(0xFFF7F8FA), RoundedCornerShape(18.dp)).padding(10.dp)) {
                Text("图片预览", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                Image(
                    bitmap = preview!!.asImageBitmap(),
                    contentDescription = "待识别图片",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 250.dp)
                        .background(Color.White, RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp)
                .background(Color(0xFFF7F8FA), RoundedCornerShape(18.dp)).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = Muted, modifier = Modifier.size(30.dp))
                Text("选择一张包含文字的图片", color = Muted, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp))
            }
        }

        Column(Modifier.fillMaxWidth().padding(top = 14.dp)
            .background(Color(0xFFF7F8FA), RoundedCornerShape(18.dp)).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("识别出的原文", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(if (isRecognizing) "正在识别…" else "可手动编辑", color = Muted, fontSize = 11.sp)
            }
            OutlinedTextField(
                value = recognizedText,
                onValueChange = { value ->
                    runTtsSafely(TextToSpeech.ERROR) { tts.stop() }
                    recognitionTracker.invalidate()
                    translationTracker.invalidate()
                    isRecognizing = false
                    isTranslating = false
                    recognizedText = value
                    translatedText = ""
                    poweredByGoogle = false
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                minLines = 3,
                placeholder = { Text("识别到的文字会显示在这里，也可以直接输入或修改。") },
                shape = RoundedCornerShape(14.dp)
            )
            Text(status, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Button(
                onClick = {
                    runTtsSafely(TextToSpeech.ERROR) { tts.stop() }
                    translationTracker.invalidate()
                    val request = translationTracker.begin()
                    isTranslating = true
                    poweredByGoogle = false
                    status = "正在使用设备端翻译模型…"
                    translateOnDevice(context, recognizedText) { translated, error ->
                        if (!translationTracker.isCurrent(request)) return@translateOnDevice
                        isTranslating = false
                        val usableTranslation = normalizeOnlineTranslationResult(translated)
                        if (usableTranslation != null) {
                            translatedText = usableTranslation
                            poweredByGoogle = true
                            status = "Powered by Google Translate · 设备端处理"
                        } else {
                            val fallback = translateOffline(recognizedText)
                            translatedText = fallback.first
                            poweredByGoogle = false
                            status = fallback.second + if (error != null || translated != null) "；设备端未返回有效译文，已回退到本地短语词库。" else "；设备端模型不可用，已回退到本地短语词库。"
                        }
                    }
                },
                enabled = recognizedText.isNotBlank() && !isRecognizing && !isTranslating,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isTranslating) "正在翻译…" else "翻译原文")
            }
        }

        Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp)
            .background(PaleBlue, RoundedCornerShape(20.dp)).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("翻译结果", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                if (translatedText.isNotBlank()) {
                    IconButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("图片翻译结果", translatedText))
                        Toast.makeText(context, "已复制翻译结果", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "复制翻译结果", tint = Accent)
                    }
                }
            }
            Text(if (translatedText.isBlank()) "译文会显示在这里" else translatedText,
                fontSize = 20.sp, fontWeight = FontWeight.Medium,
                color = if (translatedText.isBlank()) Muted else Color(0xFF202124),
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
            if (translatedText.isNotBlank()) {
                if (poweredByGoogle) Text("Powered by Google Translate", color = Muted, fontSize = 10.sp)
                TextButton(onClick = {
                    if (!ttsReady || translatedText.isBlank()) return@TextButton
                    val chinese = translatedText.any { it.code in 0x4E00..0x9FFF }
                    val language = if (chinese) Locale.SIMPLIFIED_CHINESE else Locale.US
                    val languageResult = runTtsSafely(TextToSpeech.ERROR) { tts.setLanguage(language) }
                    if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                        languageResult == TextToSpeech.LANG_NOT_SUPPORTED || languageResult == TextToSpeech.ERROR) {
                        Toast.makeText(context, "手机没有安装对应语音数据", Toast.LENGTH_SHORT).show()
                    } else {
                        val speakResult = runTtsSafely(TextToSpeech.ERROR) { tts.speak(translatedText, TextToSpeech.QUEUE_FLUSH, null, "photo-translation-result") }
                        if (!isTtsSpeakAccepted(speakResult)) {
                            Toast.makeText(context, "设备朗读服务未能开始播放，翻译文字仍可查看。", Toast.LENGTH_SHORT).show()
                        }
                    }
                }, enabled = ttsReady && isUsableVoiceTranslation(translatedText)) {
                    Icon(Icons.Outlined.VolumeUp, contentDescription = "朗读翻译结果")
                    Spacer(Modifier.width(5.dp)); Text("朗读结果")
                }
            }
        }
        Text(
            "图片文字识别在本机完成，不会自动上传图片。翻译使用设备端模型；首次下载需 Wi-Fi，下载后可离线使用。模型不可用时会回退到本地短语词库。",
            color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
        )
    }
}


/** Bounds preview allocations for high-resolution camera/gallery images on memory-constrained phones. */
internal fun calculatePhotoPreviewSampleSize(
    width: Int,
    height: Int,
    maxDimension: Int = 1600
): Int {
    if (width <= 0 || height <= 0) return 1
    val limit = maxDimension.coerceAtLeast(1)
    var sampleSize = 1
    while (width / sampleSize > limit || height / sampleSize > limit) {
        sampleSize *= 2
    }
    return sampleSize
}

internal fun decodePhotoPreview(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsDecoded = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
    }.isSuccess
    if (!boundsDecoded || bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = BitmapFactory.Options().apply {
        inSampleSize = calculatePhotoPreviewSampleSize(bounds.outWidth, bounds.outHeight)
    }
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }.getOrNull()
}


/** Removes a camera cache file only when capture was cancelled or failed. */
internal fun discardCancelledCameraPhoto(success: Boolean, file: File?): Boolean {
    if (success || file == null) return false
    return runCatching { file.delete() }.getOrDefault(false)
}
