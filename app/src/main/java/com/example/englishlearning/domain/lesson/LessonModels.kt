package com.example.englishlearning

/** Immutable course-domain models shared by learning features and repositories. */
data class LessonItem(
    val symbol: String,
    val name: String,
    val hint: String,
    val note: String,
    val example: String,
    val translation: String,
    val ipa: String = "",
    val pronunciationNote: String = ""
)
data class Practice(val question: String, val options: List<String>, val answer: String, val explanation: String)
data class Lesson(
    val id: String, val title: String, val goal: String,
    val items: List<LessonItem>, val practices: List<Practice>, val review: String
)
