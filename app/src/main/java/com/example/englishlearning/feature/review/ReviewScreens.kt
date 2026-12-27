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
internal fun MyPage(
    completed: Int, favorites: Int, unfamiliar: Int, history: Int, mistakes: Int,
    onReview: () -> Unit, onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(22.dp)) {
        Text("‹  返回", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text("我的学习", fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp, bottom = 18.dp))
        Text("已完成课程：$completed 节", fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
        Text("学习过的课程：$history 节", color = Muted, modifier = Modifier.padding(bottom = 5.dp))
        Text("收藏内容：$favorites 条", color = Muted, modifier = Modifier.padding(bottom = 5.dp))
        Text("不熟悉内容：$unfamiliar 条", color = Muted, modifier = Modifier.padding(bottom = 5.dp))
        Text("待复习错题：$mistakes 道", color = Muted, modifier = Modifier.padding(bottom = 20.dp))
        Button(onClick = onReview, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Text("打开学习记录与复习清单")
        }
        Text("学习记录保存在本机，无需注册账号。", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp))
    }
}

@Composable
internal fun ReviewPage(
    allLessons: List<Lesson>, progress: LearningProgressRepository,
    onLesson: (Lesson) -> Unit, onBack: () -> Unit
) {
    var mode by remember { mutableStateOf("unfamiliar") }
    val unfamiliarKeys = progress.ids(ProgressCollection.UNFAMILIAR)
    val favoriteKeys = progress.ids(ProgressCollection.FAVORITES)
    val mistakeKeys = progress.ids(ProgressCollection.MISTAKES)
    val historyKeys = progress.ids(ProgressCollection.HISTORY)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp)) {
        Text("‹  返回我的", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text("学习记录与复习", fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp)) {
            FilterChip(selected = mode == "unfamiliar", onClick = { mode = "unfamiliar" }, label = { Text("不熟悉") })
            FilterChip(selected = mode == "favorites", onClick = { mode = "favorites" }, label = { Text("收藏") })
            FilterChip(selected = mode == "mistakes", onClick = { mode = "mistakes" }, label = { Text("错题") })
            FilterChip(selected = mode == "history", onClick = { mode = "history" }, label = { Text("学过") })
        }
        when (mode) {
            "mistakes" -> {
                val lessonIds = mistakeKeys.mapNotNull { it.substringBefore("#").takeIf(String::isNotBlank) }.toSet()
                val matches = allLessons.filter { it.id in lessonIds }
                if (matches.isEmpty()) Text("目前没有待复习错题。", color = Muted, modifier = Modifier.padding(vertical = 18.dp))
                matches.forEach { lesson ->
                    Column(Modifier.fillMaxWidth().clickable { onLesson(lesson) }.padding(vertical = 12.dp)) {
                        Text(lesson.title, fontWeight = FontWeight.SemiBold)
                        Text("有 ${mistakeKeys.count { it.startsWith("${lesson.id}#") }} 道题待复习", color = Muted, fontSize = 12.sp)
                    }
                    HorizontalDivider(color = Color(0xFFF0F0F0))
                }
            }
            "history" -> {
                val matches = allLessons.filter { it.id in historyKeys }
                if (matches.isEmpty()) Text("还没有学习记录。", color = Muted, modifier = Modifier.padding(vertical = 18.dp))
                matches.forEach { lesson ->
                    Column(Modifier.fillMaxWidth().clickable { onLesson(lesson) }.padding(vertical = 12.dp)) {
                        Text(lesson.title, fontWeight = FontWeight.SemiBold)
                        Text("已学习", color = Muted, fontSize = 12.sp)
                    }
                    HorizontalDivider(color = Color(0xFFF0F0F0))
                }
            }
            else -> {
                val keys = if (mode == "unfamiliar") unfamiliarKeys else favoriteKeys
                val matches = allLessons.flatMap { lesson ->
                    lesson.items.mapIndexedNotNull { index, item ->
                        val key = "${lesson.id}-$index"
                        if (key in keys) Triple(lesson, item, key) else null
                    }
                }
                if (matches.isEmpty()) {
                    Text(if (mode == "unfamiliar") "还没有标记不熟悉的内容。" else "还没有收藏内容。",
                        color = Muted, modifier = Modifier.padding(vertical = 18.dp))
                } else {
                    matches.forEach { (lesson, item, _) ->
                        Column(Modifier.fillMaxWidth().clickable { onLesson(lesson) }.padding(vertical = 12.dp)) {
                            Text(item.symbol.ifBlank { item.name }, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                            Text(lesson.title, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                            if (item.translation.isNotBlank()) Text(item.translation, color = Muted, fontSize = 13.sp)
                        }
                        HorizontalDivider(color = Color(0xFFF0F0F0))
                    }
                }
            }
        }
    }
}
