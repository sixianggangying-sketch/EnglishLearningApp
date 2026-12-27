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
internal fun CoursePage(title: String, lessons: List<Lesson>, completed: List<String>,
                       onLesson: (Lesson) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp)) {
        Text("‹  返回", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text(title, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        Text("选择课程开始学习，完成状态会自动保存在本机。", color = Muted, fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 18.dp))
        if (lessons.isEmpty()) Text("课程内容暂时无法读取，请稍后重试。", color = Muted)
        lessons.forEachIndexed { index, lesson ->
            Row(Modifier.fillMaxWidth().clickable { onLesson(lesson) }.padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).background(if (lesson.id in completed) PaleBlue else Color(0xFFF3F4F6), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text(if (lesson.id in completed) "✓" else "${index + 1}", color = Accent, fontWeight = FontWeight.SemiBold)
                }
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    Text(lesson.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Ink)
                    Text(lesson.goal, fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 4.dp))
                }
                Text("›", color = Muted, fontSize = 24.sp)
            }
            HorizontalDivider(color = Color(0xFFF0F0F0))
        }
    }
}
