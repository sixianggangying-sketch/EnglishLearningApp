package com.example.englishlearning

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

internal val Ink = Color(0xFF171717)
internal val Muted = Color(0xFF858585)
internal val Accent = Color(0xFF4A90E2)
internal val PaleBlue = Color(0xFFEAF3FF)
internal val Canvas = Color(0xFFFFFFFF)

@Composable
private fun EnglishLearningApp(
    beginner: List<Lesson>,
    dailyTravel: List<Lesson>,
    progress: LearningProgressRepository
) {
    var route by remember { mutableStateOf<AppRoute>(AppRoute.Home) }
    val completed = remember(progress) {
        mutableStateListOf<String>().apply { addAll(progress.ids(ProgressCollection.COMPLETED)) }
    }
    val allLessons = remember(beginner, dailyTravel) { beginner + dailyTravel }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Accent,
            background = Canvas,
            surface = Canvas,
            onBackground = Ink,
            onSurface = Ink
        )
    ) {
        Surface(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            color = Canvas
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (val destination = route) {
                AppRoute.Home -> HomePage(
                    beginnerCount = beginner.size,
                    dailyCount = dailyTravel.size,
                    beginnerDone = beginner.count { it.id in completed },
                    dailyDone = dailyTravel.count { it.id in completed },
                    onText = { route = AppRoute.TextTranslation },
                    onCamera = { route = AppRoute.PhotoTranslation },
                    onBeginner = { route = AppRoute.Course(CourseKind.BEGINNER) },
                    onDaily = { route = AppRoute.Course(CourseKind.DAILY_TRAVEL) },
                )
                AppRoute.TextTranslation -> OfflineTranslatorPage(onBack = { route = AppRoute.Home })
                AppRoute.PhotoTranslation -> PhotoTranslatorPage(onBack = { route = AppRoute.Home })
                AppRoute.VoiceTranslation -> LiveVoiceTranslatorPage(onBack = { route = AppRoute.Home })
                is AppRoute.Course -> {
                    val lessons = lessonsForCourse(destination.kind, beginner, dailyTravel)
                    CoursePage(
                        if (destination.kind == CourseKind.BEGINNER) "零基础系统学习" else "日常及旅游英语",
                        lessons,
                        completed,
                        { lesson -> route = AppRoute.Lesson(lesson.id, destination.kind) },
                        { route = AppRoute.Home }
                    )
                }
                is AppRoute.Lesson -> {
                    val lesson = allLessons.firstOrNull { it.id == destination.lessonId }
                    if (lesson == null) {
                        route = AppRoute.Course(destination.returnTo)
                    } else {
                        StudySessionTracker(progress)
                        LessonDetailPage(
                            lesson,
                            lesson.id in completed,
                            progress,
                            {
                                if (lesson.id !in completed) completed.add(lesson.id)
                                progress.markLessonCompleted(lesson.id)
                            },
                            { route = if (destination.practiceOnly) AppRoute.Profile else AppRoute.Course(destination.returnTo) },
                            destination.practiceOnly
                        )
                    }
                }
                is AppRoute.Assessment -> AssessmentPage(destination.type, allLessons, progress) { route = AppRoute.Profile }
                AppRoute.Review -> ReviewPage(
                    allLessons,
                    progress,
                    { lesson ->
                        val kind = if (beginner.any { it.id == lesson.id }) CourseKind.BEGINNER else CourseKind.DAILY_TRAVEL
                        route = AppRoute.Lesson(lesson.id, kind)
                    },
                    { route = AppRoute.Profile }
                )
                AppRoute.Settings -> SettingsPage(
                    onAbout = { route = AppRoute.About },
                    onBack = { route = AppRoute.Profile }
                )
                AppRoute.About -> AboutPage(onBack = { route = AppRoute.Settings })
                AppRoute.Profile -> MyPage(
                    completed.size,
                    progress.count(ProgressCollection.FAVORITES),
                    progress.count(ProgressCollection.UNFAMILIAR),
                    progress.count(ProgressCollection.HISTORY),
                    progress.count(ProgressCollection.MISTAKES),
                    progress,
                    allLessons,
                    { route = AppRoute.Review },
                    { type -> route = AppRoute.Assessment(type) },
                    { lessonId ->
                        val kind = if (beginner.any { it.id == lessonId }) CourseKind.BEGINNER else CourseKind.DAILY_TRAVEL
                        route = AppRoute.Lesson(lessonId, kind, practiceOnly = true)
                    },
                    { route = AppRoute.Review },
                    { route = AppRoute.Home },
                    { route = AppRoute.Settings }
                )
                    }
                }
                PrimaryNavigationBar(
                    selectedTab = selectedPrimaryTab(route),
                    onSelect = { route = primaryTabDestination(it) }
                )
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val beginner = loadLessons(this, "beginner.json")
        val dailyTravel = loadLessons(this, "daily_travel.json")
        val progress = LearningProgressRepository(
            getSharedPreferences("learning_progress", Context.MODE_PRIVATE)
        )
        setContent { EnglishLearningApp(beginner, dailyTravel, progress) }
    }
}


@Composable
private fun PrimaryNavigationBar(selectedTab: PrimaryTab?, onSelect: (PrimaryTab) -> Unit) {
    Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround) {
        PrimaryNavigationItem("首页", PrimaryTab.HOME, selectedTab, onSelect)
        IconButton(onClick = { onSelect(PrimaryTab.VOICE) }) {
            Icon(Icons.Outlined.Mic, contentDescription = "实时对话翻译",
                tint = if (selectedTab == PrimaryTab.VOICE) Accent else Muted, modifier = Modifier.size(27.dp))
        }
        PrimaryNavigationItem("我的", PrimaryTab.PROFILE, selectedTab, onSelect)
    }
}

@Composable
private fun PrimaryNavigationItem(label: String, tab: PrimaryTab, selectedTab: PrimaryTab?,
                                  onSelect: (PrimaryTab) -> Unit) {
    IconButton(onClick = { onSelect(tab) }) {
        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            val tint = if (selectedTab == tab) Accent else Muted
            Icon(imageVector = if (tab == PrimaryTab.HOME) Icons.Outlined.Home else Icons.Outlined.Person,
                contentDescription = label, tint = tint, modifier = Modifier.size(23.dp))
            androidx.compose.material3.Text(label, fontSize = 10.sp, color = tint)
        }
    }
}
