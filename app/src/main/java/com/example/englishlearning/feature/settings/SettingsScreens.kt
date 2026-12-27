package com.example.englishlearning

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

@Composable
internal fun SettingsPage(onAbout: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text("‹  返回我的", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text("设置", fontSize = 27.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 22.dp))
        Column(Modifier.fillMaxWidth().background(Color(0xFFF8F9FB), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp)) {
            SettingsRow("语言服务", "查看翻译、语音识别与语音朗读实际使用的引擎", "查看详情", onAbout)
            HorizontalDivider(color = Color(0xFFE9EDF2))
            SettingsRow("界面语言", "简体中文", "当前语言")
            HorizontalDivider(color = Color(0xFFE9EDF2))
            SettingsRow("学习提醒", "提醒功能暂未开放", "暂未开放")
            HorizontalDivider(color = Color(0xFFE9EDF2))
            SettingsRow("数据与缓存", "学习记录保存在本机", "应用信息", onAbout)
            HorizontalDivider(color = Color(0xFFE9EDF2))
            SettingsRow("关于", "版本号、构建编号与语言服务信息", "查看详情", onAbout)
        }
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String, detail: String, onClick: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(subtitle, fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 4.dp))
        }
        Text(detail, color = Muted, fontSize = 12.sp)
        Text("›", color = Muted, fontSize = 22.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
internal fun AboutPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val packageInfo = remember {
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            else context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
    }
    val versionName = packageInfo?.versionName ?: "未知"
    val versionCode = packageInfo?.let {
        if (Build.VERSION.SDK_INT >= 28) it.longVersionCode.toString() else it.versionCode.toString()
    } ?: "未知"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text("‹  返回设置", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Column(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("A 文", color = Accent, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Text("英语学习助手", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            Text("版本 $versionName  ·  Build $versionCode", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Column(Modifier.fillMaxWidth().background(Color(0xFFF8F9FB), RoundedCornerShape(16.dp)).padding(16.dp)) {
            AboutRow("翻译引擎", "Google ML Kit 设备端翻译")
            HorizontalDivider(color = Color(0xFFE9EDF2))
            AboutRow("翻译模型状态", "按需下载到本机；实际可用状态以设备为准")
            HorizontalDivider(color = Color(0xFFE9EDF2))
            AboutRow("语音识别", "Android 系统 SpeechRecognizer")
            HorizontalDivider(color = Color(0xFFE9EDF2))
            AboutRow("语音合成", "Android 系统 TextToSpeech")
            HorizontalDivider(color = Color(0xFFE9EDF2))
            AboutRow("生成式 AI 模型", "当前版本未接入 GPT 等云端大语言模型")
            HorizontalDivider(color = Color(0xFFE9EDF2))
            AboutRow("模型连接状态", "引擎类型如上；运行状态由各服务实际反馈")
        }
        Text("应用介绍", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 22.dp))
        Text("用于英语课程学习、练习、文字翻译、拍照翻译和实时语音翻译。", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 7.dp, bottom = 30.dp))
    }
}

@Composable
private fun AboutRow(title: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}
