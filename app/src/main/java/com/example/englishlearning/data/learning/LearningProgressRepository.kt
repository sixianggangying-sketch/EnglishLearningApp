package com.example.englishlearning

import android.content.SharedPreferences

/** Stable, typed names for locally persisted learning collections. */
enum class ProgressCollection(internal val preferenceKey: String) {
    COMPLETED("completed"),
    FAVORITES("favorites"),
    UNFAMILIAR("unfamiliar"),
    HISTORY("history"),
    MISTAKES("mistakes")
}

/**
 * Single persistence boundary for learning progress.
 * Read-modify-write operations are synchronized so concurrent UI actions cannot
 * overwrite one another inside this repository instance. Existing preference
 * keys are deliberately preserved for upgrade compatibility.
 */
internal class LearningProgressRepository(private val preferences: SharedPreferences) {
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
            .apply()
    }

    @Synchronized
    fun recordMistakes(lessonId: String, correctQuestionIndexes: Set<Int>, questionCount: Int) {
        if (lessonId.isBlank() || questionCount <= 0) return
        val updated = ids(ProgressCollection.MISTAKES).toMutableSet()
        repeat(questionCount) { index ->
            val key = "$lessonId#$index"
            if (index in correctQuestionIndexes) updated.remove(key) else updated.add(key)
        }
        replace(ProgressCollection.MISTAKES, updated)
    }

    fun count(collection: ProgressCollection): Int = ids(collection).size
}
