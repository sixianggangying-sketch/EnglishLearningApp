package com.example.englishlearning

import android.content.SharedPreferences
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Stable, typed names for locally persisted learning collections. */
enum class ProgressCollection(internal val preferenceKey: String) {
    COMPLETED("completed"),
    FAVORITES("favorites"),
    UNFAMILIAR("unfamiliar"),
    HISTORY("history"),
    MISTAKES("mistakes")
}

internal data class DailyStudySummary(val date: LocalDate, val minutes: Int)

internal enum class DailyTaskKind { LESSON, PRACTICE, REVIEW }
internal data class MemoryReviewItem(val key: String, val lesson: Lesson, val item: LessonItem, val dueDate: LocalDate)
internal data class DailyLearningTask(
    val id: String, val title: String, val description: String,
    val lessonId: String, val kind: DailyTaskKind, val completed: Boolean
)

internal data class AssessmentAttemptRecord(
    val timestampMillis: Long,
    val type: String,
    val total: Int,
    val correct: Int
) {
    val percent: Int get() = if (total <= 0) 0 else correct * 100 / total
}

/** Parse persisted attempt lines defensively and return newest-first records. */
internal fun parseAssessmentAttemptRecords(raw: String): List<AssessmentAttemptRecord> =
    raw.lineSequence().mapNotNull { line ->
        val parts = line.split("|")
        if (parts.size != 4) return@mapNotNull null
        val timestamp = parts[0].toLongOrNull() ?: return@mapNotNull null
        val total = parts[2].toIntOrNull() ?: return@mapNotNull null
        val correct = parts[3].toIntOrNull() ?: return@mapNotNull null
        if (timestamp <= 0L || total <= 0 || correct !in 0..total || parts[1].isBlank()) {
            null
        } else {
            AssessmentAttemptRecord(timestamp, parts[1], total, correct)
        }
    }.toList().asReversed()

/** Keep other lessons' mistakes while refreshing one lesson's submitted answers. */
internal fun updatedMistakeKeys(
    existing: Set<String>,
    lessonId: String,
    correctQuestionIndexes: Set<Int>,
    questionCount: Int
): Set<String> {
    if (lessonId.isBlank() || questionCount <= 0) return existing
    val updated = existing.toMutableSet()
    repeat(questionCount) { index ->
        val key = "$lessonId#$index"
        if (index in correctQuestionIndexes) updated.remove(key) else updated.add(key)
    }
    return updated
}

/**
 * Single persistence boundary for learning progress.
 * Existing collection keys remain unchanged so upgrades preserve saved data.
 * Study-time events are stored separately and are only written while a lesson
 * screen is in the foreground.
 */
internal class LearningProgressRepository(private val preferences: SharedPreferences) {
    private val dateFormat = DateTimeFormatter.ISO_LOCAL_DATE

    @Synchronized
    fun ids(collection: ProgressCollection): Set<String> =
        preferences.getStringSet(collection.preferenceKey, emptySet())?.toSet() ?: emptySet()

    @Synchronized
    fun replace(collection: ProgressCollection, values: Set<String>) {
        preferences.edit().putStringSet(collection.preferenceKey, values.toSet()).apply()
    }

    @Synchronized
    fun markLessonCompleted(lessonId: String) {
        if (lessonId.isBlank()) return
        val completed = ids(ProgressCollection.COMPLETED) + lessonId
        val history = ids(ProgressCollection.HISTORY) + lessonId
        preferences.edit()
            .putStringSet(ProgressCollection.COMPLETED.preferenceKey, completed)
            .putStringSet(ProgressCollection.HISTORY.preferenceKey, history)
            .putBoolean(dailyTaskKey(LocalDate.now(), lessonId, DailyTaskKind.LESSON), true)
            .apply()
    }

    /** Persist one stable daily plan so reopening the app never reshuffles tasks. */
    @Synchronized
    fun dailyTasks(lessons: List<Lesson>, date: LocalDate = LocalDate.now()): List<DailyLearningTask> {
        if (lessons.isEmpty()) return emptyList()
        val completedIds = ids(ProgressCollection.COMPLETED)
        val learnedLessons = lessons.filter { it.id in completedIds }
        val tasks = mutableListOf<DailyLearningTask>()

        // The My area is for homework and assessment, never for assigning new lessons.
        val examLessons = learnedLessons.filter { it.practices.isNotEmpty() }
        if (examLessons.isNotEmpty()) {
            val planKey = "daily_plan_exam_${date.format(dateFormat)}"
            val savedId = preferences.getString(planKey, null)
            val target = examLessons.firstOrNull { it.id == savedId } ?: examLessons.first()
            if (savedId != target.id) preferences.edit().putString(planKey, target.id).apply()
            tasks += DailyLearningTask(
                "${target.id}_practice", "已学课程练习", "${target.title} · ${target.practices.size} 道练习题",
                target.id, DailyTaskKind.PRACTICE,
                preferences.getBoolean(dailyTaskKey(date, target.id, DailyTaskKind.PRACTICE), false)
            )
        }

        val dueCount = dueMemoryItems(lessons, date).size
        val reviewDone = preferences.getBoolean("daily_memory_review_" + date.format(dateFormat), false)
        if (dueCount > 0 || reviewDone) {
            val reviewLessonId = learnedLessons.firstOrNull()?.id ?: lessons.first().id
            tasks += DailyLearningTask(
                "memory_review", "记忆复习",
                if (reviewDone) "今日到期内容已复习" else "$dueCount 项已学内容需要复习",
                reviewLessonId, DailyTaskKind.REVIEW, reviewDone
            )
        }
        return tasks
    }

