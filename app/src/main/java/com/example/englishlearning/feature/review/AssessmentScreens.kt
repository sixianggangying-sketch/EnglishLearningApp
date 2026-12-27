package com.example.englishlearning

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AssessmentType { UNIT, STAGE }
internal data class AssessmentQuestion(
    val lessonId: String,
    val lessonTitle: String,
    val sourceIndex: Int,
    val practice: Practice
)
internal data class AssessmentScore(val total: Int, val correct: Int) {
    val incorrect: Int get() = total - correct
    val percent: Int get() = if (total == 0) 0 else correct * 100 / total
}

/** Builds assessments exclusively from lessons already marked complete. */
internal object AssessmentEngine {
    fun questions(
        lessons: List<Lesson>,
        completedIds: Set<String>,
        type: AssessmentType,
        lessonId: String? = null
    ): List<AssessmentQuestion> {
        val eligible = lessons.filter { it.id in completedIds }
            .filter { type != AssessmentType.UNIT || it.id == lessonId }
        return eligible.flatMap { lesson ->
            lesson.practices.mapIndexed { index, practice ->
                AssessmentQuestion(lesson.id, lesson.title, index, practice)
            }
        }
    }

    fun score(questions: List<AssessmentQuestion>, answers: Map<Int, String>): AssessmentScore =
        AssessmentScore(questions.size, questions.indices.count { index ->
            answers[index] == questions[index].practice.answer
        })

    /** Resolve saved lesson/question keys into the original questions for targeted review. */
    fun mistakeQuestions(lessons: List<Lesson>, mistakeKeys: Set<String>): List<AssessmentQuestion> =
        lessons.flatMap { lesson ->
            lesson.practices.mapIndexedNotNull { index, practice ->
                if ("${lesson.id}#$index" in mistakeKeys) {
                    AssessmentQuestion(lesson.id, lesson.title, index, practice)
                } else null
            }
        }
}

@Composable
internal fun AssessmentPage(
    type: AssessmentType,
    lessons: List<Lesson>,
    progress: LearningProgressRepository,
    onBack: () -> Unit
) {
    val completedIds = progress.ids(ProgressCollection.COMPLETED)
    val eligibleLessons = lessons.filter { it.id in completedIds && it.practices.isNotEmpty() }
    var selectedLessonId by remember(type) { mutableStateOf<String?>(null) }
    var questions by remember(type) { mutableStateOf(emptyList<AssessmentQuestion>()) }
    var answers by remember(type) { mutableStateOf(emptyMap<Int, String>()) }
    var current by remember(type) { mutableIntStateOf(0) }
    var submitted by remember(type) { mutableStateOf(false) }
    val title = if (type == AssessmentType.UNIT) "单元测试" else "阶段测试"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 12.dp)) {
        Text("‹ 返回我的", color = Accent, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))

        val recentAttempts = progress.assessmentAttempts().take(5)
        if (recentAttempts.isNotEmpty() && questions.isEmpty() && !submitted) {
            Text("最近测试记录", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
            recentAttempts.forEach { attempt ->
                val attemptType = if (attempt.type == AssessmentType.UNIT.name) "单元测试" else "阶段测试"
                val dateText = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                    .format(Date(attempt.timestampMillis))
                Row(Modifier.fillMaxWidth().padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(attemptType, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(dateText, color = Muted, fontSize = 11.sp)
                    }
                    Text("${attempt.percent}%  ·  ${attempt.correct}/${attempt.total}",
                        color = Accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                HorizontalDivider(color = PaleBlue)
            }
        }

        if (questions.isEmpty() && !submitted) {
            if (eligibleLessons.isEmpty()) {
                Text("完成包含练习题的课程后，这里才会提供测试。", color = Muted, modifier = Modifier.padding(top = 18.dp))
            } else if (type == AssessmentType.UNIT && selectedLessonId == null) {
                Text("选择一个已经学完的单元开始测试。", color = Muted, fontSize = 14.sp)
                eligibleLessons.forEach { lesson ->
                    Row(Modifier.fillMaxWidth().clickable { selectedLessonId = lesson.id }
                        .padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(lesson.title, fontWeight = FontWeight.SemiBold)
                            Text("${lesson.practices.size} 道题", color = Muted, fontSize = 12.sp)
                        }
                        Text("›", color = Muted, fontSize = 22.sp)
                    }
                    HorizontalDivider(color = PaleBlue)
                }
            } else {
                val built = AssessmentEngine.questions(lessons, completedIds, type, selectedLessonId)
                if (built.isEmpty()) {
                    Text("已学课程中暂时没有可用题目。", color = Muted, modifier = Modifier.padding(top = 18.dp))
                } else {
                    Text(if (type == AssessmentType.STAGE) "本次测试覆盖全部已学完且有练习题的课程。" else "本单元共 ${built.size} 道题。",
                        color = Muted, fontSize = 13.sp)
                    Button(onClick = { questions = built; answers = emptyMap(); current = 0 }) {
                        Text("开始测试")
                    }
                }
            }
        } else if (submitted) {
            val score = AssessmentEngine.score(questions, answers)
            Text("测试完成", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            Text("${score.percent}%", fontSize = 42.sp, fontWeight = FontWeight.Bold, color = Accent,
                modifier = Modifier.padding(top = 14.dp))
            Text("答对 ${score.correct} 题 · 答错 ${score.incorrect} 题 · 共 ${score.total} 题", color = Muted)
            questions.forEachIndexed { index, question ->
                val right = answers[index] == question.practice.answer
                Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                    Text("${index + 1}. ${question.practice.question}", fontWeight = FontWeight.Medium)
                    Text(if (right) "回答正确" else "正确答案：${question.practice.answer}",
                        color = if (right) Accent else MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    if (!right && question.practice.explanation.isNotBlank())
                        Text(question.practice.explanation, color = Muted, fontSize = 12.sp)
                }
            }
            Button(onClick = onBack, modifier = Modifier.padding(top = 20.dp, bottom = 24.dp)) { Text("返回我的") }
        } else {
            val question = questions[current]
            Text("第 ${current + 1} / ${questions.size} 题", color = Muted, fontSize = 13.sp)
            Text(question.lessonTitle, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            Text(question.practice.question, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(vertical = 18.dp))
            question.practice.options.forEach { option ->
                Row(Modifier.fillMaxWidth().clickable { answers = answers + (current to option) }
                    .padding(vertical = 11.dp)) {
                    RadioButton(selected = answers[current] == option, onClick = { answers = answers + (current to option) })
                    Text(option, modifier = Modifier.padding(start = 8.dp, top = 12.dp))
                }
                HorizontalDivider(color = PaleBlue)
            }
            Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = { current-- }, enabled = current > 0) { Text("上一题") }
                if (current < questions.lastIndex) {
                    Button(onClick = { current++ }) { Text("下一题") }
                } else {
                    Button(onClick = {
                        val score = AssessmentEngine.score(questions, answers)
                        questions.withIndex().groupBy { it.value.lessonId }.forEach { (id, indexedQuestions) ->
                            val correctIndexes = indexedQuestions
                                .filter { (globalIndex, question) -> answers[globalIndex] == question.practice.answer }
                                .map { (_, question) -> question.sourceIndex }
                                .toSet()
                            val sourceQuestionCount = lessons.firstOrNull { it.id == id }?.practices?.size ?: 0
                            progress.recordAssessmentMistakes(id, correctIndexes, sourceQuestionCount)
                        }
                        progress.recordAssessmentAttempt(type.name, score.total, score.correct)
                        submitted = true
                    }, enabled = answers.size == questions.size) { Text("交卷") }
                }
            }
        }
    }
}
