package com.example.englishlearning

import android.content.Context
import org.json.JSONObject

internal fun loadLessons(context: Context, file: String): List<Lesson> = try {
    val json = JSONObject(context.assets.open("courses/$file").bufferedReader().use { it.readText() })
    val lessons = json.getJSONArray("lessons")
    (0 until lessons.length()).map { index ->
        val obj = lessons.getJSONObject(index)
        val itemsJson = obj.optJSONArray("items")
        val dialogueJson = obj.optJSONArray("dialogues")
        val items = when {
            itemsJson != null -> (0 until itemsJson.length()).map { i ->
                val item = itemsJson.getJSONObject(i)
                LessonItem(item.optString("symbol"), item.optString("name"), item.optString("pronunciation_hint"),
                    item.optString("note"), item.optString("example"), item.optString("translation"),
                    item.optString("ipa"), item.optString("pronunciation_note"))
            }
            dialogueJson != null -> (0 until dialogueJson.length()).map { i ->
                val item = dialogueJson.getJSONObject(i)
                val replies = item.optJSONArray("reply")
                val replyText = if (replies == null) "" else (0 until replies.length()).joinToString(" / ") { replies.getString(it) }
                LessonItem(item.optString("english"), "", "", item.optString("usage"),
                    if (replyText.isBlank()) "" else "可这样回答：$replyText", item.optString("chinese"))
            }
            else -> emptyList()
        }
        val practiceJson = obj.optJSONArray("practice")
        val practices = if (practiceJson == null) emptyList() else (0 until practiceJson.length()).map { i ->
            val q = practiceJson.getJSONObject(i)
            val options = q.getJSONArray("options")
            Practice(q.optString("question"), (0 until options.length()).map { options.getString(it) },
                q.optString("answer"), q.optString("explanation"))
        }
        Lesson(obj.optString("id"), obj.optString("title"), obj.optString("goal"), items, practices,
            obj.optString("review").ifBlank { obj.optString("notes") })
    }
} catch (error: Exception) {
    android.util.Log.e("LessonRepository", "Failed to load course asset: $file", error)
    emptyList()
}
