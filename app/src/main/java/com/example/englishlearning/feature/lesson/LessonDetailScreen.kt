package com.example.englishlearning

import android.content.Context
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
internal fun LessonDetailPage(
    lesson: Lesson, isCompleted: Boolean, progress: LearningProgressRepository,
    onComplete: () -> Unit, onBack: () -> Unit, practiceOnly: Boolean = false
) {
    val context = LocalContext.current
    val savedFavorites = remember(lesson.id) {
        mutableStateListOf<String>().apply {
            addAll(progress.ids(ProgressCollection.FAVORITES))
        }
    }
    val savedUnfamiliar = remember(lesson.id) {
        mutableStateListOf<String>().apply {
            addAll(progress.ids(ProgressCollection.UNFAMILIAR))
        }
    }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsMessage by remember { mutableStateOf("正在准备系统英语发音…") }
    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = ttsRef.value?.setLanguage(Locale.US) ?: TextToSpeech.ERROR
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED &&
                    result != TextToSpeech.ERROR
                ttsMessage = if (ttsReady) "可使用手机系统英语语音朗读" else "手机暂未安装可用的英语语音数据"
            } else {
                ttsMessage = "手机系统语音服务暂不可用"
            }
        }
    }
    SideEffect { ttsRef.value = tts }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }
    val answers = remember(lesson.id) { mutableStateMapOf<Int, String>() }
    var submitted by remember(lesson.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp)) {
        Text("‹  返回课程", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text(lesson.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
        if (!practiceOnly) Text(lesson.goal, color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 9.dp, bottom = 20.dp))
        if (!practiceOnly) lesson.items.forEachIndexed { itemIndex, item ->
            val itemKey = "${lesson.id}-$itemIndex"
            val favorite = itemKey in savedFavorites
            val unfamiliar = itemKey in savedUnfamiliar
            Column(Modifier.fillMaxWidth().padding(bottom = 15.dp).background(Color(0xFFF8F9FB), RoundedCornerShape(16.dp)).padding(16.dp)) {
                Text(item.symbol.ifBlank { item.name }, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
                if (item.ipa.isNotBlank()) Text("音标  ${item.ipa}", color = Accent, fontSize = 16.sp,
                    fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
                if (item.hint.isNotBlank()) Text("中文发音辅助：${item.hint}", color = Muted, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 5.dp))
                if (item.pronunciationNote.isNotBlank()) Text(item.pronunciationNote, color = Muted,
                    fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
                if (item.note.isNotBlank()) Text(item.note, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 7.dp))
                if (item.example.isNotBlank()) Text(item.example, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp))
                if (item.translation.isNotBlank()) Text(item.translation, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp))
                val spokenText = item.symbol.ifBlank { item.example.substringBefore("：") }
                if (spokenText.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        IconButton(
                            onClick = {
                                if (ttsReady) tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "lesson-${lesson.id}")
                            },
                            enabled = ttsReady
                        ) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = "播放英语发音",
                                tint = if (ttsReady) Accent else Muted)
                        }
                        Text(if (ttsReady) "点击听标准英语发音" else ttsMessage, color = Muted, fontSize = 12.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        if (favorite) "★ 已收藏" else "☆ 收藏",
                        color = if (favorite) Accent else Muted,
                        modifier = Modifier.clickable {
                            if (favorite) savedFavorites.remove(itemKey) else savedFavorites.add(itemKey)
                            progress.replace(ProgressCollection.FAVORITES, savedFavorites.toSet())
                        }.padding(vertical = 5.dp)
                    )
                    Text(
                        if (unfamiliar) "✓ 标记为不熟悉" else "标记为不熟悉",
                        color = if (unfamiliar) Accent else Muted,
                        modifier = Modifier.clickable {
                            if (unfamiliar) savedUnfamiliar.remove(itemKey) else savedUnfamiliar.add(itemKey)
                            progress.replace(ProgressCollection.UNFAMILIAR, savedUnfamiliar.toSet())
                            progress.setMemoryItemActive(itemKey, !unfamiliar)
                        }.padding(vertical = 5.dp)
                    )
                }
            }
        }
        if (lesson.practices.isNotEmpty()) {
            Text("小测验", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
            lesson.practices.forEachIndexed { index, practice ->
                Text("${index + 1}. ${practice.question}", fontWeight = FontWeight.Medium)
                practice.options.forEach { option ->
                    Row(Modifier.fillMaxWidth().clickable { if (!submitted) answers[index] = option }
                        .padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = answers[index] == option, onClick = { if (!submitted) answers[index] = option })
                        Text(option, modifier = Modifier.padding(start = 6.dp))
                    }
                }
                if (submitted) Text(
                    if (answers[index] == practice.answer) "回答正确。" else "正确答案：${practice.answer}。${practice.explanation}",
                    color = if (answers[index] == practice.answer) Color(0xFF25834A) else Muted,
                    fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp)
                )
            }
            Button(onClick = {
                submitted = true
                val correctIndexes = lesson.practices.indices.filterTo(mutableSetOf()) {
                    answers[it] == lesson.practices[it].answer
                }
                progress.recordMistakes(lesson.id, correctIndexes, lesson.practices.size)
                if (lesson.practices.indices.all { answers[it] == lesson.practices[it].answer }) {
                    progress.markDailyPracticeCompleted(lesson.id)
                    onComplete()
                }
            },
                enabled = answers.size == lesson.practices.size && !submitted,
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("提交答案") }
            if (submitted && lesson.practices.indices.any { answers[it] != lesson.practices[it].answer }) {
                OutlinedButton(
                    onClick = { answers.clear(); submitted = false },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("重新练习") }
            }
        } else if (!practiceOnly) {
            Button(onClick = onComplete, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("标记本课已完成") }
        }
        if (isCompleted || (submitted && lesson.practices.isNotEmpty() && lesson.practices.indices.all { answers[it] == lesson.practices[it].answer }))
            Text("本课已完成", color = Accent, modifier = Modifier.padding(top = 12.dp))
        if (!practiceOnly && lesson.review.isNotBlank()) Text("课后复习：${lesson.review}", color = Muted, fontSize = 13.sp,
            modifier = Modifier.padding(top = 20.dp, bottom = 30.dp))
    }
}
