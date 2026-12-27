package com.example.englishlearning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssessmentEngineTest {
    private fun lesson(id: String, count: Int = 2) = Lesson(
        id = id,
        title = "Lesson $id",
        goal = "",
        items = emptyList(),
        practices = (0 until count).map { index ->
            Practice("Question $index", listOf("A", "B"), "A", "")
        },
        review = ""
    )

    @Test
    fun unitAssessmentIncludesOnlySelectedCompletedLesson() {
        val lessons = listOf(lesson("done-a"), lesson("done-b"), lesson("not-done"))
        val questions = AssessmentEngine.questions(
            lessons, setOf("done-a", "done-b"), AssessmentType.UNIT, "done-b"
        )
        assertEquals(2, questions.size)
        assertTrue(questions.all { it.lessonId == "done-b" })
    }

    @Test
    fun stageAssessmentExcludesUncompletedLessons() {
        val lessons = listOf(lesson("done-a"), lesson("not-done"))
        val questions = AssessmentEngine.questions(lessons, setOf("done-a"), AssessmentType.STAGE)
        assertEquals(2, questions.size)
        assertTrue(questions.all { it.lessonId == "done-a" })
    }

    @Test
    fun scoreUsesSubmittedAnswers() {
        val questions = AssessmentEngine.questions(
            listOf(lesson("done-a", 3)), setOf("done-a"), AssessmentType.UNIT, "done-a"
        )
        val score = AssessmentEngine.score(questions, mapOf(0 to "A", 1 to "B", 2 to "A"))
        assertEquals(3, score.total)
        assertEquals(2, score.correct)
        assertEquals(1, score.incorrect)
        assertEquals(66, score.percent)
    }

    @Test
    fun questionRetainsOriginalLessonQuestionIndex() {
        val questions = AssessmentEngine.questions(
            listOf(lesson("done-a", 3)), setOf("done-a"), AssessmentType.UNIT, "done-a"
        )
        assertEquals(listOf(0, 1, 2), questions.map { it.sourceIndex })
    }

    @Test
    fun mistakeQuestionsResolveOnlySavedOriginalQuestionIndexes() {
        val lessons = listOf(lesson("done-a", 3), lesson("done-b", 2))
        val mistakes = AssessmentEngine.mistakeQuestions(
            lessons, setOf("done-a#1", "done-b#0", "unknown#4")
        )
        assertEquals(listOf("done-a", "done-b"), mistakes.map { it.lessonId })
        assertEquals(listOf(1, 0), mistakes.map { it.sourceIndex })
        assertEquals(listOf("Question 1", "Question 0"), mistakes.map { it.practice.question })
    }

    @Test
    fun refreshingMistakesPreservesOtherLessonsAndRemovesCorrectAnswers() {
        val existing = setOf("lesson-a#0", "lesson-a#1", "lesson-b#2")
        val updated = updatedMistakeKeys(existing, "lesson-a", setOf(0), 2)
        assertEquals(setOf("lesson-a#1", "lesson-b#2"), updated)
    }

    @Test
    fun refreshingMistakesAddsEveryUnansweredOrIncorrectQuestion() {
        val updated = updatedMistakeKeys(emptySet(), "lesson-a", setOf(1), 3)
        assertEquals(setOf("lesson-a#0", "lesson-a#2"), updated)
    }

    @Test
    fun assessmentHistoryParserRejectsInvalidRangesAndBlankTypes() {
        val records = parseAssessmentAttemptRecords(
            "-1|UNIT|2|1\\n" +
                "10||2|1\\n" +
                "20|UNIT|2|-1\\n" +
                "30|STAGE|2|3\\n" +
                "40|UNIT|2|0"
        )
        assertEquals(1, records.size)
        assertEquals(40L, records.single().timestampMillis)
        assertEquals(0, records.single().correct)
        assertEquals(0, records.single().percent)
    }

    @Test
    fun assessmentHistoryParserIgnoresMalformedRecordsAndReturnsNewestFirst() {
        val records = parseAssessmentAttemptRecords(
            "100|UNIT|4|3\ninvalid\n200|STAGE|5|5\n300|UNIT|0|0\n400|STAGE|2|3"
        )
        assertEquals(listOf(200L, 100L), records.map { it.timestampMillis })
        assertEquals(listOf(100, 75), records.map { it.percent })
    }
}
