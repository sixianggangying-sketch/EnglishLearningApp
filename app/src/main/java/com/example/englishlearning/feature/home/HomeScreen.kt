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
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Mic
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
internal fun HomePage(
    beginnerCount: Int, dailyCount: Int, beginnerDone: Int, dailyDone: Int,
    onText: () -> Unit, onCamera: () -> Unit, onBeginner: () -> Unit,
    onDaily: () -> Unit, onVoice: () -> Unit, onMe: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 30.dp), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onText) { Icon(Icons.Outlined.Translate, "文字翻译", tint = Ink) }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onCamera) { Icon(Icons.Outlined.CameraAlt, "拍照翻译", tint = Ink) }
        }
        Text("开始学习", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("选择一条适合自己的学习路线", color = Muted, fontSize = 14.sp,
            modifier = Modifier.padding(top = 7.dp, bottom = 22.dp))
        CourseCard("零基础系统学习", "从字母、发音开始，循序渐进学英语", "已完成 $beginnerDone / $beginnerCount 节", onBeginner)
        Spacer(Modifier.height(14.dp))
        CourseCard("日常及旅游英语", "从问候开始，学习真实生活中的表达", "已完成 $dailyDone / $dailyCount 节", onDaily)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround) {
            IconButton(onClick = {}) { Icon(Icons.Outlined.Home, "首页", tint = Accent, modifier = Modifier.size(25.dp)) }
            IconButton(onClick = onVoice) { Icon(Icons.Outlined.Mic, "实时语音翻译", tint = Muted, modifier = Modifier.size(27.dp)) }
            IconButton(onClick = onMe) { Icon(Icons.Outlined.Person, "我的", tint = Muted, modifier = Modifier.size(25.dp)) }
        }
    }
}

@Composable
private fun CourseCard(title: String, subtitle: String, hint: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color(0xFFF8F9FB), RoundedCornerShape(20.dp))
        .clickable(onClick = onClick).padding(20.dp)) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Text(subtitle, fontSize = 14.sp, color = Muted, modifier = Modifier.padding(top = 8.dp))
        Text(hint, fontSize = 13.sp, color = Accent, modifier = Modifier.padding(top = 17.dp))
    }
}