    /** Start tracking only when a learner marks an item unfamiliar. */
    @Synchronized
    fun setMemoryItemActive(itemKey: String, active: Boolean, date: LocalDate = LocalDate.now()) {
        if (itemKey.isBlank()) return
        val activeKeys = preferences.getStringSet("memory_active", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (active) {
            // Do not reset an existing review schedule when the same item is
            // marked unfamiliar again from another screen.
            if (activeKeys.add(itemKey)) {
                preferences.edit().putStringSet("memory_active", activeKeys)
                    .putString("memory_due_$itemKey", date.format(dateFormat))
                    .putInt("memory_interval_$itemKey", 0).apply()
            }
        } else {
            activeKeys.remove(itemKey)
            preferences.edit().putStringSet("memory_active", activeKeys)
                .remove("memory_due_$itemKey").remove("memory_interval_$itemKey").apply()
        }
    }

    @Synchronized
    fun dueMemoryItems(lessons: List<Lesson>, date: LocalDate = LocalDate.now()): List<MemoryReviewItem> {
        val activeKeys = preferences.getStringSet("memory_active", emptySet())?.toSet() ?: emptySet()
        if (activeKeys.isEmpty()) return emptyList()
        val lessonById = lessons.associateBy { it.id }
        return activeKeys.mapNotNull { key ->
            val lessonId = key.substringBeforeLast("-")
            val index = key.substringAfterLast("-").toIntOrNull() ?: return@mapNotNull null
            val lesson = lessonById[lessonId] ?: return@mapNotNull null
            val item = lesson.items.getOrNull(index) ?: return@mapNotNull null
            val due = runCatching { LocalDate.parse(preferences.getString("memory_due_$key", null)) }.getOrNull()
                ?: date
            if (!due.isAfter(date)) MemoryReviewItem(key, lesson, item, due) else null
        }.sortedBy { it.dueDate }
    }

    @Synchronized
    fun markDailyMemoryReviewCompleted(date: LocalDate = LocalDate.now()) {
        preferences.edit().putBoolean("daily_memory_review_" + date.format(dateFormat), true).apply()
    }
    /** Lightweight spaced repetition: successful recall expands 1/3/7/14/30-day intervals. */
    @Synchronized
    fun recordMemoryRecall(itemKey: String, remembered: Boolean, date: LocalDate = LocalDate.now()) {
        if (itemKey.isBlank()) return
        val current = preferences.getInt("memory_interval_$itemKey", 0)
        val next = if (remembered) (current + 1).coerceAtMost(4) else 0
        val intervals = listOf(1L, 3L, 7L, 14L, 30L)
        // The first successful recall schedules 1 day; later successes move
        // to 3/7/14/30 days. A failed recall returns to the 1-day interval.
        val days = if (remembered) intervals[(next - 1).coerceAtLeast(0)] else intervals[0]
        preferences.edit()
            .putInt("memory_interval_$itemKey", next)
            .putString("memory_due_$itemKey", date.plusDays(days).format(dateFormat))
            .apply()
    }

    @Synchronized
    fun markDailyPracticeCompleted(lessonId: String, date: LocalDate = LocalDate.now()) {
        if (lessonId.isNotBlank()) preferences.edit()
            .putBoolean(dailyTaskKey(date, lessonId, DailyTaskKind.PRACTICE), true).apply()
    }

    private fun dailyTaskKey(date: LocalDate, lessonId: String, kind: DailyTaskKind): String =
        "daily_task_${date.format(dateFormat)}_${lessonId}_${kind.name.lowercase()}"


    @Synchronized
    fun recordMistakes(lessonId: String, correctQuestionIndexes: Set<Int>, questionCount: Int) {
        if (lessonId.isBlank() || questionCount <= 0) return
        val updated = updatedMistakeKeys(
            ids(ProgressCollection.MISTAKES), lessonId, correctQuestionIndexes, questionCount
        )
        replace(ProgressCollection.MISTAKES, updated)
    }

    /** Remove one mistake only after the learner answers that saved question correctly. */
    @Synchronized
    fun resolveMistake(lessonId: String, questionIndex: Int) {
        if (lessonId.isBlank() || questionIndex < 0) return
        val updated = ids(ProgressCollection.MISTAKES).toMutableSet()
        updated.remove("$lessonId#$questionIndex")
        replace(ProgressCollection.MISTAKES, updated)
    }

    /** Records assessment mistakes against the original lesson question indexes. */
    @Synchronized
    fun recordAssessmentMistakes(lessonId: String, correctQuestionIndexes: Set<Int>, questionCount: Int) {
        recordMistakes(lessonId, correctQuestionIndexes, questionCount)
    }

    /** Store real submitted attempts locally; no score is inferred from unfinished sessions. */
    @Synchronized
    fun recordAssessmentAttempt(type: String, total: Int, correct: Int) {
        if (total <= 0) return
        val key = "assessment_attempts"
        val entry = "${System.currentTimeMillis()}|${type}|${total}|${correct.coerceIn(0, total)}"
        val previous = preferences.getString(key, "").orEmpty()
        val updated = (if (previous.isBlank()) listOf(entry) else previous.split("\n") + entry).takeLast(200)
        preferences.edit().putString(key, updated.joinToString("\n")).apply()
    }

    /** Read valid persisted attempts newest-first; malformed legacy lines are ignored. */
    fun assessmentAttempts(): List<AssessmentAttemptRecord> =
        parseAssessmentAttemptRecords(preferences.getString("assessment_attempts", "").orEmpty())

    fun assessmentAttemptCount(): Int = assessmentAttempts().size

    fun assessmentAccuracyPercent(): Int {
        val attempts = assessmentAttempts()
        val total = attempts.sumOf { it.total }
        return if (total == 0) 0 else attempts.sumOf { it.correct } * 100 / total
    }

    /** Add foreground lesson time; short visits are accumulated rather than rounded away. */
    @Synchronized
    fun recordStudyDuration(durationMillis: Long, date: LocalDate = LocalDate.now()) {
        if (durationMillis <= 0L) return
        val dayKey = "study_day_${date.format(dateFormat)}"
        val previousDayMillis = preferences.getLong(dayKey, 0L)
        preferences.edit()
            .putLong(dayKey, previousDayMillis + durationMillis)
            .putLong("study_total_millis", preferences.getLong("study_total_millis", 0L) + durationMillis)
            .apply()
    }

    fun count(collection: ProgressCollection): Int = ids(collection).size

    fun todayStudyMinutes(date: LocalDate = LocalDate.now()): Int =
        (preferences.getLong("study_day_${date.format(dateFormat)}", 0L) / 60_000L).toInt()

    fun totalStudyMinutes(): Int =
        (preferences.getLong("study_total_millis", 0L) / 60_000L).toInt()

    /** Returns one real recorded value per calendar day; missing days remain zero. */
    fun recentStudyDays(days: Int = 7, endingAt: LocalDate = LocalDate.now()): List<DailyStudySummary> {
        if (days <= 0) return emptyList()
        return (days - 1 downTo 0).map { offset ->
            val date = endingAt.minusDays(offset.toLong())
            DailyStudySummary(date, todayStudyMinutes(date))
        }
    }

    /** Sum persisted daily records without estimating or filling missing history. */
    fun studyMinutesBetween(start: LocalDate, endInclusive: LocalDate): Int {
        if (endInclusive.isBefore(start)) return 0
        var totalMillis = 0L
        var date = start
        while (!date.isAfter(endInclusive)) {
            totalMillis += studyMillis(date)
            date = date.plusDays(1)
        }
        return (totalMillis / 60_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    fun studyDaysBetween(start: LocalDate, endInclusive: LocalDate): Int {
        if (endInclusive.isBefore(start)) return 0
        var count = 0
        var date = start
        while (!date.isAfter(endInclusive)) {
            if (studyMillis(date) > 0L) count++
            date = date.plusDays(1)
        }
        return count
    }

    fun dailyGoalMinutes(): Int = preferences.getInt("daily_goal_minutes", 10)

    @Synchronized
    fun setDailyGoalMinutes(minutes: Int) {
        preferences.edit().putInt("daily_goal_minutes", minutes.coerceIn(5, 120)).apply()
    }

    fun studyStreakDays(today: LocalDate = LocalDate.now()): Int {
        var day = today
        // A streak remains active if the user studied today or yesterday.
        if (studyMillis(day) == 0L) day = day.minusDays(1)
        var streak = 0
        while (studyMillis(day) > 0L) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }

    private fun studyMillis(date: LocalDate): Long =
        preferences.getLong("study_day_${date.format(dateFormat)}", 0L)
}
