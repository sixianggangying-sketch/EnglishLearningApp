package com.example.englishlearning

/** Stable, type-safe destinations for the single-activity application. */
enum class CourseKind {
    BEGINNER,
    DAILY_TRAVEL
}

sealed interface AppRoute {
    data object Home : AppRoute
    data object TextTranslation : AppRoute
    data object PhotoTranslation : AppRoute
    data object VoiceTranslation : AppRoute
    data class Course(val kind: CourseKind) : AppRoute
    data class Lesson(val lessonId: String, val returnTo: CourseKind, val practiceOnly: Boolean = false) : AppRoute
    data class Assessment(val type: AssessmentType) : AppRoute
    data object Review : AppRoute
    data object Profile : AppRoute
    data object Settings : AppRoute
    data object About : AppRoute
}

/** Resolves a course collection without relying on string route names. */
internal fun lessonsForCourse(
    kind: CourseKind,
    beginner: List<Lesson>,
    dailyTravel: List<Lesson>
): List<Lesson> = when (kind) {
    CourseKind.BEGINNER -> beginner
    CourseKind.DAILY_TRAVEL -> dailyTravel
}


/** The three persistent destinations in the app's primary bottom navigation. */
enum class PrimaryTab { HOME, VOICE, PROFILE }

internal fun primaryTabDestination(tab: PrimaryTab): AppRoute = when (tab) {
    PrimaryTab.HOME -> AppRoute.Home
    PrimaryTab.VOICE -> AppRoute.VoiceTranslation
    PrimaryTab.PROFILE -> AppRoute.Profile
}

internal fun selectedPrimaryTab(route: AppRoute): PrimaryTab? = when (route) {
    AppRoute.Home -> PrimaryTab.HOME
    AppRoute.VoiceTranslation -> PrimaryTab.VOICE
    AppRoute.Profile -> PrimaryTab.PROFILE
    else -> null
}
