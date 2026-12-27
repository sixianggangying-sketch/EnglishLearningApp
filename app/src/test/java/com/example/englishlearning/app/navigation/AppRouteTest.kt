package com.example.englishlearning

import org.junit.Assert.assertEquals
import org.junit.Test

class AppRouteTest {
    @Test
    fun beginnerRouteResolvesBeginnerLessons() {
        val beginner = listOf(lesson("b1"))
        val daily = listOf(lesson("d1"))
        assertEquals(beginner, lessonsForCourse(CourseKind.BEGINNER, beginner, daily))
    }

    @Test
    fun dailyTravelRouteResolvesDailyLessons() {
        val beginner = listOf(lesson("b1"))
        val daily = listOf(lesson("d1"))
        assertEquals(daily, lessonsForCourse(CourseKind.DAILY_TRAVEL, beginner, daily))
    }

    @Test
    fun lessonRouteRetainsItsReturnCourse() {
        val route = AppRoute.Lesson("d7", CourseKind.DAILY_TRAVEL)
        assertEquals(CourseKind.DAILY_TRAVEL, route.returnTo)
        assertEquals("d7", route.lessonId)
    }

    private fun lesson(id: String) = Lesson(
        id = id,
        title = "Test",
        goal = "Test lesson",
        items = emptyList(),
        practices = emptyList(),
        review = ""
    )
}
