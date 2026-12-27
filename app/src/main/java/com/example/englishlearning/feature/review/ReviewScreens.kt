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
import java.time.LocalDate

@Composable
internal fun MyPage(completed: Int, favorites: Int, unfamiliar: Int, history: Int, mistakes: Int, progress: LearningProgressRepository, allLessons: List<Lesson>, onReview: () -> Unit, onTaskLesson: (String) -> Unit, onTaskReview: () -> Unit, onBack: () -> Unit) {
    val dueCount = progress.dueMemoryItems(allLessons).size
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text("我的", fontSize = 27.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 22.dp))
        Column(Modifier.fillMaxWidth().background(Color(0xFFF8F9FB), RoundedCornerShape(16.dp)).padding(16.dp)) {
            Text("学习概况", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                ProfileMetric("完成课程", completed.toString(), "节")
                ProfileMetric("收藏内容", favorites.toString(), "项")
                ProfileMetric("待复习", dueCount.toString(), "项")
            }
        }
        Spacer(Modifier.height(14.dp))
        ProfileAction("学习复习", "今日任务、收藏、不熟悉内容与错题", dueCount.toString() + " 项待复习 · " + unfamiliar + " 项不熟悉", onReview)
        Spacer(Modifier.height(14.dp))
        ProfileAction("学习记录", "查看已经学习过的课程", history.toString() + " 节已学习 · " + mistakes + " 道错题", onReview)
        Text("学习数据仅根据本机实际记录显示。", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 18.dp, bottom = 20.dp))
    }
}

@Composable
private fun ProfileMetric(label: String, value: String, unit: String) {
    Column {
        Text(label, color = Muted, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 5.dp)) {
            Text(value, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(unit, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(start = 3.dp, bottom = 3.dp))
        }
    }
}

@Composable
private fun ProfileAction(title: String, subtitle: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFF7F8FA), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(subtitle, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
            Text(detail, color = Accent, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        }
        Text("›", color = Muted, fontSize = 25.sp)
    }
}

@Composable
internal fun ReviewPage(
    allLessons: List<Lesson>, progress: LearningProgressRepository,
    onLesson: (Lesson) -> Unit, onBack: () -> Unit
) {
    var mode by remember { mutableStateOf("memory") }
    var memoryRefresh by remember { mutableIntStateOf(0) }
    val unfamiliarKeys = progress.ids(ProgressCollection.UNFAMILIAR)
    val favoriteKeys = progress.ids(ProgressCollection.FAVORITES)
    val mistakeKeys = progress.ids(ProgressCollection.MISTAKES)
    val historyKeys = progress.ids(ProgressCollection.HISTORY)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp)) {
        Text("‹  返回我的", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text("学习复习", fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 16.dp))
        val dailyTasks = progress.dailyTasks(allLessons, LocalDate.now())
        if (dailyTasks.isNotEmpty()) {
            Text("今日任务", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 6.dp))
            dailyTasks.forEach { task ->
                Row(Modifier.fillMaxWidth().clickable { if (task.kind == DailyTaskKind.REVIEW) mode = "memory" else onLesson(allLessons.firstOrNull { it.id == task.lessonId } ?: return@clickable) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (task.completed) "✓" else "○", color = if (task.completed) Accent else Muted, fontSize = 18.sp)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) { Text(task.title, fontWeight = FontWeight.Medium); Text(task.description, color = Muted, fontSize = 12.sp) }
                    Text(if (task.completed) "已完成" else "›", color = if (task.completed) Accent else Muted)
                }
                HorizontalDivider(color = Color(0xFFF0F0F0))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp)) {
            FilterChip(selected = mode == "memory", onClick = { mode = "memory" }, label = { Text("记忆复习") })
            FilterChip(selected = mode == "unfamiliar", onClick = { mode = "unfamiliar" }, label = { Text("不熟悉") })
            FilterChip(selected = mode == "favorites", onClick = { mode = "favorites" }, label = { Text("收藏") })
            FilterChip(selected = mode == "mistakes", onClick = { mode = "mistakes" }, label = { Text("错题") })
            FilterChip(selected = mode == "history", onClick = { mode = "history" }, label = { Text("学过") })
        }
        when (mode) {
            "memory" -> {
                val dueItems = remember(progress, allLessons, memoryRefresh) { progress.dueMemoryItems(allLessons) }
                if (dueItems.isEmpty()) {
                    Text("今天没有到期的记忆内容。标记不熟悉的单词后，会自动加入复习计划。",
                        color = Muted, modifier = Modifier.padding(vertical = 18.dp))
                } else dueItems.forEach { entry ->
                    Column(Modifier.fillMaxWidth().background(Color(0xFFF7F8FA), RoundedCornerShape(14.dp)).padding(14.dp)) {
                        Text(entry.item.symbol.ifBlank { entry.item.name }, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Text(entry.item.translation, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                        Text(entry.lesson.title, color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { progress.recordMemoryRecall(entry.key, false); if (progress.dueMemoryItems(allLessons).isEmpty()) progress.markDailyMemoryReviewCompleted(); memoryRefresh++ }) { Text("还不熟") }
                            Button(onClick = { progress.recordMemoryRecall(entry.key, true); if (progress.dueMemoryItems(allLessons).isEmpty()) progress.markDailyMemoryReviewCompleted(); memoryRefresh++ }) { Text("已经记住") }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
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
